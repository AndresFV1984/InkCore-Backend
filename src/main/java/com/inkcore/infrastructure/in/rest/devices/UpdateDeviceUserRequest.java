package com.inkcore.infrastructure.in.rest.devices;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

@Schema(name = "UpdateDeviceUserRequest", description = "Actualiza employeeNo / consentimiento del mapa usuario-terminal")
public record UpdateDeviceUserRequest(
        @NotBlank
        @Schema(description = "employeeNo en el terminal", example = "1001",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String employeeNo,
        Instant consentAt,
        @Schema(example = "Consentimiento actualizado")
        String consentNote
) {
}
