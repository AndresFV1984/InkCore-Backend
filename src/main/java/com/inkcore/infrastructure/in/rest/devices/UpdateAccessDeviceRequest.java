package com.inkcore.infrastructure.in.rest.devices;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

@Schema(
        name = "UpdateAccessDeviceRequest",
        description = "Edición de terminal. password null = no cambiar. "
                + "schedules null = no tocar franjas; lista (aunque vacía) reemplaza las franjas. "
                + "webhookBaseUrl null = usar la URL pública del servidor."
)
public record UpdateAccessDeviceRequest(
        @NotBlank
        @Schema(description = "Nombre del terminal", example = "Portería principal",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String name,
        @Schema(description = "Descripción libre", example = "Terminal Hikvision DS-K1T320MFX")
        String description,
        @Schema(description = "Ubicación física", example = "Recepción")
        String location,
        @Schema(description = "Modelo del dispositivo", example = "DS-K1T320MFX")
        String model,
        @Schema(description = "Número de serie (único por compañía si se informa)")
        String serialNumber,
        @NotBlank
        @Schema(description = "IP o hostname LAN del terminal", example = "192.168.1.64",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String ipAddress,
        @Min(1) @Max(65535)
        @Schema(description = "Puerto ISAPI", example = "80", requiredMode = Schema.RequiredMode.REQUIRED)
        int port,
        @NotBlank
        @Schema(description = "Protocolo ISAPI", allowableValues = {"http", "https"}, example = "http",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String protocol,
        @Schema(description = "Verificar certificado TLS (solo https)", example = "false")
        boolean verifyTls,
        @NotBlank
        @Schema(description = "Usuario ISAPI del terminal", example = "admin",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String username,
        @Schema(description = "Nueva contraseña. Null u omitida = conservar la actual.",
                example = "DevicePassword123!")
        String password,
        @Schema(description = "Zona horaria IANA", example = "America/Bogota")
        String timezone,
        @Schema(description = "Modo de asistencia del terminal",
                allowableValues = {"manual", "auto", "manual_auto"}, example = "manual_auto")
        String attendanceMode,
        @Schema(description = "Dirección por defecto si no hay franja coincidente",
                allowableValues = {"check_in", "check_out"}, example = "check_in")
        String defaultDirection,
        @Schema(description = "true=webhook activo", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
        boolean webhookEnabled,
        @Schema(
                description = "Base URL pública para armar el webhook. Null = usar DEVICE_PUBLIC_BASE_URL del servidor.",
                example = "https://inkcore.example.com/InkCore-backend"
        )
        String webhookBaseUrl,
        @Min(1) @Max(3650)
        @Schema(description = "Días a conservar en la bitácora de sincronización", example = "14",
                requiredMode = Schema.RequiredMode.REQUIRED)
        int syncLogRetentionDays,
        @Min(10) @Max(100_000)
        @Schema(description = "Máximo de filas de bitácora por terminal", example = "200",
                requiredMode = Schema.RequiredMode.REQUIRED)
        int syncLogMaxPerDevice,
        @Schema(description = "Null = no cambiar franjas. Lista = reemplazo completo.")
        List<@Valid ScheduleRequest> schedules
) {
}
