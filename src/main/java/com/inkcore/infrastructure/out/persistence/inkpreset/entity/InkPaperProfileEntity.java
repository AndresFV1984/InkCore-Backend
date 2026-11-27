package com.inkcore.infrastructure.out.persistence.inkpreset.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "ink_paper_profiles", schema = "indicolors")
public class InkPaperProfileEntity {

    @Id
    @Column(name = "ink_paper_profile_id", length = 64)
    private String id;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(name = "ink_press_profile_id", nullable = false, length = 64)
    private String inkPressProfileId;

    @Column(name = "paper", nullable = false, length = 120)
    private String paper;

    @Column(name = "ink", nullable = false, length = 120)
    private String ink;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getInkPressProfileId() { return inkPressProfileId; }
    public void setInkPressProfileId(String inkPressProfileId) { this.inkPressProfileId = inkPressProfileId; }
    public String getPaper() { return paper; }
    public void setPaper(String paper) { this.paper = paper; }
    public String getInk() { return ink; }
    public void setInk(String ink) { this.ink = ink; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
