package com.inkcore.infrastructure.in.rest.devices;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "TestConnectionRequest", description = "Credenciales ISAPI para probar sin registrar el terminal")
public record TestConnectionRequest(
        @NotBlank
        @Schema(description = "IP o hostname", example = "192.168.1.64", requiredMode = Schema.RequiredMode.REQUIRED)
        String ipAddress,
        @Min(1) @Max(65535)
        @Schema(description = "Puerto ISAPI", example = "80", requiredMode = Schema.RequiredMode.REQUIRED)
        int port,
        @NotBlank
        @Schema(description = "Protocolo", allowableValues = {"http", "https"}, example = "http",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String protocol,
        @Schema(description = "Verificar TLS", example = "false")
        boolean verifyTls,
        @NotBlank
        @Schema(description = "Usuario ISAPI", example = "admin", requiredMode = Schema.RequiredMode.REQUIRED)
        String username,
        @NotBlank
        @Schema(description = "Contraseña ISAPI", example = "DevicePassword123!",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String password
) {
}
