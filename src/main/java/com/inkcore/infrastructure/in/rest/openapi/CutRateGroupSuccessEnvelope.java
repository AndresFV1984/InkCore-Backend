package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.cutrates.CutRateController;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "CutRateGroupSuccessEnvelope", description = "Grupo de tramos guardado: tarifas resultantes y avisos (tramos inactivados o eliminados)")
public record CutRateGroupSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-10T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = CutRateController.CutRateGroupResponse.class)
        CutRateController.CutRateGroupResponse data
) {
}
