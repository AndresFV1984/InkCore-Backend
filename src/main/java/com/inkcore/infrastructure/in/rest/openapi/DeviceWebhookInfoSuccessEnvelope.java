package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.application.accessdevice.usecase.GetDeviceWebhookInfoUseCase;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "DeviceWebhookInfoSuccessEnvelope", description = "URL/token del webhook del terminal")
public record DeviceWebhookInfoSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-20T20:00:00Z")
        Instant timestamp,
        @Schema(implementation = GetDeviceWebhookInfoUseCase.WebhookInfo.class)
        GetDeviceWebhookInfoUseCase.WebhookInfo data
) {
}
