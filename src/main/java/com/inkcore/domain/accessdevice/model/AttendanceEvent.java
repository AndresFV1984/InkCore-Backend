package com.inkcore.domain.accessdevice.model;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class AttendanceEvent {

    private final String eventId;
    private final String deviceId;
    private final String companyId;
    private final String employeeNo;
    private final String userId;
    private final String employeeName;
    private final Instant eventTime;
    private final String attendanceStatus;
    private final String verifyMode;
    private final Integer majorEventType;
    private final Integer minorEventType;
    private final Long deviceSerialNo;
    private final String photoObjectKey;
    private final Map<String, Object> rawPayload;
    private final String receivedVia;
    private final Instant createdAt;

    private AttendanceEvent(
            String eventId,
            String deviceId,
            String companyId,
            String employeeNo,
            String userId,
            String employeeName,
            Instant eventTime,
            String attendanceStatus,
            String verifyMode,
            Integer majorEventType,
            Integer minorEventType,
            Long deviceSerialNo,
            String photoObjectKey,
            Map<String, Object> rawPayload,
            String receivedVia,
            Instant createdAt
    ) {
        this.eventId = eventId;
        this.deviceId = deviceId;
        this.companyId = companyId;
        this.employeeNo = employeeNo;
        this.userId = userId;
        this.employeeName = employeeName;
        this.eventTime = eventTime;
        this.attendanceStatus = attendanceStatus;
        this.verifyMode = verifyMode;
        this.majorEventType = majorEventType;
        this.minorEventType = minorEventType;
        this.deviceSerialNo = deviceSerialNo;
        this.photoObjectKey = photoObjectKey;
        this.rawPayload = rawPayload;
        this.receivedVia = receivedVia;
        this.createdAt = createdAt;
    }

    public static AttendanceEvent createNew(
            String deviceId,
            String companyId,
            String employeeNo,
            String userId,
            String employeeName,
            Instant eventTime,
            String attendanceStatus,
            String verifyMode,
            Integer majorEventType,
            Integer minorEventType,
            Long deviceSerialNo,
            String photoObjectKey,
            Map<String, Object> rawPayload,
            String receivedVia,
            Instant now
    ) {
        return new AttendanceEvent(
                UUID.randomUUID().toString(),
                deviceId,
                companyId,
                employeeNo,
                userId,
                employeeName,
                eventTime,
                attendanceStatus == null ? "unknown" : attendanceStatus,
                verifyMode,
                majorEventType,
                minorEventType,
                deviceSerialNo,
                photoObjectKey,
                rawPayload,
                receivedVia,
                now
        );
    }

    public static AttendanceEvent reconstitute(
            String eventId,
            String deviceId,
            String companyId,
            String employeeNo,
            String userId,
            String employeeName,
            Instant eventTime,
            String attendanceStatus,
            String verifyMode,
            Integer majorEventType,
            Integer minorEventType,
            Long deviceSerialNo,
            String photoObjectKey,
            Map<String, Object> rawPayload,
            String receivedVia,
            Instant createdAt
    ) {
        return new AttendanceEvent(
                eventId, deviceId, companyId, employeeNo, userId, employeeName, eventTime,
                attendanceStatus, verifyMode, majorEventType, minorEventType, deviceSerialNo,
                photoObjectKey, rawPayload, receivedVia, createdAt
        );
    }

    public String getEventId() {
        return eventId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getEmployeeNo() {
        return employeeNo;
    }

    public String getUserId() {
        return userId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public Instant getEventTime() {
        return eventTime;
    }

    public String getAttendanceStatus() {
        return attendanceStatus;
    }

    public String getVerifyMode() {
        return verifyMode;
    }

    public Integer getMajorEventType() {
        return majorEventType;
    }

    public Integer getMinorEventType() {
        return minorEventType;
    }

    public Long getDeviceSerialNo() {
        return deviceSerialNo;
    }

    public String getPhotoObjectKey() {
        return photoObjectKey;
    }

    public Map<String, Object> getRawPayload() {
        return rawPayload;
    }

    public String getReceivedVia() {
        return receivedVia;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AttendanceEvent that)) {
            return false;
        }
        return Objects.equals(eventId, that.eventId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId);
    }
}