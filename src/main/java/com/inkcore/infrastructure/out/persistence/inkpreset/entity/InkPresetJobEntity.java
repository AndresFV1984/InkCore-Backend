package com.inkcore.infrastructure.out.persistence.inkpreset.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "ink_preset_jobs", schema = "indicolors")
public class InkPresetJobEntity {

    @Id
    @Column(name = "ink_preset_job_id", length = 64)
    private String id;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(name = "production_order_id", length = 64)
    private String productionOrderId;

    @Column(name = "color_plancha_id", length = 64)
    private String colorPlanchaId;

    @Column(name = "job_name", nullable = false, length = 200)
    private String jobName;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "source_kind", nullable = false, length = 32)
    private String sourceKind;

    @Column(name = "page", nullable = false)
    private int page = 1;

    @Column(name = "ink_press_profile_id", nullable = false, length = 64)
    private String inkPressProfileId;

    @Column(name = "ink_paper_profile_id", nullable = false, length = 64)
    private String inkPaperProfileId;

    @Column(name = "calibrated", nullable = false)
    private boolean calibrated;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "coverage_json", nullable = false)
    private Map<String, Object> coverageJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "key_values_json", nullable = false)
    private Map<String, Object> keyValuesJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "warnings_json", nullable = false)
    private List<String> warningsJson;

    @Column(name = "preview_object_key", length = 512)
    private String previewObjectKey;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    /** Último operador/admin que ajustó aperturas % en esta OP. */
    @Column(name = "adjusted_by", length = 64)
    private String adjustedBy;

    @Column(name = "adjusted_at")
    private Instant adjustedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getProductionOrderId() { return productionOrderId; }
    public void setProductionOrderId(String productionOrderId) { this.productionOrderId = productionOrderId; }
    public String getColorPlanchaId() { return colorPlanchaId; }
    public void setColorPlanchaId(String colorPlanchaId) { this.colorPlanchaId = colorPlanchaId; }
    public String getJobName() { return jobName; }
    public void setJobName(String jobName) { this.jobName = jobName; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getSourceKind() { return sourceKind; }
    public void setSourceKind(String sourceKind) { this.sourceKind = sourceKind; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public String getInkPressProfileId() { return inkPressProfileId; }
    public void setInkPressProfileId(String inkPressProfileId) { this.inkPressProfileId = inkPressProfileId; }
    public String getInkPaperProfileId() { return inkPaperProfileId; }
    public void setInkPaperProfileId(String inkPaperProfileId) { this.inkPaperProfileId = inkPaperProfileId; }
    public boolean isCalibrated() { return calibrated; }
    public void setCalibrated(boolean calibrated) { this.calibrated = calibrated; }
    public Map<String, Object> getCoverageJson() { return coverageJson; }
    public void setCoverageJson(Map<String, Object> coverageJson) { this.coverageJson = coverageJson; }
    public Map<String, Object> getKeyValuesJson() { return keyValuesJson; }
    public void setKeyValuesJson(Map<String, Object> keyValuesJson) { this.keyValuesJson = keyValuesJson; }
    public List<String> getWarningsJson() { return warningsJson; }
    public void setWarningsJson(List<String> warningsJson) { this.warningsJson = warningsJson; }
    public String getPreviewObjectKey() { return previewObjectKey; }
    public void setPreviewObjectKey(String previewObjectKey) { this.previewObjectKey = previewObjectKey; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getAdjustedBy() { return adjustedBy; }
    public void setAdjustedBy(String adjustedBy) { this.adjustedBy = adjustedBy; }
    public Instant getAdjustedAt() { return adjustedAt; }
    public void setAdjustedAt(Instant adjustedAt) { this.adjustedAt = adjustedAt; }
}
