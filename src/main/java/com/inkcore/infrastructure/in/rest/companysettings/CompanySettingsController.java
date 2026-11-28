package com.inkcore.infrastructure.in.rest.companysettings;

import com.inkcore.application.companysettings.usecase.GetCompanySettingsUseCase;
import com.inkcore.application.companysettings.usecase.UpdateCompanySettingsUseCase;
import com.inkcore.domain.companysettings.model.CompanySettings;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.CompanySettingsSuccessEnvelope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/company-settings")
@Tag(name = "Configuración", description = "Parámetros generales de la aplicación por compañía")
@SecurityRequirement(name = "bearerAuth")
public class CompanySettingsController {

    private static final String EXAMPLE_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-11-27T12:00:00Z",
              "data": {
                "companyId": "company-seed-001",
                "cutTrimMm": 5.00,
                "prepressBleedMm": 3.00,
                "updatedAt": "2026-11-27T07:00:00"
              }
            }
            """;

    private final GetCompanySettingsUseCase getUseCase;
    private final UpdateCompanySettingsUseCase updateUseCase;
    private final ApiResponseFactory responseFactory;

    public CompanySettingsController(
            GetCompanySettingsUseCase getUseCase,
            UpdateCompanySettingsUseCase updateUseCase,
            ApiResponseFactory responseFactory
    ) {
        this.getUseCase = getUseCase;
        this.updateUseCase = updateUseCase;
        this.responseFactory = responseFactory;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "getCompanySettings",
            summary = "Consulta la configuración general de la compañía.",
            description = "Si la compañía no configuró nada responde los valores por defecto (refile 0 cm, sangrado 3 mm)."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Configuración vigente",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CompanySettingsSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Configuracion", value = EXAMPLE_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CompanySettingsResponse>> get(
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                CompanySettingsResponse.from(getUseCase.execute(authentication))
        );
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "updateCompanySettings",
            summary = "Actualiza la configuración general de la compañía.",
            description = "Solo administrador. El refile se aplica a los cálculos de Corte que se guarden desde ese momento; "
                    + "las filas de corte ya guardadas conservan el refile con el que se calcularon."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Configuración actualizada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CompanySettingsSuccessEnvelope.class),
                    examples = @ExampleObject(name = "ConfiguracionActualizada", value = EXAMPLE_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CompanySettingsResponse>> update(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CompanySettingsRequest.class),
                            examples = @ExampleObject(name = "ActualizarConfiguracion", value = "{ \"cutTrimMm\": 5.00, \"prepressBleedMm\": 3.00 }")
                    )
            )
            @Valid @RequestBody CompanySettingsRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CompanySettings saved = updateUseCase.execute(request.cutTrimMm(), request.prepressBleedMm(), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, CompanySettingsResponse.from(saved));
    }

    @Schema(name = "CompanySettingsRequest", description = "PUT /api/v1/company-settings")
    public record CompanySettingsRequest(
            @NotNull(message = "El refile es obligatorio")
            @DecimalMin(value = "0.00", message = "El refile no puede ser negativo")
            @DecimalMax(value = "10.00", message = "El refile no puede superar 10 cm por borde")
            @Schema(description = "Producción › Corte: refile por borde del pliego (cm)", example = "0.50",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            BigDecimal cutTrimMm,
            @NotNull(message = "El sangrado por defecto es obligatorio")
            @DecimalMin(value = "0.00", message = "El sangrado por defecto no puede ser negativo")
            @DecimalMax(value = "20.00", message = "El sangrado por defecto no puede superar 20 mm")
            @Schema(description = "Producción › Preprensa: sangrado por defecto (mm); se precarga en nuevos registros de planchas",
                    example = "3.00", requiredMode = Schema.RequiredMode.REQUIRED)
            BigDecimal prepressBleedMm
    ) {
    }

    @Schema(name = "CompanySettingsResponse")
    public record CompanySettingsResponse(
            @Schema(example = "company-seed-001")
            String companyId,
            @Schema(description = "Producción › Corte: refile por borde del pliego (cm)", example = "0.50")
            BigDecimal cutTrimMm,
            @Schema(description = "Producción › Preprensa: sangrado por defecto (mm)", example = "3.00")
            BigDecimal prepressBleedMm,
            @Schema(description = "Última actualización; null si aún no se ha guardado", example = "2026-11-27T07:00:00")
            LocalDateTime updatedAt
    ) {
        public static CompanySettingsResponse from(CompanySettings settings) {
            return new CompanySettingsResponse(
                    settings.getCompanyId(),
                    settings.getCutTrimMm(),
                    settings.getPrepressBleedMm(),
                    settings.getUpdatedAt()
            );
        }
    }
}
