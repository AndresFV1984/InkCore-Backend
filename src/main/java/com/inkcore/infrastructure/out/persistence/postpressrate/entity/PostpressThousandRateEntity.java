package com.inkcore.infrastructure.out.persistence.postpressrate.entity;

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
@Table(name = "postpress_thousand_rates", schema = "indicolors")
public class PostpressThousandRateEntity implements Persistable<String> {

    @Id
    @Column(name = "postpress_thousand_rate_id", length = 64)
    private String postpressThousandRateId;

    @Transient
    private boolean isNew = true;

    @Column(name = "rate_group_id", nullable = false, length = 64)
    private String rateGroupId;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(name = "postpress_type", nullable = false, length = 20)
    private String postpressType;

    @Column(name = "catalog_item_id", length = 64)
    private String catalogItemId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "units_from", nullable = false)
    private int unitsFrom;

    @Column(name = "units_to")
    private Integer unitsTo;

    @Column(name = "value_per_thousand", nullable = false, precision = 12, scale = 2)
    private BigDecimal valuePerThousand;

    @Column(nullable = false)
    private boolean state;

    @Column(nullable = false)
    private boolean preferred;

    @Column(name = "creation_date", nullable = false)
    private LocalDate creationDate;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Override
    public String getId() {
        return postpressThousandRateId;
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

    public String getPostpressThousandRateId() { return postpressThousandRateId; }
    public void setPostpressThousandRateId(String value) { this.postpressThousandRateId = value; }
    public String getRateGroupId() { return rateGroupId; }
    public void setRateGroupId(String value) { this.rateGroupId = value; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String value) { this.companyId = value; }
    public String getPostpressType() { return postpressType; }
    public void setPostpressType(String value) { this.postpressType = value; }
    public String getCatalogItemId() { return catalogItemId; }
    public void setCatalogItemId(String value) { this.catalogItemId = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public int getUnitsFrom() { return unitsFrom; }
    public void setUnitsFrom(int value) { this.unitsFrom = value; }
    public Integer getUnitsTo() { return unitsTo; }
    public void setUnitsTo(Integer value) { this.unitsTo = value; }
    public BigDecimal getValuePerThousand() { return valuePerThousand; }
    public void setValuePerThousand(BigDecimal value) { this.valuePerThousand = value; }
    public boolean isState() { return state; }
    public void setState(boolean value) { this.state = value; }
    public boolean isPreferred() { return preferred; }
    public void setPreferred(boolean value) { this.preferred = value; }
    public LocalDate getCreationDate() { return creationDate; }
    public void setCreationDate(LocalDate value) { this.creationDate = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
