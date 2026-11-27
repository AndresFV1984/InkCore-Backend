package com.inkcore.infrastructure.in.rest.inkpresets;

import com.inkcore.application.inkpreset.InkPresetApplicationService;
import com.inkcore.application.inkpreset.InkPresetApplicationService.GeometryOverrides;
import com.inkcore.domain.inkpreset.ports.out.PresetExporter;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.InkCalibrationCurveListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPaperProfileListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPaperProfileSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPresetFeedbackListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPresetFeedbackSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPresetJobListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPresetJobSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPressProfileListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.InkPressProfileSuccessEnvelope;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkCalibrationCurveEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPaperProfileEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPresetFeedbackEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPresetJobEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPressProfileEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ink-presets")
@Tag(
        name = "Preajuste de tinta CPC",
        description = "Perfiles CPC, jobs de preajuste por OP y feedback de aperturas"
)
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
public class InkPresetController {

    private final InkPresetApplicationService service;
    private final PresetExporter presetExporter;
    private final ApiResponseFactory responseFactory;

    public InkPresetController(
            InkPresetApplicationService service,
            PresetExporter presetExporter,
            ApiResponseFactory responseFactory
    ) {
        this.service = service;
        this.presetExporter = presetExporter;
        this.responseFactory = responseFactory;
    }

    @GetMapping("/press-profiles")
    @Operation(
            operationId = "listInkPressProfiles",
            summary = "Listar perfiles de máquina CPC",
            description = "Perfiles de prensa (zonas, ancho útil, márgenes) de la compañía del JWT. "
                    + "Semilla: Heidelberg GTO VP 52 ligada a machineType=impresion-preajuste."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Perfiles de prensa",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPressProfileListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "PerfilesPrensa", value = InkPresetSwaggerExamples.PRESS_PROFILE_LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<InkPressProfileEntity>>> pressProfiles(
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.okStandard(httpRequest, service.listPressProfiles(authentication));
    }

    @PostMapping("/press-profiles")
    @Operation(
            operationId = "createInkPressProfile",
            summary = "Crear perfil de máquina CPC",
            description = "machineId opcional; si se envía debe ser una máquina impresion-preajuste de la compañía. "
                    + "zones default 16, usableWidthMm default 520 (GTO VP 52)."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Perfil creado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPressProfileSuccessEnvelope.class),
                    examples = @ExampleObject(name = "PerfilPrensaCreado", value = InkPresetSwaggerExamples.PRESS_PROFILE_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<InkPressProfileEntity>> createPressProfile(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = PressProfileRequest.class),
                            examples = @ExampleObject(name = "NuevoPerfilPrensa", value = InkPresetSwaggerExamples.PRESS_PROFILE_BODY)
                    )
            )
            @RequestBody PressProfileRequest body,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        PressProfileRequest req = body == null
                ? new PressProfileRequest(null, null, null, null, null, null, null, null, null, null)
                : body;
        return responseFactory.okStandard(
                httpRequest,
                service.createPressProfile(
                        req.name(),
                        req.machineId(),
                        req.zones() == null ? 16 : req.zones(),
                        req.usableWidthMm() == null ? 520 : req.usableWidthMm(),
                        req.gripperMarginMm(),
                        req.sideMarginMm(),
                        req.rotationDegrees(),
                        req.reverseZoneOrder(),
                        req.panelScaleMin(),
                        req.panelScaleMax(),
                        authentication
                )
        );
    }

    @GetMapping("/paper-profiles")
    @Operation(
            operationId = "listInkPaperProfiles",
            summary = "Listar perfiles tinta/papel",
            description = "Combinaciones papel/tinta calibrables bajo un perfil de prensa."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Perfiles papel/tinta",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPaperProfileListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "PerfilesPapel", value = InkPresetSwaggerExamples.PAPER_PROFILE_LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<InkPaperProfileEntity>>> paperProfiles(
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.okStandard(httpRequest, service.listPaperProfiles(authentication));
    }

    @PostMapping("/paper-profiles")
    @Operation(
            operationId = "createInkPaperProfile",
            summary = "Crear perfil tinta/papel con curvas lineales v1",
            description = "Crea el perfil y siembra curvas CMYK lineales (versión 1)."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Perfil papel/tinta creado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPaperProfileSuccessEnvelope.class),
                    examples = @ExampleObject(name = "PerfilPapelCreado", value = InkPresetSwaggerExamples.PAPER_PROFILE_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<InkPaperProfileEntity>> createPaperProfile(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = PaperProfileRequest.class),
                            examples = @ExampleObject(name = "NuevoPerfilPapel", value = InkPresetSwaggerExamples.PAPER_PROFILE_BODY)
                    )
            )
            @RequestBody PaperProfileRequest body,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        if (body == null || body.inkPressProfileId() == null || body.inkPressProfileId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "inkPressProfileId es obligatorio");
        }
        return responseFactory.okStandard(
                httpRequest,
                service.createPaperProfile(
                        body.inkPressProfileId(),
                        body.paper(),
                        body.ink(),
                        authentication
                )
        );
    }

    @GetMapping("/paper-profiles/{id}/curves")
    @Operation(
            operationId = "listInkCalibrationCurves",
            summary = "Curvas de calibración (todas las versiones)",
            description = "Devuelve todas las versiones de curvas por canal del perfil papel/tinta."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Curvas",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkCalibrationCurveListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Curvas", value = InkPresetSwaggerExamples.CURVES_LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<InkCalibrationCurveEntity>>> curves(
            @Parameter(description = "ID del perfil papel/tinta", example = InkPresetSwaggerExamples.PAPER_PROFILE_ID)
            @PathVariable("id") String id,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.okStandard(httpRequest, service.listCurves(id, authentication));
    }

    @GetMapping
    @Operation(
            operationId = "listInkPresetJobs",
            summary = "Historial de jobs de preajuste (filtrable por OP)",
            description = "productionOrderId filtra por OP; q busca en jobName/fileName."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Jobs",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPresetJobListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Jobs", value = InkPresetSwaggerExamples.JOB_LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<InkPresetJobEntity>>> list(
            @Parameter(description = "Filtrar por OP", example = InkPresetSwaggerExamples.PRODUCTION_ORDER_ID)
            @RequestParam(value = "productionOrderId", required = false) String productionOrderId,
            @Parameter(description = "Texto libre (nombre/archivo)")
            @RequestParam(value = "q", required = false) String q,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.okStandard(
                httpRequest,
                service.listJobs(authentication, productionOrderId, q)
        );
    }

    @GetMapping("/{id}")
    @Operation(
            operationId = "getInkPresetJob",
            summary = "Detalle de job",
            description = "Incluye cobertura, llaves, warnings y auditoría adjustedBy/adjustedAt."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Job",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPresetJobSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Job", value = InkPresetSwaggerExamples.JOB_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<InkPresetJobEntity>> get(
            @Parameter(description = "ID del job", example = InkPresetSwaggerExamples.JOB_ID)
            @PathVariable("id") String id,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.okStandard(httpRequest, service.getJob(id, authentication));
    }

    @DeleteMapping("/{id}")
    @Operation(
            operationId = "deleteInkPresetJob",
            summary = "Eliminar preajuste CPC de una OP (feedback incluido)",
            description = "Borra el job y su historial de feedback."
    )
    @ApiResponse(responseCode = "204", description = "Eliminado")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID del job", example = InkPresetSwaggerExamples.JOB_ID)
            @PathVariable("id") String id,
            Authentication authentication
    ) {
        service.deleteJob(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/separation-preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            operationId = "previewInkPresetSeparation",
            summary = "Miniatura PNG de TIFF 1-bit para orientar / inspeccionar",
            description = "Decodifica el TIFF CTP (sin persistir) y devuelve PNG cobertura→gris "
                    + "(papel claro / tinta oscura; la UI invierte). Query maxEdge: lado largo "
                    + "(card ~960, inspección ~4096). regionX/Y/W/H opcionales [0–1] para detalle local."
    )
    @ApiResponse(
            responseCode = "200",
            description = "PNG de vista previa",
            content = @Content(mediaType = MediaType.IMAGE_PNG_VALUE)
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<byte[]> separationPreview(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "page", required = false) String page,
            @RequestParam(value = "maxEdge", required = false) Integer maxEdge,
            @RequestParam(value = "regionX", required = false) Double regionX,
            @RequestParam(value = "regionY", required = false) Double regionY,
            @RequestParam(value = "regionW", required = false) Double regionW,
            @RequestParam(value = "regionH", required = false) Double regionH,
            Authentication authentication
    ) throws Exception {
        Integer pageNum = null;
        if (page != null && !page.isBlank()) {
            pageNum = Integer.parseInt(page.trim());
        }
        byte[] png = service.renderSeparationPreviewPng(
                file, pageNum, maxEdge, regionX, regionY, regionW, regionH, authentication
        );
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header("Cache-Control", "private, max-age=300")
                .body(png);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            operationId = "createInkPresetJob",
            summary = "Crear preajuste (prioridad TIFF > CIP3 > JDF > PDF)",
            description = "Multipart: uno o varios `file` (TIFF 1-bit C/M/Y/K sueltos, multipágina, "
                    + "CIP3/PPF, JDF o PDF) + machineProfileId + inkPaperProfileId + productionOrderId. "
                    + "page, jobName, colorPlanchaId y overrides de geometría "
                    + "(gripperMarginMm, sideMarginMm, rotationDegrees, reverseZoneOrder) son opcionales "
                    + "(TIFF no trae pinza/orientación; se piden al cargar el archivo)."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Job creado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPresetJobSuccessEnvelope.class),
                    examples = @ExampleObject(name = "JobCreado", value = InkPresetSwaggerExamples.JOB_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<InkPresetJobEntity>> create(
            @Parameter(
                    description = "Uno o más archivos: TIFF 1-bit (C/M/Y/K sueltos o multipágina), CIP3/PPF, JDF o PDF",
                    required = true
            )
            @RequestPart("file") MultipartFile[] files,
            @Parameter(description = "ID perfil prensa CPC", required = true, example = InkPresetSwaggerExamples.PRESS_PROFILE_ID)
            @RequestParam("machineProfileId") String machineProfileId,
            @Parameter(description = "ID perfil papel/tinta", required = true, example = InkPresetSwaggerExamples.PAPER_PROFILE_ID)
            @RequestParam("inkPaperProfileId") String inkPaperProfileId,
            @Parameter(description = "ID orden de producción", required = true, example = InkPresetSwaggerExamples.PRODUCTION_ORDER_ID)
            @RequestParam("productionOrderId") String productionOrderId,
            @Parameter(description = "Página (PDF); default 1", example = "1")
            @RequestParam(value = "page", required = false) String page,
            @Parameter(description = "Nombre del job", example = "Cubierta 4/0 GTO")
            @RequestParam(value = "jobName", required = false) String jobName,
            @Parameter(description = "ID color/plancha de la OP", example = "plate-cyan-001")
            @RequestParam(value = "colorPlanchaId", required = false) String colorPlanchaId,
            @Parameter(
                    description = "Escala de /HDMZoneCoverageValue si el PPF no la declara: "
                            + "PERCENT_0_100 (default), UINT8_0_255, FRACTION_0_1"
            )
            @RequestParam(value = "ppfCoverageScale", required = false) String ppfCoverageScale,
            @Parameter(description = "Override pinza mm (si el archivo no la declara)")
            @RequestParam(value = "gripperMarginMm", required = false) Double gripperMarginMm,
            @Parameter(description = "Override margen lateral mm por lado")
            @RequestParam(value = "sideMarginMm", required = false) Double sideMarginMm,
            @Parameter(description = "Override rotación TIFF 0/90/180/270")
            @RequestParam(value = "rotationDegrees", required = false) Integer rotationDegrees,
            @Parameter(description = "Override: true = zona 1 a la derecha")
            @RequestParam(value = "reverseZoneOrder", required = false) Boolean reverseZoneOrder,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) throws Exception {
        Integer pageNum = null;
        if (page != null && !page.isBlank()) {
            pageNum = Integer.parseInt(page.trim());
        }
        InkPresetJobEntity job = service.createJob(
                files == null ? List.of() : List.of(files),
                machineProfileId,
                inkPaperProfileId,
                pageNum,
                jobName,
                productionOrderId,
                colorPlanchaId,
                parsePpfCoverageScale(ppfCoverageScale),
                new GeometryOverrides(
                        gripperMarginMm,
                        sideMarginMm,
                        rotationDegrees,
                        reverseZoneOrder
                ),
                authentication
        );
        return responseFactory.okStandard(httpRequest, job);
    }

    private static com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale parsePpfCoverageScale(
            String raw
    ) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim().toUpperCase(java.util.Locale.ROOT).replace('-', '_');
        return switch (t) {
            case "PERCENT_0_100", "PERCENT", "PCT", "100" ->
                    com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale.PERCENT_0_100;
            case "UINT8_0_255", "UINT8", "8BIT", "255" ->
                    com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale.UINT8_0_255;
            case "FRACTION_0_1", "FRACTION", "UNIT", "1" ->
                    com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale.FRACTION_0_1;
            default -> throw new IllegalArgumentException(
                    "ppfCoverageScale inválida: " + raw
                            + " (use PERCENT_0_100, UINT8_0_255 o FRACTION_0_1)"
            );
        };
    }

    @GetMapping("/{id}/feedback")
    @Operation(
            operationId = "listInkPresetFeedback",
            summary = "Historial de ajustes de llaves (quién / cuándo)",
            description = "Feedback append-only; el job también refleja adjustedBy/adjustedAt del último ajuste."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Historial",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPresetFeedbackListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "FeedbackList", value = InkPresetSwaggerExamples.FEEDBACK_LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<InkPresetFeedbackEntity>>> listFeedback(
            @Parameter(description = "ID del job", example = InkPresetSwaggerExamples.JOB_ID)
            @PathVariable("id") String id,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.okStandard(httpRequest, service.listFeedback(id, authentication));
    }

    @PostMapping("/{id}/feedback")
    @Operation(
            operationId = "addInkPresetFeedback",
            summary = "Registrar ajuste de llaves / densidades (persiste aperturas y auditoría)",
            description = "finalValues actualiza key_values_json del job. learn=true puede generar nueva versión de curvas."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Feedback registrado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = InkPresetFeedbackSuccessEnvelope.class),
                    examples = @ExampleObject(name = "FeedbackCreado", value = InkPresetSwaggerExamples.FEEDBACK_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<InkPresetFeedbackEntity>> feedback(
            @Parameter(description = "ID del job", example = InkPresetSwaggerExamples.JOB_ID)
            @PathVariable("id") String id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = FeedbackRequest.class),
                            examples = @ExampleObject(name = "RegistrarFeedback", value = InkPresetSwaggerExamples.FEEDBACK_BODY)
                    )
            )
            @RequestBody FeedbackRequest body,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        FeedbackRequest req = body == null ? new FeedbackRequest(null, null, null, false) : body;
        return responseFactory.okStandard(
                httpRequest,
                service.addFeedback(
                        id,
                        req.finalValues(),
                        req.measuredDensities(),
                        req.notes(),
                        Boolean.TRUE.equals(req.learn()),
                        authentication
                )
        );
    }

    @GetMapping("/{id}/export")
    @Operation(
            operationId = "exportInkPresetJob",
            summary = "Exportar a CIP3/JDF/PDF (stub: aún no implementado)",
            description = "format: OPERATOR_SHEET_PDF | CIP3_PPF | JDF_CIP4. Hoy responde 501."
    )
    @ApiResponse(responseCode = "200", description = "Binario exportado")
    @ApiResponse(responseCode = "501", description = "Export aún no implementado")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<byte[]> export(
            @Parameter(description = "ID del job", example = InkPresetSwaggerExamples.JOB_ID)
            @PathVariable("id") String id,
            @Parameter(
                    description = "Formato de exportación",
                    example = "OPERATOR_SHEET_PDF",
                    schema = @Schema(allowableValues = {"OPERATOR_SHEET_PDF", "CIP3_PPF", "JDF_CIP4"})
            )
            @RequestParam(value = "format", defaultValue = "OPERATOR_SHEET_PDF") String format,
            Authentication authentication
    ) {
        // Cablea PresetExporter; hoy siempre lanza UnsupportedOperationException.
        service.getJob(id, authentication);
        PresetExporter.Format fmt;
        try {
            fmt = PresetExporter.Format.valueOf(format.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "format inválido: " + format);
        }
        try {
            byte[] bytes = presetExporter.export(fmt, null, null, id);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(bytes);
        } catch (UnsupportedOperationException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, ex.getMessage());
        }
    }

    @Schema(name = "InkPressProfileRequest", description = "Alta de perfil de prensa CPC")
    public record PressProfileRequest(
            @Schema(description = "Nombre del perfil", example = "Heidelberg GTO VP 52")
            String name,
            @Schema(description = "Máquina impresion-preajuste", example = InkPresetSwaggerExamples.MACHINE_ID)
            String machineId,
            @Schema(description = "Zonas de tintero", example = "16")
            Integer zones,
            @Schema(description = "Ancho útil mm", example = "520")
            Double usableWidthMm,
            @Schema(description = "Margen pinza mm", example = "0")
            Double gripperMarginMm,
            @Schema(description = "Margen lateral mm", example = "0")
            Double sideMarginMm,
            @Schema(description = "Rotación grados", allowableValues = {"0", "90", "180", "270"}, example = "0")
            Integer rotationDegrees,
            @Schema(description = "Invertir orden de zonas", example = "false")
            Boolean reverseZoneOrder,
            @Schema(description = "Escala mínima panel", example = "2")
            Double panelScaleMin,
            @Schema(description = "Escala máxima panel", example = "16")
            Double panelScaleMax
    ) {
    }

    @Schema(name = "InkPaperProfileRequest", description = "Alta de perfil papel/tinta CPC")
    public record PaperProfileRequest(
            @Schema(description = "ID perfil prensa", example = InkPresetSwaggerExamples.PRESS_PROFILE_ID, requiredMode = Schema.RequiredMode.REQUIRED)
            String inkPressProfileId,
            @Schema(description = "Papel", example = "Couché 150 g")
            String paper,
            @Schema(description = "Tinta", example = "Offset estándar")
            String ink
    ) {
    }

    @Schema(name = "InkPresetFeedbackRequest", description = "Ajuste de llaves / densidades")
    public record FeedbackRequest(
            @Schema(description = "Aperturas finales por canal (array de % por zona)")
            Map<String, Object> finalValues,
            @Schema(description = "Densidades medidas por canal (opcional)")
            Map<String, Object> measuredDensities,
            @Schema(description = "Nota libre", example = "Ajuste de arranque GTO VP 52")
            String notes,
            @Schema(description = "Si true, puede aprender y versionar curvas", example = "false")
            Boolean learn
    ) {
    }
}
