package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.companysettings.CompanySettingsController;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "CompanySettingsSuccessEnvelope", description = "Respuesta de la configuración general de la compañía")
public record CompanySettingsSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-27T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = CompanySettingsController.CompanySettingsResponse.class)
        CompanySettingsController.CompanySettingsResponse data
) {
}
