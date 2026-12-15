package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.cutrates.CutRateController;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "CutRateOptionsSuccessEnvelope", description = "Fuentes del formulario de tarifas: tipos de papel activos y empaques de Precios papel")
public record CutRateOptionsSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-10T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = CutRateController.CutRateOptionsResponse.class)
        CutRateController.CutRateOptionsResponse data
) {
}
