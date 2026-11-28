package com.inkcore.infrastructure.out.persistence.companysettings.entity;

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
@Table(name = "company_settings", schema = "indicolors")
public class CompanySettingsEntity implements Persistable<String> {

    @Id
    @Column(name = "company_id", length = 64)
    private String companyId;

    @Transient
    private boolean isNew = true;

    @Column(name = "cut_trim_mm", nullable = false, precision = 6, scale = 2)
    private BigDecimal cutTrimMm;

    @Column(name = "prepress_bleed_mm", nullable = false, precision = 5, scale = 2)
    private BigDecimal prepressBleedMm;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public CompanySettingsEntity() {
    }

    @Override
    public String getId() {
        return companyId;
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

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public BigDecimal getCutTrimMm() {
        return cutTrimMm;
    }

    public void setCutTrimMm(BigDecimal cutTrimMm) {
        this.cutTrimMm = cutTrimMm;
    }

    public BigDecimal getPrepressBleedMm() {
        return prepressBleedMm;
    }

    public void setPrepressBleedMm(BigDecimal prepressBleedMm) {
        this.prepressBleedMm = prepressBleedMm;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
