package com.inkcore.application.productionorder.usecase;

import java.math.BigDecimal;

/**
 * Slot de tercerización por plancha × terminado/acabado.
 * Varios ítems pueden compartir el mismo {@code supplierId}.
 */
public record OutsourcedItemUsageInput(
        String plateId,
        String catalogItemId,
        String catalogItemNameSnapshot,
        String supplierId,
        String supplierName,
        BigDecimal vendorCost,
        BigDecimal markupPercent,
        BigDecimal sellPrice
) {
}
