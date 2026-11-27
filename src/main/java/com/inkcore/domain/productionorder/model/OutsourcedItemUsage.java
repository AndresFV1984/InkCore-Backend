package com.inkcore.domain.productionorder.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Tercerización cotizada por plancha × terminado/acabado
 * ({@code indicolors.production_order_outsourced_item_usages}).
 */
public final class OutsourcedItemUsage {

    private static final int MONEY_SCALE = 2;

    private String outsourcedItemUsageId;
    private String companyId;
    private String productionOrderId;
    /** preprensa | corte-papel | impresion | terminados | acabados */
    private String phase;
    private String plateId;
    private String catalogItemId;
    private String catalogItemNameSnapshot;
    private String supplierId;
    private String supplierName;
    private BigDecimal vendorCost;
    private BigDecimal markupPercent;
    private BigDecimal sellPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public OutsourcedItemUsage() {
        this.outsourcedItemUsageId = UUID.randomUUID().toString();
        this.vendorCost = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        this.markupPercent = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        this.sellPrice = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static OutsourcedItemUsage of(
            String companyId,
            String productionOrderId,
            String phase,
            String plateId,
            String catalogItemId,
            String catalogItemNameSnapshot,
            String supplierId,
            String supplierName,
            BigDecimal vendorCost,
            BigDecimal markupPercent,
            BigDecimal sellPrice
    ) {
        OutsourcedItemUsage row = new OutsourcedItemUsage();
        row.companyId = companyId;
        row.productionOrderId = productionOrderId;
        row.phase = phase;
        row.plateId = requireTrimmed(plateId, "plateId");
        row.catalogItemId = requireTrimmed(catalogItemId, "catalogItemId");
        row.catalogItemNameSnapshot = blankToNull(catalogItemNameSnapshot);
        row.supplierId = requireTrimmed(supplierId, "supplierId");
        row.supplierName = blankToNull(supplierName);
        row.vendorCost = money(vendorCost);
        row.markupPercent = percent(markupPercent);
        row.sellPrice = sellPrice != null ? money(sellPrice) : row.computeSellPrice();
        return row;
    }

    public BigDecimal computeSellPrice() {
        BigDecimal cost = money(vendorCost);
        if (cost.signum() <= 0) {
            return money(BigDecimal.ZERO);
        }
        BigDecimal markup = percent(markupPercent);
        BigDecimal factor = BigDecimal.ONE.add(
                markup.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
        );
        return money(cost.multiply(factor));
    }

    private static BigDecimal money(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
                : value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal percent(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String requireTrimmed(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " es obligatorio");
        }
        return value.trim();
    }

    public String getOutsourcedItemUsageId() {
        return outsourcedItemUsageId;
    }

    public void setOutsourcedItemUsageId(String outsourcedItemUsageId) {
        this.outsourcedItemUsageId = outsourcedItemUsageId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public String getProductionOrderId() {
        return productionOrderId;
    }

    public void setProductionOrderId(String productionOrderId) {
        this.productionOrderId = productionOrderId;
    }

    public String getPhase() {
        return phase;
    }

    public void setPhase(String phase) {
        this.phase = phase;
    }

    public String getPlateId() {
        return plateId;
    }

    public void setPlateId(String plateId) {
        this.plateId = plateId;
    }

    public String getCatalogItemId() {
        return catalogItemId;
    }

    public void setCatalogItemId(String catalogItemId) {
        this.catalogItemId = catalogItemId;
    }

    public String getCatalogItemNameSnapshot() {
        return catalogItemNameSnapshot;
    }

    public void setCatalogItemNameSnapshot(String catalogItemNameSnapshot) {
        this.catalogItemNameSnapshot = blankToNull(catalogItemNameSnapshot);
    }

    public String getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(String supplierId) {
        this.supplierId = supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = blankToNull(supplierName);
    }

    public BigDecimal getVendorCost() {
        return vendorCost;
    }

    public void setVendorCost(BigDecimal vendorCost) {
        this.vendorCost = money(vendorCost);
    }

    public BigDecimal getMarkupPercent() {
        return markupPercent;
    }

    public void setMarkupPercent(BigDecimal markupPercent) {
        this.markupPercent = percent(markupPercent);
    }

    public BigDecimal getSellPrice() {
        return sellPrice;
    }

    public void setSellPrice(BigDecimal sellPrice) {
        this.sellPrice = money(sellPrice);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
