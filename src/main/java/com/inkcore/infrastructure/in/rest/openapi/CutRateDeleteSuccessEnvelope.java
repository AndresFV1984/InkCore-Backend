package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.cutrates.CutRateController;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "CutRateDeleteSuccessEnvelope", description = "Resultado de eliminar tramos: avisos de los que se inactivaron por estar usados en OP")
public record CutRateDeleteSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-10T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = CutRateController.CutRateDeleteResponse.class)
        CutRateController.CutRateDeleteResponse data
) {
}
