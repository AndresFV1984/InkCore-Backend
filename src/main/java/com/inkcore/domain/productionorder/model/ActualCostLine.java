package com.inkcore.domain.productionorder.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Costo real de insumo/material registrado tras la aprobación. */
public final class ActualCostLine {

    private String productionOrderActualCostLineId;
    private String companyId;
    private String productionOrderId;
    private String phase;
    private String baselineLineId;
    private String supplyName;
    private BigDecimal quantity;
    private BigDecimal unitCost;
    private BigDecimal totalCost;
    private String supplierId;
    private String supplierName;
    private LocalDate costDate;
    private String notes;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ActualCostLine() {
        this.productionOrderActualCostLineId = UUID.randomUUID().toString();
        this.quantity = BigDecimal.ZERO;
        this.unitCost = BigDecimal.ZERO;
        this.totalCost = BigDecimal.ZERO;
    }

    public void recalculateTotal() {
        BigDecimal qty = quantity == null ? BigDecimal.ZERO : quantity;
        BigDecimal unit = unitCost == null ? BigDecimal.ZERO : unitCost;
        this.totalCost = qty.multiply(unit).setScale(2, RoundingMode.HALF_UP);
    }

    public String getProductionOrderActualCostLineId() {
        return productionOrderActualCostLineId;
    }

    public void setProductionOrderActualCostLineId(String productionOrderActualCostLineId) {
        this.productionOrderActualCostLineId = productionOrderActualCostLineId;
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

    public String getBaselineLineId() {
        return baselineLineId;
    }

    public void setBaselineLineId(String baselineLineId) {
        this.baselineLineId = baselineLineId;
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
        this.supplierName = supplierName;
    }

    public LocalDate getCostDate() {
        return costDate;
    }

    public void setCostDate(LocalDate costDate) {
        this.costDate = costDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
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
