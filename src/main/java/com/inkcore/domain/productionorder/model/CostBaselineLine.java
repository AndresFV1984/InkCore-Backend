package com.inkcore.domain.productionorder.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

/** Snapshot de una línea de costo estimado al aprobar la cotización. */
public final class CostBaselineLine {

    private String productionOrderCostBaselineLineId;
    private String companyId;
    private String productionOrderId;
    private String phase;
    private String lineKind;
    private String sourceRefId;
    private String supplyName;
    private BigDecimal quantity;
    private BigDecimal unitCost;
    private BigDecimal totalCost;
    private LocalDateTime frozenAt;

    public CostBaselineLine() {
        this.productionOrderCostBaselineLineId = UUID.randomUUID().toString();
        this.quantity = BigDecimal.ZERO;
        this.unitCost = BigDecimal.ZERO;
        this.totalCost = BigDecimal.ZERO;
    }

    public static CostBaselineLine of(
            String companyId,
            String productionOrderId,
            String phase,
            String lineKind,
            String sourceRefId,
            String supplyName,
            BigDecimal quantity,
            BigDecimal unitCost,
            LocalDateTime frozenAt
    ) {
        CostBaselineLine line = new CostBaselineLine();
        line.companyId = companyId;
        line.productionOrderId = productionOrderId;
        line.phase = phase;
        line.lineKind = lineKind;
        line.sourceRefId = sourceRefId;
        line.supplyName = supplyName == null || supplyName.isBlank() ? lineKind : supplyName.trim();
        BigDecimal qty = money4(quantity);
        BigDecimal unit = money4(unitCost);
        line.quantity = qty;
        line.unitCost = unit;
        line.totalCost = qty.multiply(unit).setScale(2, RoundingMode.HALF_UP);
        line.frozenAt = frozenAt;
        return line;
    }

    private static BigDecimal money4(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    public String getProductionOrderCostBaselineLineId() {
        return productionOrderCostBaselineLineId;
    }

    public void setProductionOrderCostBaselineLineId(String productionOrderCostBaselineLineId) {
        this.productionOrderCostBaselineLineId = productionOrderCostBaselineLineId;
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

    public String getLineKind() {
        return lineKind;
    }

    public void setLineKind(String lineKind) {
        this.lineKind = lineKind;
    }

    public String getSourceRefId() {
        return sourceRefId;
    }

    public void setSourceRefId(String sourceRefId) {
        this.sourceRefId = sourceRefId;
    }

    public String getSupplyName() {
        return supplyName;
    }

    public void setSupplyName(String supplyName) {
        this.supplyName = supplyName;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(BigDecimal totalCost) {
        this.totalCost = totalCost;
    }

    public LocalDateTime getFrozenAt() {
        return frozenAt;
    }

    public void setFrozenAt(LocalDateTime frozenAt) {
        this.frozenAt = frozenAt;
    }
}
