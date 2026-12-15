package com.inkcore.infrastructure.in.rest.printingrates;

import com.inkcore.application.printingrate.usecase.PrintingThousandRateUseCase;
import com.inkcore.domain.printingrate.model.PrintingInkType;
import com.inkcore.domain.printingrate.model.PrintingThousandRate;
import com.inkcore.domain.productionorder.model.FlipType;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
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

@RestController
@RequestMapping("/api/v1/printing-thousand-rates")
@Tag(name = "Tarifas por millar de impresión",
        description = "Tarifas por millar de Impresión por tipo de tinta y volteo (tramos de hojas impresas, cobro acumulado)")
@SecurityRequirement(name = "bearerAuth")
public class PrintingThousandRateController {

    private final PrintingThousandRateUseCase useCase;
    private final ApiResponseFactory responseFactory;

    public PrintingThousandRateController(PrintingThousandRateUseCase useCase, ApiResponseFactory responseFactory) {
        this.useCase = useCase;
        this.responseFactory = responseFactory;
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "listPrintingThousandRates",
            summary = "Tramos de las tarifas por millar de Impresión de la empresa (sin paginar).")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<PrintingThousandRateResponse>>> list(
            @Parameter(description = "true=activas, false=inactivas, omitir=todas")
            @RequestParam(required = false) Boolean state,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(httpRequest, HttpStatus.OK,
                useCase.list(state, authentication).stream().map(PrintingThousandRateResponse::from).toList());
    }

    @PutMapping("/groups")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "savePrintingThousandRateGroup",
            summary = "Crea o guarda completa una tarifa por millar de Impresión (grupo de tramos).",
            description = "Una transacción: empieza en 1 hoja, sin huecos y el último tramo sin límite. "
                    + "Puede haber varias activas por tipo de tinta + volteo; una preferida por tipo de tinta. "
                    + "Los tramos quitados se inactivan o se eliminan (deleteRemoved); los usados en OP se inactivan.")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<GroupResponse>> saveGroup(
            @Valid @RequestBody GroupRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        PrintingThousandRateUseCase.GroupResult result = useCase.save(request.toCommand(), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, new GroupResponse(
                result.rates().stream().map(PrintingThousandRateResponse::from).toList(), result.notices()));
    }

    @PostMapping("/groups/delete")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "deletePrintingThousandRates",
            summary = "Elimina tramos de tarifas por millar de Impresión; los usados en OP se inactivan.")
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

    @Schema(name = "PrintingThousandRateTierRequest")
    public record TierRequest(
            @Schema(description = "Id del tramo existente; null = nuevo") String rateId,
            @Schema(description = "Hojas desde (el primero es 1; luego el hasta anterior + 1)") Integer unitsFrom,
            @Schema(description = "Hojas hasta; null solo en el último tramo (sin límite)") Integer unitsTo,
            @NotNull(message = "El valor por millar es obligatorio")
            @DecimalMin(value = "0.01", message = "El valor por millar debe ser mayor que 0")
            BigDecimal valuePerThousand
    ) {
    }

    @Schema(name = "PrintingThousandRateGroupRequest")
    public record GroupRequest(
            @Schema(description = "Grupo existente; null = tarifa nueva") String rateGroupId,
            @NotBlank(message = "El tipo es obligatorio")
            @Schema(allowableValues = {"BASIC", "PANTONE"}) String inkType,
            @NotBlank(message = "El volteo es obligatorio")
            @Schema(allowableValues = {"NO_FLIP", "GRIPPER_FLIP", "SQUARE_FLIP"}) String flipType,
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 150) String name,
            Boolean state,
            @NotNull @NotEmpty(message = "Agregue al menos un tramo de hojas") List<@Valid TierRequest> tiers,
            @Schema(description = "Tramos del grupo quitados del formulario") List<String> removeIds,
            @Schema(description = "true = eliminar los tramos quitados; false = inactivarlos") Boolean deleteRemoved,
            @Schema(description = "Tarifa preferida de su tipo de tinta (desmarca la anterior); null = sin cambio")
            Boolean preferred
    ) {
        PrintingThousandRateUseCase.GroupCommand toCommand() {
            return new PrintingThousandRateUseCase.GroupCommand(
                    rateGroupId,
                    PrintingInkType.fromValue(inkType),
                    FlipType.fromValue(flipType),
                    name,
                    state,
                    tiers.stream().map(t -> new PrintingThousandRateUseCase.TierItem(
                            t.rateId() == null || t.rateId().isBlank() ? null : t.rateId().trim(),
                            t.unitsFrom(), t.unitsTo(), t.valuePerThousand())).toList(),
                    removeIds == null ? List.of() : removeIds,
                    Boolean.TRUE.equals(deleteRemoved),
                    preferred);
        }
    }

    @Schema(name = "PrintingThousandRateGroupResponse")
    public record GroupResponse(List<PrintingThousandRateResponse> rates, List<String> notices) {
    }

    @Schema(name = "PrintingThousandRateDeleteRequest")
    public record DeleteRequest(List<String> rateIds) {
    }

    @Schema(name = "PrintingThousandRateDeleteResponse")
    public record DeleteResponse(List<String> notices) {
    }

    @Schema(name = "PrintingThousandRateResponse", description = "Tramo de una tarifa por millar de Impresión")
    public record PrintingThousandRateResponse(
            String printingThousandRateId,
            @Schema(description = "Grupo (tarifa) al que pertenece el tramo") String rateGroupId,
            @Schema(allowableValues = {"BASIC", "PANTONE"}) String inkType,
            @Schema(allowableValues = {"NO_FLIP", "GRIPPER_FLIP", "SQUARE_FLIP"}) String flipType,
            String name,
            int unitsFrom,
            @Schema(description = "null = sin límite") Integer unitsTo,
            BigDecimal valuePerThousand,
            boolean state,
            LocalDate creationDate,
            @Schema(description = "Tarifa preferida de su tipo de tinta") boolean preferred
    ) {
        static PrintingThousandRateResponse from(PrintingThousandRate r) {
            return new PrintingThousandRateResponse(r.printingThousandRateId(), r.rateGroupId(), r.inkType().name(),
                    r.flipType().name(), r.name(), r.unitsFrom(), r.unitsTo(), r.valuePerThousand(), r.state(),
                    r.creationDate(), r.preferred());
        }
    }
}
