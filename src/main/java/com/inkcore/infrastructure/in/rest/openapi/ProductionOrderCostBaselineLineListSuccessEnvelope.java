package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.productionorders.CostSummaryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(
        name = "ProductionOrderCostBaselineLineListSuccessEnvelope",
        description = "Líneas de baseline congeladas (lineKind abierto: PAPER, ASSEMBLY, INK, …)"
)
public record ProductionOrderCostBaselineLineListSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-09-24T12:00:00Z")
        Instant timestamp,
        List<CostSummaryResponse.BaselineLineResponse> data
) {
}
