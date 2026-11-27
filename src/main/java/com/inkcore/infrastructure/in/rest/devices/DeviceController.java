package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.application.accessdevice.AccessDeviceResponseAssembler;
import com.inkcore.application.accessdevice.usecase.ApplyDeviceConfigUseCase;
import com.inkcore.application.accessdevice.usecase.DeactivateAccessDeviceUseCase;
import com.inkcore.application.accessdevice.usecase.DeleteDeviceUserUseCase;
import com.inkcore.application.accessdevice.usecase.GetAccessDeviceByIdUseCase;
import com.inkcore.application.accessdevice.usecase.GetDeviceWebhookInfoUseCase;
import com.inkcore.application.accessdevice.usecase.ListAccessDevicesUseCase;
import com.inkcore.application.accessdevice.usecase.ListAttendanceEventsUseCase;
import com.inkcore.application.accessdevice.usecase.ListDeviceSyncLogsUseCase;
import com.inkcore.application.accessdevice.usecase.ListDeviceUsersUseCase;
import com.inkcore.application.accessdevice.usecase.OpenDeviceDoorUseCase;
import com.inkcore.application.accessdevice.usecase.RegenerateDeviceWebhookTokenUseCase;
import com.inkcore.application.accessdevice.usecase.RegisterAccessDeviceCommand;
import com.inkcore.application.accessdevice.usecase.ScheduleInput;
import com.inkcore.application.accessdevice.usecase.RegisterAccessDeviceUseCase;
import com.inkcore.application.accessdevice.usecase.RegisterDeviceUserUseCase;
import com.inkcore.application.accessdevice.usecase.SyncDeviceEventsUseCase;
import com.inkcore.application.accessdevice.usecase.SyncDeviceTimeUseCase;
import com.inkcore.application.accessdevice.usecase.SyncDeviceUserUseCase;
import com.inkcore.application.accessdevice.usecase.TestDeviceConnectionUseCase;
import com.inkcore.application.accessdevice.usecase.UpdateAccessDeviceCommand;
import com.inkcore.application.accessdevice.usecase.UpdateAccessDeviceUseCase;
import com.inkcore.application.accessdevice.usecase.UpdateDeviceUserUseCase;
import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.accessdevice.model.DeviceConnectionParams;
import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.AccessDeviceListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.AccessDeviceSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.AttendanceEventListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.DeviceProbeSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.DeviceSyncLogListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.DeviceUserMapListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.DeviceUserMapSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.DeviceWebhookInfoSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.shared.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/devices")
@Tag(
        name = "Terminales de acceso",
        description = "Hikvision: CRUD, webhookBaseUrl, apply-config, sync, marcajes y bitácora "
                + "(device_sync_logs). Webhook /hikvision/events/{token} está oculto."
)
@SecurityRequirement(name = "bearerAuth")
public class DeviceController {

    private final AuthenticatedCompanyResolver companyResolver;
    private final ApiResponseFactory responseFactory;
    private final RegisterAccessDeviceUseCase registerAccessDeviceUseCase;
    private final UpdateAccessDeviceUseCase updateAccessDeviceUseCase;
    private final ListAccessDevicesUseCase listAccessDevicesUseCase;
    private final GetAccessDeviceByIdUseCase getAccessDeviceByIdUseCase;
    private final DeactivateAccessDeviceUseCase deactivateAccessDeviceUseCase;
    private final TestDeviceConnectionUseCase testDeviceConnectionUseCase;
    private final ApplyDeviceConfigUseCase applyDeviceConfigUseCase;
    private final SyncDeviceTimeUseCase syncDeviceTimeUseCase;
    private final SyncDeviceEventsUseCase syncDeviceEventsUseCase;
    private final OpenDeviceDoorUseCase openDeviceDoorUseCase;
    private final ListAttendanceEventsUseCase listAttendanceEventsUseCase;
    private final ListDeviceSyncLogsUseCase listDeviceSyncLogsUseCase;
    private final GetDeviceWebhookInfoUseCase getDeviceWebhookInfoUseCase;
    private final ListDeviceUsersUseCase listDeviceUsersUseCase;
    private final RegisterDeviceUserUseCase registerDeviceUserUseCase;
    private final UpdateDeviceUserUseCase updateDeviceUserUseCase;
    private final DeleteDeviceUserUseCase deleteDeviceUserUseCase;
    private final SyncDeviceUserUseCase syncDeviceUserUseCase;
    private final AccessDeviceResponseAssembler accessDeviceResponseAssembler;
    private final RegenerateDeviceWebhookTokenUseCase regenerateDeviceWebhookTokenUseCase;

    public DeviceController(
            AuthenticatedCompanyResolver companyResolver,
            ApiResponseFactory responseFactory,
            RegisterAccessDeviceUseCase registerAccessDeviceUseCase,
            UpdateAccessDeviceUseCase updateAccessDeviceUseCase,
            ListAccessDevicesUseCase listAccessDevicesUseCase,
            GetAccessDeviceByIdUseCase getAccessDeviceByIdUseCase,
            DeactivateAccessDeviceUseCase deactivateAccessDeviceUseCase,
            TestDeviceConnectionUseCase testDeviceConnectionUseCase,
            ApplyDeviceConfigUseCase applyDeviceConfigUseCase,
            SyncDeviceTimeUseCase syncDeviceTimeUseCase,
            SyncDeviceEventsUseCase syncDeviceEventsUseCase,
            OpenDeviceDoorUseCase openDeviceDoorUseCase,
            ListAttendanceEventsUseCase listAttendanceEventsUseCase,
            ListDeviceSyncLogsUseCase listDeviceSyncLogsUseCase,
            GetDeviceWebhookInfoUseCase getDeviceWebhookInfoUseCase,
            ListDeviceUsersUseCase listDeviceUsersUseCase,
            RegisterDeviceUserUseCase registerDeviceUserUseCase,
            UpdateDeviceUserUseCase updateDeviceUserUseCase,
            DeleteDeviceUserUseCase deleteDeviceUserUseCase,
            SyncDeviceUserUseCase syncDeviceUserUseCase,
            AccessDeviceResponseAssembler accessDeviceResponseAssembler,
            RegenerateDeviceWebhookTokenUseCase regenerateDeviceWebhookTokenUseCase
    ) {
        this.companyResolver = companyResolver;
        this.responseFactory = responseFactory;
        this.registerAccessDeviceUseCase = registerAccessDeviceUseCase;
        this.updateAccessDeviceUseCase = updateAccessDeviceUseCase;
        this.listAccessDevicesUseCase = listAccessDevicesUseCase;
        this.getAccessDeviceByIdUseCase = getAccessDeviceByIdUseCase;
        this.deactivateAccessDeviceUseCase = deactivateAccessDeviceUseCase;
        this.testDeviceConnectionUseCase = testDeviceConnectionUseCase;
        this.applyDeviceConfigUseCase = applyDeviceConfigUseCase;
        this.syncDeviceTimeUseCase = syncDeviceTimeUseCase;
        this.syncDeviceEventsUseCase = syncDeviceEventsUseCase;
        this.openDeviceDoorUseCase = openDeviceDoorUseCase;
        this.listAttendanceEventsUseCase = listAttendanceEventsUseCase;
        this.listDeviceSyncLogsUseCase = listDeviceSyncLogsUseCase;
        this.getDeviceWebhookInfoUseCase = getDeviceWebhookInfoUseCase;
        this.listDeviceUsersUseCase = listDeviceUsersUseCase;
        this.registerDeviceUserUseCase = registerDeviceUserUseCase;
        this.updateDeviceUserUseCase = updateDeviceUserUseCase;
        this.deleteDeviceUserUseCase = deleteDeviceUserUseCase;
        this.syncDeviceUserUseCase = syncDeviceUserUseCase;
        this.accessDeviceResponseAssembler = accessDeviceResponseAssembler;
        this.regenerateDeviceWebhookTokenUseCase = regenerateDeviceWebhookTokenUseCase;
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "listAccessDevices",
            summary = "Listado paginado de terminales de la empresa del JWT",
            description = "Filtra por active si se envía. Incluye webhookBaseUrl y franjas."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Listado paginado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = AccessDeviceListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Listado", value = DeviceSwaggerExamples.LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PageResponse<AccessDeviceResponse>>> list(
            @Parameter(description = "true=solo activos, false=solo inactivos, omitir=todos")
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        PageResponse<AccessDeviceResponse> data = PageResponse.from(
                listAccessDevicesUseCase.execute(companyId, active, PageQuery.of(page, size)),
                accessDeviceResponseAssembler::toResponse
        );
        return responseFactory.okStandard(httpRequest, data);
    }

    @GetMapping("/get/{deviceId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "getAccessDevice", summary = "Detalle de un terminal")
    @ApiResponse(
            responseCode = "200",
            description = "Terminal",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = AccessDeviceSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Detalle", value = DeviceSwaggerExamples.DEVICE)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<AccessDeviceResponse>> get(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                accessDeviceResponseAssembler.toResponse(
                        getAccessDeviceByIdUseCase.execute(deviceId, companyId)
                )
        );
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "registerAccessDevice",
            summary = "Registra un terminal (contraseña cifrada; no se devuelve)",
            description = "webhookBaseUrl opcional. Si es null, el webhook se arma con DEVICE_PUBLIC_BASE_URL."
    )
    @ApiResponse(
            responseCode = "201",
            description = "Terminal creado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = AccessDeviceSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Creado", value = DeviceSwaggerExamples.CREATED)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<AccessDeviceResponse>> register(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RegisterAccessDeviceRequest.class),
                            examples = @ExampleObject(name = "Registro", value = DeviceSwaggerExamples.REGISTER_BODY)
                    )
            )
            @Valid @RequestBody RegisterAccessDeviceRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        String userId = companyResolver.resolveUserId(authentication);
        var created = registerAccessDeviceUseCase.execute(new RegisterAccessDeviceCommand(
                companyId,
                userId,
                request.name(),
                request.description(),
                request.location(),
                request.model(),
                request.serialNumber(),
                request.ipAddress(),
                request.port(),
                request.protocol(),
                request.verifyTls(),
                request.username(),
                request.password(),
                request.timezone(),
                request.attendanceMode(),
                request.defaultDirection(),
                request.webhookEnabled() == null || request.webhookEnabled(),
                request.webhookBaseUrl(),
                request.syncLogRetentionDays(),
                request.syncLogMaxPerDevice(),
                mapScheduleInputs(request.schedules())
        ));
        return responseFactory.created(
                httpRequest,
                "CREATED",
                "Device registered",
                accessDeviceResponseAssembler.toResponse(created)
        );
    }

    @PutMapping("/update/{deviceId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "updateAccessDevice",
            summary = "Actualiza un terminal",
            description = "password null = no cambiar. schedules null = no tocar franjas."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Terminal actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = AccessDeviceSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Actualizado", value = DeviceSwaggerExamples.DEVICE)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<AccessDeviceResponse>> update(
            @PathVariable String deviceId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdateAccessDeviceRequest.class),
                            examples = @ExampleObject(name = "Actualizacion", value = DeviceSwaggerExamples.UPDATE_BODY)
                    )
            )
            @Valid @RequestBody UpdateAccessDeviceRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        var updated = updateAccessDeviceUseCase.execute(new UpdateAccessDeviceCommand(
                companyId,
                deviceId,
                request.name(),
                request.description(),
                request.location(),
                request.model(),
                request.serialNumber(),
                request.ipAddress(),
                request.port(),
                request.protocol(),
                request.verifyTls(),
                request.username(),
                request.password(),
                request.timezone(),
                request.attendanceMode(),
                request.defaultDirection(),
                request.webhookEnabled(),
                request.webhookBaseUrl(),
                request.syncLogRetentionDays(),
                request.syncLogMaxPerDevice(),
                mapScheduleInputsOrNull(request.schedules())
        ));
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                accessDeviceResponseAssembler.toResponse(updated)
        );
    }

    @PostMapping("/deactivate/{deviceId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "deactivateAccessDevice", summary = "Desactiva un terminal")
    @ApiResponse(
            responseCode = "200",
            description = "Terminal desactivado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = AccessDeviceSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Desactivado", value = DeviceSwaggerExamples.DEVICE)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<AccessDeviceResponse>> deactivate(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                accessDeviceResponseAssembler.toResponse(
                        deactivateAccessDeviceUseCase.execute(deviceId, companyId)
                )
        );
    }

    @PostMapping("/{deviceId}/regenerate-webhook-token")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "regenerateDeviceWebhookToken",
            summary = "Regenera el token del webhook del terminal",
            description = "Invalida el token anterior. Devuelve la URL armada con webhookBaseUrl o la del servidor."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Nuevo token / URL",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceWebhookInfoSuccessEnvelope.class),
                    examples = @ExampleObject(name = "WebhookInfo", value = DeviceSwaggerExamples.WEBHOOK_INFO)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<GetDeviceWebhookInfoUseCase.WebhookInfo>> regenerateWebhookToken(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        regenerateDeviceWebhookTokenUseCase.execute(deviceId, companyId);
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                getDeviceWebhookInfoUseCase.execute(deviceId, companyId)
        );
    }

    @PostMapping(value = "/test-connection", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "testAccessDeviceConnection",
            summary = "Prueba conexión ISAPI sin registrar terminal"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Probe ISAPI",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceProbeSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Probe", value = DeviceSwaggerExamples.PROBE)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<DeviceProbeResponse>> testConnection(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TestConnectionRequest.class),
                            examples = @ExampleObject(name = "ProbeBody", value = DeviceSwaggerExamples.TEST_CONNECTION_BODY)
                    )
            )
            @Valid @RequestBody TestConnectionRequest request,
            HttpServletRequest httpRequest
    ) {
        DeviceConnectionParams params = new DeviceConnectionParams(
                request.protocol(),
                request.ipAddress(),
                request.port(),
                request.verifyTls(),
                request.username(),
                request.password()
        );
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                DeviceProbeResponse.from(testDeviceConnectionUseCase.executeProbe(params))
        );
    }

    @PostMapping("/{deviceId}/test")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "testRegisteredAccessDevice", summary = "Prueba conexión de un terminal registrado")
    @ApiResponse(
            responseCode = "200",
            description = "Probe ISAPI",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceProbeSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Probe", value = DeviceSwaggerExamples.PROBE)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<DeviceProbeResponse>> testDevice(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                DeviceProbeResponse.from(testDeviceConnectionUseCase.executeForDevice(deviceId, companyId))
        );
    }

    @PostMapping("/{deviceId}/apply-config")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "applyAccessDeviceConfig",
            summary = "Aplica configuración al terminal (webhook, franjas, reloj)",
            description = "Registra resultado en device_sync_logs."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Pasos aplicados",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "ApplyConfig", value = DeviceSwaggerExamples.APPLY_CONFIG)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<Map<String, Object>>> applyConfig(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        Map<String, Object> steps = applyDeviceConfigUseCase.execute(deviceId, companyId);
        return responseFactory.success(httpRequest, HttpStatus.OK, steps);
    }

    private static List<ScheduleInput> mapScheduleInputs(List<ScheduleRequest> schedules) {
        if (schedules == null || schedules.isEmpty()) {
            return List.of();
        }
        return schedules.stream()
                .map(s -> new ScheduleInput(
                        s.status(),
                        s.startTime(),
                        s.endTime(),
                        s.daysOfWeek(),
                        s.active()
                ))
                .toList();
    }

    private static List<ScheduleInput> mapScheduleInputsOrNull(List<ScheduleRequest> schedules) {
        if (schedules == null) {
            return null;
        }
        return mapScheduleInputs(schedules);
    }

    @PostMapping("/{deviceId}/sync-time")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "syncAccessDeviceTime", summary = "Sincroniza reloj del terminal")
    @ApiResponse(
            responseCode = "200",
            description = "Reloj sincronizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "SyncTime", value = DeviceSwaggerExamples.SYNC_TIME)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<Map<String, String>>> syncTime(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        syncDeviceTimeUseCase.execute(deviceId, companyId);
        return responseFactory.success(httpRequest, HttpStatus.OK, Map.of("status", "synced"));
    }

    @PostMapping("/{deviceId}/sync-events")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "syncAccessDeviceEvents",
            summary = "Sincroniza marcajes por ISAPI (poll)",
            description = "Ingiere eventos y deja traza en device_sync_logs."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cantidad ingerida",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "SyncEvents", value = DeviceSwaggerExamples.SYNC_EVENTS)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<Map<String, Integer>>> syncEvents(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        int count = syncDeviceEventsUseCase.execute(deviceId, companyId);
        return responseFactory.success(httpRequest, HttpStatus.OK, Map.of("ingested", count));
    }

    @PostMapping("/{deviceId}/open-door")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "openAccessDeviceDoor", summary = "Abre la puerta remota del terminal")
    @ApiResponse(
            responseCode = "200",
            description = "Puerta abierta",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "OpenDoor", value = DeviceSwaggerExamples.OPEN_DOOR)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<Map<String, String>>> openDoor(
            @PathVariable String deviceId,
            @Parameter(description = "Índice de puerta ISAPI", example = "1")
            @RequestParam(defaultValue = "1") int doorIndex,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        openDeviceDoorUseCase.execute(deviceId, companyId, doorIndex);
        return responseFactory.success(httpRequest, HttpStatus.OK, Map.of("status", "opened"));
    }

    @GetMapping("/{deviceId}/events")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "listAccessDeviceEvents", summary = "Listado paginado de marcajes del terminal")
    @ApiResponse(
            responseCode = "200",
            description = "Marcajes",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = AttendanceEventListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Events", value = DeviceSwaggerExamples.EVENTS)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PageResponse<AttendanceEventResponse>>> events(
            @PathVariable String deviceId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        PageResponse<AttendanceEventResponse> data = PageResponse.from(
                listAttendanceEventsUseCase.execute(deviceId, companyId, PageQuery.of(page, size)),
                AttendanceEventResponse::from
        );
        return responseFactory.okStandard(httpRequest, data);
    }

    @GetMapping("/{deviceId}/logs")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "listAccessDeviceSyncLogs",
            summary = "Bitácora de sync / acciones / errores del terminal",
            description = "Lee device_sync_logs (test_connection, apply_config, sync_events, webhook errors, etc.)."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Logs paginados",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceSyncLogListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Logs", value = DeviceSwaggerExamples.LOGS)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PageResponse<DeviceSyncLogResponse>>> logs(
            @PathVariable String deviceId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        PageResponse<DeviceSyncLogResponse> data = PageResponse.from(
                listDeviceSyncLogsUseCase.execute(deviceId, companyId, PageQuery.of(page, size)),
                DeviceSyncLogResponse::from
        );
        return responseFactory.okStandard(httpRequest, data);
    }

    @GetMapping("/{deviceId}/webhook-info")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "getAccessDeviceWebhookInfo",
            summary = "URL y token del webhook del terminal",
            description = "La URL usa webhookBaseUrl del dispositivo o DEVICE_PUBLIC_BASE_URL del servidor."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Webhook info",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceWebhookInfoSuccessEnvelope.class),
                    examples = @ExampleObject(name = "WebhookInfo", value = DeviceSwaggerExamples.WEBHOOK_INFO)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<GetDeviceWebhookInfoUseCase.WebhookInfo>> webhookInfo(
            @PathVariable String deviceId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                getDeviceWebhookInfoUseCase.execute(deviceId, companyId)
        );
    }

    @GetMapping("/{deviceId}/users/list")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "listAccessDeviceUsers", summary = "Usuarios enrolados en el terminal")
    @ApiResponse(
            responseCode = "200",
            description = "Mapas usuario-terminal",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceUserMapListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "Users", value = DeviceSwaggerExamples.USERS_LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PageResponse<DeviceUserMapResponse>>> listUsers(
            @PathVariable String deviceId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        PageResponse<DeviceUserMapResponse> data = PageResponse.from(
                listDeviceUsersUseCase.execute(deviceId, companyId, PageQuery.of(page, size)),
                DeviceUserMapResponse::from
        );
        return responseFactory.okStandard(httpRequest, data);
    }

    @PostMapping("/{deviceId}/users/register")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "registerAccessDeviceUser", summary = "Enrola un usuario InkCore en el terminal")
    @ApiResponse(
            responseCode = "201",
            description = "Usuario enrolado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceUserMapSuccessEnvelope.class),
                    examples = @ExampleObject(name = "UserCreated", value = DeviceSwaggerExamples.USER_CREATED)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<DeviceUserMapResponse>> registerUser(
            @PathVariable String deviceId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RegisterDeviceUserRequest.class),
                            examples = @ExampleObject(name = "RegisterUser", value = DeviceSwaggerExamples.REGISTER_USER_BODY)
                    )
            )
            @Valid @RequestBody RegisterDeviceUserRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        List<RegisterDeviceUserUseCase.CredentialInput> credentials = request.credentials() == null ? List.of()
                : request.credentials().stream()
                .map(c -> new RegisterDeviceUserUseCase.CredentialInput(
                        c.credentialType(),
                        c.cardNo(),
                        c.faceObjectKey(),
                        c.fingerprintSlots(),
                        c.rawMetaJson()
                )).toList();
        DeviceUserMap map = registerDeviceUserUseCase.execute(new RegisterDeviceUserUseCase.RegisterDeviceUserCommand(
                companyId,
                deviceId,
                request.userId(),
                request.employeeNo(),
                request.consentAt(),
                request.consentNote(),
                credentials
        ));
        return responseFactory.created(httpRequest, "CREATED", "Device user enrolled", DeviceUserMapResponse.from(map));
    }

    @PutMapping("/{deviceId}/users/update/{mapId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "updateAccessDeviceUser", summary = "Actualiza employeeNo / consentimiento")
    @ApiResponse(
            responseCode = "200",
            description = "Mapa actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceUserMapSuccessEnvelope.class),
                    examples = @ExampleObject(name = "UserUpdated", value = DeviceSwaggerExamples.USER_MAP)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<DeviceUserMapResponse>> updateUser(
            @PathVariable String deviceId,
            @PathVariable String mapId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdateDeviceUserRequest.class),
                            examples = @ExampleObject(name = "UpdateUser", value = DeviceSwaggerExamples.UPDATE_USER_BODY)
                    )
            )
            @Valid @RequestBody UpdateDeviceUserRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        getAccessDeviceByIdUseCase.execute(deviceId, companyId);
        DeviceUserMap map = updateDeviceUserUseCase.execute(
                mapId,
                companyId,
                request.employeeNo(),
                request.consentAt(),
                request.consentNote()
        );
        return responseFactory.success(httpRequest, HttpStatus.OK, DeviceUserMapResponse.from(map));
    }

    @DeleteMapping("/{deviceId}/users/delete/{mapId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "deleteAccessDeviceUser", summary = "Elimina el mapa usuario-terminal")
    @ApiResponse(
            responseCode = "200",
            description = "Eliminado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "Deleted", value = DeviceSwaggerExamples.DELETED)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<Map<String, String>>> deleteUser(
            @PathVariable String deviceId,
            @PathVariable String mapId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        getAccessDeviceByIdUseCase.execute(deviceId, companyId);
        deleteDeviceUserUseCase.execute(mapId, companyId);
        return responseFactory.success(httpRequest, HttpStatus.OK, Map.of("status", "deleted"));
    }

    @PostMapping("/{deviceId}/users/sync/{mapId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(operationId = "syncAccessDeviceUser", summary = "Sincroniza credenciales del usuario al terminal (ISAPI)")
    @ApiResponse(
            responseCode = "200",
            description = "Mapa tras sync",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = DeviceUserMapSuccessEnvelope.class),
                    examples = @ExampleObject(name = "UserSynced", value = DeviceSwaggerExamples.USER_MAP)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<DeviceUserMapResponse>> syncUser(
            @PathVariable String deviceId,
            @PathVariable String mapId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        getAccessDeviceByIdUseCase.execute(deviceId, companyId);
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                DeviceUserMapResponse.from(syncDeviceUserUseCase.execute(mapId, companyId))
        );
    }
}
