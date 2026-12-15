package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.orders.OrderResponses;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "ClientPaymentReceiptReversalSuccessEnvelope", description = "Recibo de caja anulado: una reversión LIQ por cada abono vigente del recibo")
public record ClientPaymentReceiptReversalSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-10T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = OrderResponses.ClientPaymentReceiptReversalResponse.class)
        OrderResponses.ClientPaymentReceiptReversalResponse data
) {
}
