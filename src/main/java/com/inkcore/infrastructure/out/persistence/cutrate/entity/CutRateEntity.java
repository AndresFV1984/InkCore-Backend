package com.inkcore.infrastructure.out.persistence.cutrate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cut_rates", schema = "indicolors")
public class CutRateEntity implements Persistable<String> {

    @Id
    @Column(name = "cut_rate_id", length = 64)
    private String cutRateId;

    @Transient
    private boolean isNew = true;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "min_sizes_per_sheet", nullable = false)
    private int minSizesPerSheet;

    @Column(name = "max_sizes_per_sheet", nullable = false)
    private int maxSizesPerSheet;

    @Column(name = "cut_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal cutValue;

    @Column(nullable = false)
    private boolean state;

    @Column(name = "paper_type_id", length = 64)
    private String paperTypeId;

    @Column(name = "package_unit")
    private Integer packageUnit;

    @Column(name = "sheets_from")
    private Integer sheetsFrom;

    @Column(name = "sheets_to")
    private Integer sheetsTo;

    @Column(name = "creation_date", nullable = false)
    private LocalDate creationDate;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public CutRateEntity() {
    }

    @Override
    public String getId() {
        return cutRateId;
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

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public String getCutRateId() {
        return cutRateId;
    }

    public void setCutRateId(String cutRateId) {
        this.cutRateId = cutRateId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getMinSizesPerSheet() {
        return minSizesPerSheet;
    }

    public void setMinSizesPerSheet(int minSizesPerSheet) {
        this.minSizesPerSheet = minSizesPerSheet;
    }

    public int getMaxSizesPerSheet() {
        return maxSizesPerSheet;
    }

    public void setMaxSizesPerSheet(int maxSizesPerSheet) {
        this.maxSizesPerSheet = maxSizesPerSheet;
    }

    public BigDecimal getCutValue() {
        return cutValue;
    }

    public void setCutValue(BigDecimal cutValue) {
        this.cutValue = cutValue;
    }

    public boolean isState() {
        return state;
    }

    public void setState(boolean state) {
        this.state = state;
    }

    public LocalDate getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDate creationDate) {
        this.creationDate = creationDate;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getPaperTypeId() {
        return paperTypeId;
    }

    public void setPaperTypeId(String paperTypeId) {
        this.paperTypeId = paperTypeId;
    }

    public Integer getPackageUnit() {
        return packageUnit;
    }

    public void setPackageUnit(Integer packageUnit) {
        this.packageUnit = packageUnit;
    }

    public Integer getSheetsFrom() {
        return sheetsFrom;
    }

    public void setSheetsFrom(Integer sheetsFrom) {
        this.sheetsFrom = sheetsFrom;
    }

    public Integer getSheetsTo() {
        return sheetsTo;
    }

    public void setSheetsTo(Integer sheetsTo) {
        this.sheetsTo = sheetsTo;
    }
}
