package com.inkcore.infrastructure.in.rest.papertypes;

import com.inkcore.application.papertype.usecase.PaperTypeUseCases;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.MediaType;
import com.inkcore.infrastructure.in.rest.openapi.PaperTypeListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.PaperTypeSuccessEnvelope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/paper-types")
@Tag(name = "Tipos de papel", description = "Agrupa los papeles del mismo material (ej. BOND) con distinto gramaje o formato")
@SecurityRequirement(name = "bearerAuth")
public class PaperTypeController {

    private final PaperTypeUseCases useCases;
    private final ApiResponseFactory responseFactory;

    public PaperTypeController(PaperTypeUseCases useCases, ApiResponseFactory responseFactory) {
        this.useCases = useCases;
        this.responseFactory = responseFactory;
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "registerPaperType", summary = "Crea un tipo de papel.",
            description = "Nombre único por compañía sin distinguir mayúsculas ni espacios (409 PAPER_TYPE_NAME_CONFLICT).")
    @ApiResponse(
            responseCode = "201",
            description = "Tipo de papel creado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PaperTypeSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PaperTypeResponse>> register(
            @Valid @RequestBody PaperTypeRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        PaperType created = useCases.create(request.name(), request.state(), authentication);
        return responseFactory.created(httpRequest, "CREATED", "Paper type created", PaperTypeResponse.from(created));
    }

    @PutMapping("/update/{paperTypeId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "updatePaperType", summary = "Actualiza nombre o estado de un tipo de papel.",
            description = "Inactivar no quita el tipo de los papeles que ya lo usan.")
    @ApiResponse(
            responseCode = "200",
            description = "Tipo de papel actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PaperTypeSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PaperTypeResponse>> update(
            @PathVariable String paperTypeId,
            @Valid @RequestBody PaperTypeRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        PaperType updated = useCases.update(paperTypeId, request.name(), request.state(), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, PaperTypeResponse.from(updated));
    }

    @DeleteMapping("/delete/{paperTypeId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "deletePaperType", summary = "Borra un tipo de papel que ningún papel usa.",
            description = "Si está en uso responde 409 PAPER_TYPE_IN_USE; en ese caso se puede inactivar.")
    @ApiResponse(responseCode = "200", description = "Tipo de papel eliminado (data = null)")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<Void>> delete(
            @PathVariable String paperTypeId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        useCases.delete(paperTypeId, authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, null);
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "listPaperTypes", summary = "Tipos de papel de la empresa, ordenados por nombre.")
    @ApiResponse(
            responseCode = "200",
            description = "Tipos de papel de la empresa",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PaperTypeListSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<PaperTypeResponse>>> list(
            @Parameter(description = "Filtro por estado: true=activos, false=inactivos, omitir=todos")
            @RequestParam(required = false) Boolean state,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        List<PaperTypeResponse> data = useCases.list(state, authentication).stream()
                .map(PaperTypeResponse::from)
                .toList();
        return responseFactory.success(httpRequest, HttpStatus.OK, data);
    }

    @GetMapping("/get/{paperTypeId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "getPaperType", summary = "Detalle de un tipo de papel.")
    @ApiResponse(
            responseCode = "200",
            description = "Detalle del tipo de papel",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PaperTypeSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PaperTypeResponse>> get(
            @PathVariable String paperTypeId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(httpRequest, HttpStatus.OK,
                PaperTypeResponse.from(useCases.get(paperTypeId, authentication)));
    }

    @Schema(name = "PaperTypeRequest", description = "Alta / edición de tipo de papel")
    public record PaperTypeRequest(
            @NotBlank(message = "El nombre del tipo de papel es obligatorio")
            @Size(max = PaperType.MAX_NAME_LENGTH)
            @Schema(example = "BOND", requiredMode = Schema.RequiredMode.REQUIRED)
            String name,
            @Schema(description = "true=activo (default), false=inactivo", example = "true")
            Boolean state
    ) {
    }

    @Schema(name = "PaperTypeResponse", description = "Tipo de papel del catálogo")
    public record PaperTypeResponse(
            String paperTypeId,
            String companyId,
            String name,
            boolean state,
            LocalDate creationDate
    ) {
        public static PaperTypeResponse from(PaperType type) {
            return new PaperTypeResponse(
                    type.getPaperTypeId(), type.getCompanyId(), type.getName(), type.isState(), type.getCreationDate());
        }
    }
}
