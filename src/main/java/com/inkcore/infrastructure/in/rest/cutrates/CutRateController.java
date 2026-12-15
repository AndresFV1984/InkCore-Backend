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
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.MediaType;
import com.inkcore.infrastructure.in.rest.openapi.CutChargeSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.CutRateDeleteSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.CutRateGroupSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.CutRateListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.CutRateOptionsSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.CutRateSuccessEnvelope;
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
import com.inkcore.application.cutrate.usecase.CutRateGroupUseCase;
import com.inkcore.application.cutrate.usecase.CutRateInsightsUseCase;
import com.inkcore.domain.cutrate.service.CutChargeCalculator;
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
    private final CutRateInsightsUseCase insightsUseCase;
    private final ApiResponseFactory responseFactory;
    private final CutRateGroupUseCase groupUseCase;

    public CutRateController(
            CreateCutRateUseCase createUseCase,
            UpdateCutRateUseCase updateUseCase,
            QueryCutRatesUseCase queryUseCase,
            CutRateInsightsUseCase insightsUseCase,
            CutRateGroupUseCase groupUseCase,
            ApiResponseFactory responseFactory
    ) {
        this.insightsUseCase = insightsUseCase;
        this.groupUseCase = groupUseCase;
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
    @ApiResponse(
            responseCode = "201",
            description = "Tarifa de corte creada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutRateSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutRateResponse>> register(
            @Valid @RequestBody CutRateRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CutRate created = createUseCase.execute(request.toCommand(), authentication);
        return responseFactory.created(httpRequest, "CREATED", "Cut rate created",
                CutRateResponse.from(created, insightsUseCase.warnings(authentication)));
    }

    @PutMapping("/update/{cutRateId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateCutRate",
            summary = "Actualiza una tarifa de corte.",
            description = "Los cortes ya guardados en las OP conservan el valor con el que se calcularon."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Tarifa de corte actualizada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutRateSuccessEnvelope.class)
            )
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
        return responseFactory.success(httpRequest, HttpStatus.OK,
                CutRateResponse.from(updated, insightsUseCase.warnings(authentication)));
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "listCutRates", summary = "Listado paginado de tarifas de corte de la empresa.")
    @ApiResponse(
            responseCode = "200",
            description = "Página de tarifas de corte",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutRateListSuccessEnvelope.class)
            )
    )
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
        java.util.Map<String, java.util.List<String>> warnings = insightsUseCase.warnings(authentication);
        PageResponse<CutRateResponse> data = PageResponse.from(
                queryUseCase.list(state, PageQuery.of(page, size), authentication),
                rate -> CutRateResponse.from(rate, warnings)
        );
        return responseFactory.okStandard(httpRequest, data);
    }

    @GetMapping("/get/{cutRateId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "getCutRate", summary = "Detalle de una tarifa de corte.")
    @ApiResponse(
            responseCode = "200",
            description = "Detalle de la tarifa de corte",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutRateSuccessEnvelope.class)
            )
    )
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
                CutRateResponse.from(queryUseCase.get(cutRateId, authentication), insightsUseCase.warnings(authentication))
        );
    }

    @PutMapping("/groups")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "saveCutRateGroup",
            summary = "Guarda completo un grupo de tramos (tipo de papel + empaque + rango de tamaños).",
            description = "Una transacción: empieza en 1 pliego, sin huecos y el último tramo sin límite. "
                    + "Los tramos quitados se inactivan o se eliminan (deleteRemoved); los usados en OP se inactivan.")
    @ApiResponse(
            responseCode = "200",
            description = "Grupo de tramos guardado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutRateGroupSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutRateGroupResponse>> saveGroup(
            @Valid @RequestBody CutRateGroupRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CutRateGroupUseCase.GroupResult result = groupUseCase.save(request.toCommand(), authentication);
        java.util.Map<String, java.util.List<String>> warnings = insightsUseCase.warnings(authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, new CutRateGroupResponse(
                result.rates().stream().map(rate -> CutRateResponse.from(rate, warnings)).toList(),
                result.notices()));
    }

    @PostMapping("/groups/delete")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "deleteCutRates",
            summary = "Elimina tramos de tarifa de corte; los usados en órdenes de producción se inactivan.")
    @ApiResponse(
            responseCode = "200",
            description = "Tramos eliminados o inactivados",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutRateDeleteSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutRateDeleteResponse>> deleteRates(
            @RequestBody CutRateDeleteRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        java.util.List<String> notices = groupUseCase.delete(request.cutRateIds(), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, new CutRateDeleteResponse(notices));
    }

    @GetMapping("/options")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "cutRateOptions",
            summary = "Fuentes del formulario: tipos de papel activos y empaques de Precios papel (solo lectura).")
    @ApiResponse(
            responseCode = "200",
            description = "Tipos de papel y empaques disponibles",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutRateOptionsSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutRateOptionsResponse>> options(
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CutRateInsightsUseCase.Options options = insightsUseCase.options(authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, new CutRateOptionsResponse(
                options.paperTypes().stream().map(t -> new PaperTypeOption(t.getPaperTypeId(), t.getName())).toList(),
                options.packageUnits(),
                options.packageUnitsByType()
        ));
    }

    @PostMapping("/quote")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(operationId = "quoteCutRate",
            summary = "Probar tarifa: calcula el corte por tramos con el mismo cálculo del registro de Corte.",
            description = "Si no hay tarifa, responde found=false con el mensaje (no cobra 0).")
    @ApiResponse(
            responseCode = "200",
            description = "Cobro de corte calculado (found=false si no hay tarifa)",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CutChargeSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CutChargeResponse>> quote(
            @Valid @RequestBody CutRateQuoteRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CutChargeResponse body;
        try {
            body = CutChargeResponse.from(insightsUseCase.quote(
                    request.paperTypeId(), request.packageUnit(), request.sizesPerSheet(), request.sheets(), authentication));
        } catch (CutChargeCalculator.MissingCutRateException ex) {
            body = CutChargeResponse.missing(ex.getMessage());
        }
        return responseFactory.success(httpRequest, HttpStatus.OK, body);
    }

    @Schema(name = "CutRateGroupTierRequest")
    public record CutRateGroupTierRequest(
            @Schema(description = "Id del tramo existente; null = nuevo") String cutRateId,
            @Schema(description = "Pliegos desde (el primero es 1; luego el hasta anterior + 1)") Integer sheetsFrom,
            @Schema(description = "Pliegos hasta; null solo en el último tramo (sin límite)") Integer sheetsTo,
            @NotNull(message = "El valor corte es obligatorio")
            @DecimalMin(value = "0.01", message = "El valor corte debe ser mayor que 0")
            BigDecimal cutValue
    ) {
    }

    @Schema(name = "CutRateGroupRequest")
    public record CutRateGroupRequest(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 120) String name,
            String paperTypeId,
            @NotNull(message = "La unidad de empaque es obligatoria") @Min(1) Integer packageUnit,
            @NotNull @Min(1) Integer minSizesPerSheet,
            @NotNull @Min(1) Integer maxSizesPerSheet,
            Boolean state,
            @NotNull @jakarta.validation.constraints.NotEmpty(message = "Agregue al menos un tramo de pliegos")
            java.util.List<@Valid CutRateGroupTierRequest> tiers,
            @Schema(description = "Tramos del grupo quitados del formulario") java.util.List<String> removeIds,
            @Schema(description = "true = eliminar los tramos quitados; false = inactivarlos") Boolean deleteRemoved
    ) {
        CutRateGroupUseCase.GroupCommand toCommand() {
            return new CutRateGroupUseCase.GroupCommand(
                    name, paperTypeId == null || paperTypeId.isBlank() ? null : paperTypeId.trim(), packageUnit,
                    minSizesPerSheet, maxSizesPerSheet, state,
                    tiers.stream().map(t -> new CutRateGroupUseCase.TierItem(
                            t.cutRateId() == null || t.cutRateId().isBlank() ? null : t.cutRateId().trim(),
                            t.sheetsFrom(), t.sheetsTo(), t.cutValue())).toList(),
                    removeIds == null ? java.util.List.of() : removeIds,
                    Boolean.TRUE.equals(deleteRemoved));
        }
    }

    @Schema(name = "CutRateGroupResponse")
    public record CutRateGroupResponse(java.util.List<CutRateResponse> rates, java.util.List<String> notices) {
    }

    @Schema(name = "CutRateDeleteRequest")
    public record CutRateDeleteRequest(java.util.List<String> cutRateIds) {
    }

    @Schema(name = "CutRateDeleteResponse")
    public record CutRateDeleteResponse(java.util.List<String> notices) {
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
            Boolean state,

            @Schema(description = "Tipo de papel (Tipos de papel). null = Todos los tipos")
            String paperTypeId,

            @NotNull(message = "La unidad de empaque es obligatoria")
            @Min(value = 1, message = "La unidad de empaque debe ser mayor que 0")
            @Schema(description = "Unidad de empaque (pliegos), de Precios papel", example = "100",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            Integer packageUnit,

            @Min(value = 1, message = "\"Pliegos desde\" debe ser al menos 1")
            @Schema(description = "Tramo: pliegos desde (vacío = 1)", example = "1")
            Integer sheetsFrom,

            @Min(value = 1, message = "\"Pliegos hasta\" debe ser al menos 1")
            @Schema(description = "Tramo: pliegos hasta (vacío = sin límite)", example = "500")
            Integer sheetsTo
    ) {
        CutRateCommand toCommand() {
            return new CutRateCommand(name, minSizesPerSheet, maxSizesPerSheet, cutValue, state,
                    paperTypeId, packageUnit, sheetsFrom, sheetsTo);
        }
    }

    @Schema(name = "CutRateQuoteRequest", description = "Probar tarifa")
    public record CutRateQuoteRequest(
            @Schema(description = "Tipo de papel; null = papel sin tipo (Todos los tipos)") String paperTypeId,
            @NotNull(message = "La unidad de empaque es obligatoria") @Min(1) Integer packageUnit,
            @NotNull(message = "Los tamaños por pliego son obligatorios") @Min(1) Integer sizesPerSheet,
            @NotNull(message = "Los pliegos son obligatorios") @DecimalMin("0") BigDecimal sheets
    ) {
    }

    public record PaperTypeOption(String paperTypeId, String name) {
    }

    @Schema(name = "CutRateOptionsResponse")
    public record CutRateOptionsResponse(
            java.util.List<PaperTypeOption> paperTypes,
            java.util.List<Integer> packageUnits,
            @Schema(description = "Empaques de Precios papel por tipo de papel (paperTypeId → empaques).")
            java.util.Map<String, java.util.List<Integer>> packageUnitsByType
    ) {
    }

    public record CutTierChargeResponse(
            String cutRateId, String name, int sheetsFrom, Integer sheetsTo,
            BigDecimal packages, BigDecimal valuePerPackage, BigDecimal subtotal
    ) {
    }

    @Schema(name = "CutChargeResponse", description = "Resultado del cobro del corte por tramos")
    public record CutChargeResponse(
            boolean found,
            String message,
            Boolean allTypes,
            String paperTypeId,
            Integer packageUnit,
            Integer sizesPerSheet,
            BigDecimal sheets,
            BigDecimal packages,
            java.util.List<CutTierChargeResponse> tiers,
            BigDecimal total,
            Boolean minimumApplied,
            java.util.List<String> warnings
    ) {
        static CutChargeResponse missing(String message) {
            return new CutChargeResponse(false, message, null, null, null, null, null, null,
                    java.util.List.of(), null, null, java.util.List.of());
        }

        static CutChargeResponse from(CutChargeCalculator.CutCharge c) {
            return new CutChargeResponse(true, null, c.allTypes(), c.paperTypeId(), c.packageUnit(), c.sizesPerSheet(),
                    c.sheets(), c.packages(),
                    c.tiers().stream().map(t -> new CutTierChargeResponse(t.cutRateId(), t.name(), t.sheetsFrom(),
                            t.sheetsTo(), t.packages(), t.valuePerPackage(), t.subtotal())).toList(),
                    c.total(), c.minimumApplied(), c.warnings());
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
            LocalDate creationDate,
            @Schema(description = "Tipo de papel; null = Todos los tipos") String paperTypeId,
            Integer packageUnit,
            int sheetsFrom,
            @Schema(description = "null = sin límite") Integer sheetsTo,
            @Schema(description = "Avisos: tipo o empaque inexistente, tramos incompletos o cruzados")
            java.util.List<String> warnings
    ) {
        public static CutRateResponse from(CutRate rate) {
            return from(rate, java.util.Map.of());
        }

        public static CutRateResponse from(CutRate rate, java.util.Map<String, java.util.List<String>> warnings) {
            return new CutRateResponse(
                    rate.getCutRateId(),
                    rate.getCompanyId(),
                    rate.getName(),
                    rate.getMinSizesPerSheet(),
                    rate.getMaxSizesPerSheet(),
                    rate.getCutValue(),
                    rate.isState(),
                    rate.getCreationDate(),
                    rate.getPaperTypeId(),
                    rate.getPackageUnit(),
                    rate.getSheetsFrom(),
                    rate.getSheetsTo(),
                    warnings.getOrDefault(rate.getCutRateId(), java.util.List.of())
            );
        }
    }
}
