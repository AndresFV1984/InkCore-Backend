package com.inkcore.infrastructure.in.rest.postpressrates;

import com.inkcore.application.postpressrate.usecase.PostpressThousandRateUseCase;
import com.inkcore.domain.postpressrate.model.PostpressThousandRate;
import com.inkcore.domain.productionorder.model.PostpressType;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.PostpressThousandRateDeleteSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.PostpressThousandRateGroupSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.PostpressThousandRateListSuccessEnvelope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/postpress-thousand-rates")
@Tag(name = "Tarifas por millar postprensa",
        description = "Tarifas por millar de Terminados y Acabados (tramos de tamaños buenos, cobro acumulado)")
@SecurityRequirement(name = "bearerAuth")
public class PostpressThousandRateController {

    private final PostpressThousandRateUseCase useCase;
    private final ApiResponseFactory responseFactory;

    public PostpressThousandRateController(PostpressThousandRateUseCase useCase, ApiResponseFactory responseFactory) {
        this.useCase = useCase;
        this.responseFactory = responseFactory;
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "listPostpressThousandRates",
            summary = "Tramos de las tarifas por millar de la empresa (sin paginar: son pocas filas).")
    @ApiResponse(responseCode = "200", description = "Tramos de tarifas por millar",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PostpressThousandRateListSuccessEnvelope.class)))
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<PostpressThousandRateResponse>>> list(
            @Parameter(description = "FINISHED_PRODUCT (Terminados), FINISHING_PROCESS (Acabados) u omitir = ambos")
            @RequestParam(required = false) String type,
            @Parameter(description = "true=activas, false=inactivas, omitir=todas")
            @RequestParam(required = false) Boolean state,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        List<PostpressThousandRate> rates = useCase.list(PostpressType.fromValue(type), state, authentication);
        Map<String, List<String>> warnings = useCase.warnings(rates, authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK,
                rates.stream().map(rate -> PostpressThousandRateResponse.from(rate, warnings)).toList());
    }

    @PutMapping("/groups")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "savePostpressThousandRateGroup",
            summary = "Crea o guarda completa una tarifa por millar (grupo de tramos).",
            description = "Una transacción: empieza en 1 unidad, sin huecos y el último tramo sin límite. "
                    + "Puede haber varias tarifas activas por terminado/acabado (y genéricas); una preferida por ítem (preferred). "
                    + "Los tramos quitados se inactivan o se eliminan (deleteRemoved); los usados en OP se inactivan.")
    @ApiResponse(responseCode = "200", description = "Tarifa guardada",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PostpressThousandRateGroupSuccessEnvelope.class)))
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<GroupResponse>> saveGroup(
            @Valid @RequestBody GroupRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        PostpressThousandRateUseCase.GroupResult result = useCase.save(request.toCommand(), authentication);
        Map<String, List<String>> warnings = useCase.warnings(result.rates(), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, new GroupResponse(
                result.rates().stream().map(rate -> PostpressThousandRateResponse.from(rate, warnings)).toList(),
                result.notices()));
    }

    @PostMapping("/groups/delete")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "deletePostpressThousandRates",
            summary = "Elimina tramos de tarifas por millar; los usados en órdenes de producción se inactivan.")
    @ApiResponse(responseCode = "200", description = "Tramos eliminados o inactivados",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PostpressThousandRateDeleteSuccessEnvelope.class)))
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<DeleteResponse>> delete(
            @RequestBody DeleteRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(httpRequest, HttpStatus.OK,
                new DeleteResponse(useCase.delete(request.rateIds(), authentication)));
    }

    @Schema(name = "PostpressThousandRateTierRequest")
    public record TierRequest(
            @Schema(description = "Id del tramo existente; null = nuevo") String rateId,
            @Schema(description = "Unidades desde (el primero es 1; luego el hasta anterior + 1)") Integer unitsFrom,
            @Schema(description = "Unidades hasta; null solo en el último tramo (sin límite)") Integer unitsTo,
            @NotNull(message = "El valor por millar es obligatorio")
            @DecimalMin(value = "0.01", message = "El valor por millar debe ser mayor que 0")
            BigDecimal valuePerThousand
    ) {
    }

    @Schema(name = "PostpressThousandRateGroupRequest")
    public record GroupRequest(
            @Schema(description = "Grupo existente; null = tarifa nueva") String rateGroupId,
            @NotBlank(message = "El tipo es obligatorio")
            @Schema(allowableValues = {"FINISHED_PRODUCT", "FINISHING_PROCESS"}) String postpressType,
            @Schema(description = "Terminado o acabado; null = genérica (todos)") String catalogItemId,
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 150) String name,
            Boolean state,
            @NotNull @NotEmpty(message = "Agregue al menos un tramo de unidades") List<@Valid TierRequest> tiers,
            @Schema(description = "Tramos del grupo quitados del formulario") List<String> removeIds,
            @Schema(description = "true = eliminar los tramos quitados; false = inactivarlos") Boolean deleteRemoved,
            @Schema(description = "true = tarifa preferida de su ítem (desmarca las demás); null = sin cambio") Boolean preferred
    ) {
        PostpressThousandRateUseCase.GroupCommand toCommand() {
            return new PostpressThousandRateUseCase.GroupCommand(
                    rateGroupId,
                    PostpressType.fromValue(postpressType),
                    catalogItemId,
                    name,
                    state,
                    tiers.stream().map(t -> new PostpressThousandRateUseCase.TierItem(
                            t.rateId() == null || t.rateId().isBlank() ? null : t.rateId().trim(),
                            t.unitsFrom(), t.unitsTo(), t.valuePerThousand())).toList(),
                    removeIds == null ? List.of() : removeIds,
                    Boolean.TRUE.equals(deleteRemoved),
                    preferred);
        }
    }

    @Schema(name = "PostpressThousandRateGroupResponse")
    public record GroupResponse(List<PostpressThousandRateResponse> rates, List<String> notices) {
    }

    @Schema(name = "PostpressThousandRateDeleteRequest")
    public record DeleteRequest(List<String> rateIds) {
    }

    @Schema(name = "PostpressThousandRateDeleteResponse")
    public record DeleteResponse(List<String> notices) {
    }

    @Schema(name = "PostpressThousandRateResponse", description = "Tramo de una tarifa por millar de Terminados/Acabados")
    public record PostpressThousandRateResponse(
            String postpressThousandRateId,
            @Schema(description = "Grupo (tarifa) al que pertenece el tramo") String rateGroupId,
            @Schema(allowableValues = {"FINISHED_PRODUCT", "FINISHING_PROCESS"}) String postpressType,
            @Schema(description = "Terminado o acabado; null = genérica") String catalogItemId,
            String name,
            int unitsFrom,
            @Schema(description = "null = sin límite") Integer unitsTo,
            BigDecimal valuePerThousand,
            boolean state,
            LocalDate creationDate,
            @Schema(description = "Tarifa preferida de su ítem (o de las genéricas): la que usa la OP por defecto") boolean preferred,
            @Schema(description = "Avisos: ítem inexistente, inactivo o sin «Aplica tarifa por millar»")
            List<String> warnings
    ) {
        static PostpressThousandRateResponse from(PostpressThousandRate r, Map<String, List<String>> warnings) {
            return new PostpressThousandRateResponse(
                    r.postpressThousandRateId(),
                    r.rateGroupId(),
                    r.postpressType().name(),
                    r.catalogItemId(),
                    r.name(),
                    r.unitsFrom(),
                    r.unitsTo(),
                    r.valuePerThousand(),
                    r.state(),
                    r.creationDate(),
                    r.preferred(),
                    warnings.getOrDefault(r.rateGroupId(), List.of())
            );
        }
    }
}
