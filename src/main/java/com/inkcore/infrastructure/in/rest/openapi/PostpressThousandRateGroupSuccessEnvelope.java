package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.postpressrates.PostpressThousandRateController;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "PostpressThousandRateGroupSuccessEnvelope", description = "Tarifa por millar guardada: tramos resultantes y avisos")
public record PostpressThousandRateGroupSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-12T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = PostpressThousandRateController.GroupResponse.class)
        PostpressThousandRateController.GroupResponse data
) {
}
