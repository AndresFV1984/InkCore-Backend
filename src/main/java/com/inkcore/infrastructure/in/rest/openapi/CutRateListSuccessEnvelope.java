package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.cutrates.CutRateController;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.shared.PageResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "CutRateListSuccessEnvelope", description = "Respuesta exitosa del listado paginado de tarifas de corte")
public record CutRateListSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-10T12:00:00Z")
        Instant timestamp,
        @Schema(description = "Página de tarifas de corte")
        PageResponse<CutRateController.CutRateResponse> data
) {
}
