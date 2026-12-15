package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.postpressrates.PostpressThousandRateController;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "PostpressThousandRateDeleteSuccessEnvelope", description = "Tramos eliminados o inactivados (avisos)")
public record PostpressThousandRateDeleteSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-12T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = PostpressThousandRateController.DeleteResponse.class)
        PostpressThousandRateController.DeleteResponse data
) {
}
