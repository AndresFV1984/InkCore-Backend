package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.productionorders.CostSummaryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(
        name = "ProductionOrderActualCostLineSuccessEnvelope",
        description = "Una línea de costo real de material"
)
public record ProductionOrderActualCostLineSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-09-24T12:05:00Z")
        Instant timestamp,
        @Schema(implementation = CostSummaryResponse.ActualCostLineResponse.class)
        CostSummaryResponse.ActualCostLineResponse data
) {
}
