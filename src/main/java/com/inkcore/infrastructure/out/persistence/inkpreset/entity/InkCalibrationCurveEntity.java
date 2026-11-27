package com.inkcore.infrastructure.out.persistence.inkpreset.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "ink_calibration_curves", schema = "indicolors")
public class InkCalibrationCurveEntity {

    @Id
    @Column(name = "ink_calibration_curve_id", length = 64)
    private String id;

    @Column(name = "ink_paper_profile_id", nullable = false, length = 64)
    private String inkPaperProfileId;

    @Column(name = "channel", nullable = false, length = 64)
    private String channel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "points", nullable = false)
    private List<Map<String, Object>> points;

    @Column(name = "base_value", nullable = false, precision = 8, scale = 2)
    private BigDecimal baseValue = BigDecimal.ZERO;

    @Column(name = "version", nullable = false)
    private int version = 1;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getInkPaperProfileId() { return inkPaperProfileId; }
    public void setInkPaperProfileId(String inkPaperProfileId) { this.inkPaperProfileId = inkPaperProfileId; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public List<Map<String, Object>> getPoints() { return points; }
    public void setPoints(List<Map<String, Object>> points) { this.points = points; }
    public BigDecimal getBaseValue() { return baseValue; }
    public void setBaseValue(BigDecimal baseValue) { this.baseValue = baseValue; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
