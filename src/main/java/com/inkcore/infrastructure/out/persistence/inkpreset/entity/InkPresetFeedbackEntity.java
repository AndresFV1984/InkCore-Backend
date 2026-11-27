package com.inkcore.infrastructure.out.persistence.inkpreset.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "ink_preset_feedback", schema = "indicolors")
public class InkPresetFeedbackEntity {

    @Id
    @Column(name = "ink_preset_feedback_id", length = 64)
    private String id;

    @Column(name = "ink_preset_job_id", nullable = false, length = 64)
    private String inkPresetJobId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "final_values_json", nullable = false)
    private Map<String, Object> finalValuesJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "measured_densities_json")
    private Map<String, Object> measuredDensitiesJson;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getInkPresetJobId() { return inkPresetJobId; }
    public void setInkPresetJobId(String inkPresetJobId) { this.inkPresetJobId = inkPresetJobId; }
    public Map<String, Object> getFinalValuesJson() { return finalValuesJson; }
    public void setFinalValuesJson(Map<String, Object> finalValuesJson) { this.finalValuesJson = finalValuesJson; }
    public Map<String, Object> getMeasuredDensitiesJson() { return measuredDensitiesJson; }
    public void setMeasuredDensitiesJson(Map<String, Object> measuredDensitiesJson) {
        this.measuredDensitiesJson = measuredDensitiesJson;
    }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
