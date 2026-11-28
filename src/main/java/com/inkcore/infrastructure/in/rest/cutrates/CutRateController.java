package com.inkcore.infrastructure.in.rest.cutrates;

import com.inkcore.application.cutrate.usecase.CreateCutRateUseCase;
import com.inkcore.application.cutrate.usecase.CutRateCommand;
import com.inkcore.application.cutrate.usecase.QueryCutRatesUseCase;
import com.inkcore.application.cutrate.usecase.UpdateCutRateUseCase;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import com.inkcore.infrastructure.in.rest.shared.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/cut-rates")
@Tag(name = "Tarifas de corte", description = "Valor del corte de papel según los tamaños que salen de un pliego")
@SecurityRequirement(name = "bearerAuth")
public class CutRateController {

    private final CreateCutRateUseCase createUseCase;
    private final UpdateCutRateUseCase updateUseCase;
    private final QueryCutRatesUseCase queryUseCase;
    private final ApiResponseFactory responseFactory;

    public CutRateController(
            CreateCutRateUseCase createUseCase,
            UpdateCutRateUseCase updateUseCase,
            QueryCutRatesUseCase queryUseCase,
            ApiResponseFactory responseFactory
    ) {
        this.createUseCase = createUseCase;
        this.updateUseCase = updateUseCase;
        this.queryUseCase = queryUseCase;
        this.responseFactory = responseFactory;
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "registerCutRate",
            summary = "Crea una tarifa de corte.",
            description = "La empresa se toma del token. Los rangos activos no pueden cruzarse (409 CUT_RATE_RANGE_OVERLAP)."
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutRateResponse>> register(
            @Valid @RequestBody CutRateRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CutRate created = createUseCase.execute(request.toCommand(), authentication);
        return responseFactory.created(httpRequest, "CREATED", "Cut rate created", CutRateResponse.from(created));
    }

    @PutMapping("/update/{cutRateId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateCutRate",
            summary = "Actualiza una tarifa de corte.",
            description = "Los cortes ya guardados en las OP conservan el valor con el que se calcularon."
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutRateResponse>> update(
            @Parameter(description = "Identificador de la tarifa", required = true)
            @PathVariable String cutRateId,
            @Valid @RequestBody CutRateRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CutRate updated = updateUseCase.execute(cutRateId, request.toCommand(), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, CutRateResponse.from(updated));
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "listCutRates", summary = "Listado paginado de tarifas de corte de la empresa.")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PageResponse<CutRateResponse>>> list(
            @Parameter(description = "Filtro por estado: true=activas, false=inactivas, omitir=todas")
            @RequestParam(required = false) Boolean state,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        PageResponse<CutRateResponse> data = PageResponse.from(
                queryUseCase.list(state, PageQuery.of(page, size), authentication),
                CutRateResponse::from
        );
        return responseFactory.okStandard(httpRequest, data);
    }

    @GetMapping("/get/{cutRateId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "getCutRate", summary = "Detalle de una tarifa de corte.")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutRateResponse>> get(
            @PathVariable String cutRateId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                CutRateResponse.from(queryUseCase.get(cutRateId, authentication))
        );
    }

    @Schema(name = "CutRateRequest", description = "Alta / edición de tarifa de corte")
    public record CutRateRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 150)
            @Schema(example = "Corte 3 a 4 tamaños", requiredMode = Schema.RequiredMode.REQUIRED)
            String name,

            @NotNull(message = "El campo \"Tamaños por pliego desde\" es obligatorio")
            @Min(value = 1, message = "\"Tamaños por pliego desde\" debe ser al menos 1")
            @Schema(description = "Tamaños por pliego: desde (inclusive)", example = "3",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            Integer minSizesPerSheet,

            @NotNull(message = "El campo \"Tamaños por pliego hasta\" es obligatorio")
            @Min(value = 1, message = "\"Tamaños por pliego hasta\" debe ser al menos 1")
            @Schema(description = "Tamaños por pliego: hasta (inclusive)", example = "4",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            Integer maxSizesPerSheet,

            @NotNull(message = "El valor corte es obligatorio")
            @DecimalMin(value = "0.01", message = "El valor corte debe ser mayor que 0")
            @Schema(description = "Valor del corte por unidad de empaque (COP)", example = "10000.00",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            BigDecimal cutValue,

            @Schema(description = "true=activa (default), false=inactiva", example = "true")
            Boolean state
    ) {
        CutRateCommand toCommand() {
            return new CutRateCommand(name, minSizesPerSheet, maxSizesPerSheet, cutValue, state);
        }
    }

    @Schema(name = "CutRateResponse", description = "Tarifa de corte del catálogo")
    public record CutRateResponse(
            String cutRateId,
            String companyId,
            String name,
            int minSizesPerSheet,
            int maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate
    ) {
        public static CutRateResponse from(CutRate rate) {
            return new CutRateResponse(
                    rate.getCutRateId(),
                    rate.getCompanyId(),
                    rate.getName(),
                    rate.getMinSizesPerSheet(),
                    rate.getMaxSizesPerSheet(),
                    rate.getCutValue(),
                    rate.isState(),
                    rate.getCreationDate()
            );
        }
    }
}
