package com.inkcore.application.productionorder.usecase;

import java.time.LocalDate;

/**
 * Parche de ciclo operativo (menú Tercerización). No incluye cobro ni slots.
 */
public record OutsourcedFulfillmentCycleCommand(
        String stage,
        LocalDate sentAt,
        String sentDescription,
        LocalDate expectedReturnAt,
        LocalDate receivedAt,
        String receivedByUserId,
        String fulfillmentStatus
) {
}
