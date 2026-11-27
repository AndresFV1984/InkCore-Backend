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

@Entity
@Table(name = "ink_press_profiles", schema = "indicolors")
public class InkPressProfileEntity {

    @Id
    @Column(name = "ink_press_profile_id", length = 64)
    private String id;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(name = "machine_id", length = 64)
    private String machineId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "zones", nullable = false)
    private int zones = 16;

    @Column(name = "usable_width_mm", nullable = false, precision = 10, scale = 3)
    private BigDecimal usableWidthMm = BigDecimal.valueOf(520);

    @Column(name = "gripper_margin_mm", nullable = false, precision = 10, scale = 3)
    private BigDecimal gripperMarginMm = BigDecimal.ZERO;

    @Column(name = "side_margin_mm", nullable = false, precision = 10, scale = 3)
    private BigDecimal sideMarginMm = BigDecimal.ZERO;

    @Column(name = "rotation_degrees", nullable = false)
    private int rotationDegrees;

    @Column(name = "reverse_zone_order", nullable = false)
    private boolean reverseZoneOrder;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "unit_color_order", nullable = false)
    private List<String> unitColorOrder = List.of("C", "M", "Y", "K");

    @Column(name = "panel_scale_min", nullable = false, precision = 8, scale = 2)
    private BigDecimal panelScaleMin = BigDecimal.valueOf(2);

    @Column(name = "panel_scale_max", nullable = false, precision = 8, scale = 2)
    private BigDecimal panelScaleMax = BigDecimal.valueOf(16);

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getMachineId() { return machineId; }
    public void setMachineId(String machineId) { this.machineId = machineId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getZones() { return zones; }
    public void setZones(int zones) { this.zones = zones; }
    public BigDecimal getUsableWidthMm() { return usableWidthMm; }
    public void setUsableWidthMm(BigDecimal usableWidthMm) { this.usableWidthMm = usableWidthMm; }
    public BigDecimal getGripperMarginMm() { return gripperMarginMm; }
    public void setGripperMarginMm(BigDecimal gripperMarginMm) { this.gripperMarginMm = gripperMarginMm; }
    public BigDecimal getSideMarginMm() { return sideMarginMm; }
    public void setSideMarginMm(BigDecimal sideMarginMm) { this.sideMarginMm = sideMarginMm; }
    public int getRotationDegrees() { return rotationDegrees; }
    public void setRotationDegrees(int rotationDegrees) { this.rotationDegrees = rotationDegrees; }
    public boolean isReverseZoneOrder() { return reverseZoneOrder; }
    public void setReverseZoneOrder(boolean reverseZoneOrder) { this.reverseZoneOrder = reverseZoneOrder; }
    public List<String> getUnitColorOrder() { return unitColorOrder; }
    public void setUnitColorOrder(List<String> unitColorOrder) { this.unitColorOrder = unitColorOrder; }
    public BigDecimal getPanelScaleMin() { return panelScaleMin; }
    public void setPanelScaleMin(BigDecimal panelScaleMin) { this.panelScaleMin = panelScaleMin; }
    public BigDecimal getPanelScaleMax() { return panelScaleMax; }
    public void setPanelScaleMax(BigDecimal panelScaleMax) { this.panelScaleMax = panelScaleMax; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
