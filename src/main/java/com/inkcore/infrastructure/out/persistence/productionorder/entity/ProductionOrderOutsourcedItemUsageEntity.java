package com.inkcore.infrastructure.out.persistence.productionorder.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "production_order_outsourced_item_usages", schema = "indicolors")
public class ProductionOrderOutsourcedItemUsageEntity implements Persistable<String> {

    @Id
    @Column(name = "production_order_outsourced_item_usage_id", length = 64)
    private String productionOrderOutsourcedItemUsageId;

    @Transient
    private boolean isNew = true;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(name = "production_order_id", nullable = false, length = 64)
    private String productionOrderId;

    @Column(nullable = false, length = 20)
    private String phase;

    @Column(name = "plate_id", nullable = false, length = 64)
    private String plateId;

    @Column(name = "catalog_item_id", nullable = false, length = 64)
    private String catalogItemId;

    @Column(name = "catalog_item_name_snapshot", length = 150)
    private String catalogItemNameSnapshot;

    @Column(name = "supplier_id", nullable = false, length = 64)
    private String supplierId;

    @Column(name = "supplier_name", length = 200)
    private String supplierName;

    @Column(name = "vendor_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal vendorCost;

    @Column(name = "markup_percent", nullable = false, precision = 8, scale = 2)
    private BigDecimal markupPercent;

    @Column(name = "sell_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal sellPrice;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProductionOrderOutsourcedItemUsageEntity() {
    }

    @Override
    public String getId() {
        return productionOrderOutsourcedItemUsageId;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    public String getProductionOrderOutsourcedItemUsageId() {
        return productionOrderOutsourcedItemUsageId;
    }

    public void setProductionOrderOutsourcedItemUsageId(String productionOrderOutsourcedItemUsageId) {
        this.productionOrderOutsourcedItemUsageId = productionOrderOutsourcedItemUsageId;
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
        this.catalogItemNameSnapshot = catalogItemNameSnapshot;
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

    public BigDecimal getVendorCost() {
        return vendorCost;
    }

    public void setVendorCost(BigDecimal vendorCost) {
        this.vendorCost = vendorCost;
    }

    public BigDecimal getMarkupPercent() {
        return markupPercent;
    }

    public void setMarkupPercent(BigDecimal markupPercent) {
        this.markupPercent = markupPercent;
    }

    public BigDecimal getSellPrice() {
        return sellPrice;
    }

    public void setSellPrice(BigDecimal sellPrice) {
        this.sellPrice = sellPrice;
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
