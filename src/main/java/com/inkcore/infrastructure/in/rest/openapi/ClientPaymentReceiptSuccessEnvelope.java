package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.orders.OrderResponses;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "ClientPaymentReceiptSuccessEnvelope", description = "Recibo de caja RC-{n} creado: una LIQ abono por CxC con su saldo y estado")
public record ClientPaymentReceiptSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-10T12:00:00Z")
        Instant timestamp,
        @Schema(implementation = OrderResponses.ClientPaymentReceiptResponse.class)
        OrderResponses.ClientPaymentReceiptResponse data
) {
}
