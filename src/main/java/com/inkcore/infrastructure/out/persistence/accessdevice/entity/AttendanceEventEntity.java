package com.inkcore.infrastructure.out.persistence.accessdevice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "attendance_events", schema = "indicolors")
public class AttendanceEventEntity implements org.springframework.data.domain.Persistable<String> {

    @Id
    @Column(name = "event_id", length = 64)
    private String eventId;

    @Transient
    private boolean isNew = true;

    @Column(name = "device_id", nullable = false, length = 64)
    private String deviceId;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(name = "employee_no", nullable = false, length = 32)
    private String employeeNo;

    @Column(name = "user_id", length = 64)
    private String userId;

    @Column(name = "employee_name", length = 200)
    private String employeeName;

    @Column(name = "event_time", nullable = false)
    private Instant eventTime;

    @Column(name = "attendance_status", nullable = false, length = 20)
    private String attendanceStatus;

    @Column(name = "verify_mode", length = 40)
    private String verifyMode;

    @Column(name = "major_event_type")
    private Integer majorEventType;

    @Column(name = "minor_event_type")
    private Integer minorEventType;

    @Column(name = "device_serial_no")
    private Long deviceSerialNo;

    @Column(name = "photo_object_key", length = 512)
    private String photoObjectKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload")
    private Map<String, Object> rawPayload;

    @Column(name = "received_via", nullable = false, length = 16)
    private String receivedVia;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public AttendanceEventEntity() {
    }

    @Override
    public String getId() {
        return eventId;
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

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public String getEmployeeNo() {
        return employeeNo;
    }

    public void setEmployeeNo(String employeeNo) {
        this.employeeNo = employeeNo;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public Instant getEventTime() {
        return eventTime;
    }

    public void setEventTime(Instant eventTime) {
        this.eventTime = eventTime;
    }

    public String getAttendanceStatus() {
        return attendanceStatus;
    }

    public void setAttendanceStatus(String attendanceStatus) {
        this.attendanceStatus = attendanceStatus;
    }

    public String getVerifyMode() {
        return verifyMode;
    }

    public void setVerifyMode(String verifyMode) {
        this.verifyMode = verifyMode;
    }

    public Integer getMajorEventType() {
        return majorEventType;
    }

    public void setMajorEventType(Integer majorEventType) {
        this.majorEventType = majorEventType;
    }

    public Integer getMinorEventType() {
        return minorEventType;
    }

    public void setMinorEventType(Integer minorEventType) {
        this.minorEventType = minorEventType;
    }

    public Long getDeviceSerialNo() {
        return deviceSerialNo;
    }

    public void setDeviceSerialNo(Long deviceSerialNo) {
        this.deviceSerialNo = deviceSerialNo;
    }

    public String getPhotoObjectKey() {
        return photoObjectKey;
    }

    public void setPhotoObjectKey(String photoObjectKey) {
        this.photoObjectKey = photoObjectKey;
    }

    public Map<String, Object> getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(Map<String, Object> rawPayload) {
        this.rawPayload = rawPayload;
    }

    public String getReceivedVia() {
        return receivedVia;
    }

    public void setReceivedVia(String receivedVia) {
        this.receivedVia = receivedVia;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}