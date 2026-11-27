package com.inkcore.domain.accessdevice.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class DeviceUserMap {

    private static final Set<String> SYNC_STATUSES = Set.of("pending", "synced", "error");

    private final String mapId;
    private final String deviceId;
    private final String companyId;
    private final String userId;
    private final String employeeNo;
    private final String syncStatus;
    private final String lastError;
    private final Instant syncedAt;
    private final Instant consentAt;
    private final String consentNote;
    private final Instant createdAt;
    private final Instant updatedAt;

    private DeviceUserMap(
            String mapId,
            String deviceId,
            String companyId,
            String userId,
            String employeeNo,
            String syncStatus,
            String lastError,
            Instant syncedAt,
            Instant consentAt,
            String consentNote,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.mapId = mapId;
        this.deviceId = deviceId;
        this.companyId = companyId;
        this.userId = userId;
        this.employeeNo = employeeNo;
        this.syncStatus = syncStatus;
        this.lastError = lastError;
        this.syncedAt = syncedAt;
        this.consentAt = consentAt;
        this.consentNote = consentNote;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static DeviceUserMap createNew(
            String deviceId,
            String companyId,
            String userId,
            String employeeNo,
            Instant consentAt,
            String consentNote,
            Instant now
    ) {
        requireNotBlank(deviceId, "deviceId");
        requireNotBlank(companyId, "companyId");
        requireNotBlank(userId, "userId");
        requireNotBlank(employeeNo, "employeeNo");
        return new DeviceUserMap(
                UUID.randomUUID().toString(),
                deviceId.trim(),
                companyId.trim(),
                userId.trim(),
                employeeNo.trim(),
                "pending",
                null,
                null,
                consentAt,
                trimToNull(consentNote),
                now,
                now
        );
    }

    public DeviceUserMap withSyncResult(String syncStatus, String lastError, Instant syncedAt, Instant now) {
        String normalized = normalizeSync(syncStatus);
        return new DeviceUserMap(
                mapId, deviceId, companyId, userId, employeeNo, normalized, trimToNull(lastError),
                syncedAt, consentAt, consentNote, createdAt, now
        );
    }

    public DeviceUserMap updateEmployeeNo(String employeeNo, Instant now) {
        requireNotBlank(employeeNo, "employeeNo");
        return new DeviceUserMap(
                mapId, deviceId, companyId, userId, employeeNo.trim(), "pending", lastError,
                syncedAt, consentAt, consentNote, createdAt, now
        );
    }

    public static DeviceUserMap reconstitute(
            String mapId,
            String deviceId,
            String companyId,
            String userId,
            String employeeNo,
            String syncStatus,
            String lastError,
            Instant syncedAt,
            Instant consentAt,
            String consentNote,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new DeviceUserMap(
                mapId, deviceId, companyId, userId, employeeNo, syncStatus, lastError,
                syncedAt, consentAt, consentNote, createdAt, updatedAt
        );
    }

    private static String normalizeSync(String value) {
        if (value == null) {
            return "pending";
        }
        for (String s : SYNC_STATUSES) {
            if (s.equalsIgnoreCase(value.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("syncStatus inválido");
    }

    private static void requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " es obligatorio");
        }
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public String getMapId() {
        return mapId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getUserId() {
        return userId;
    }

    public String getEmployeeNo() {
        return employeeNo;
    }

    public String getSyncStatus() {
        return syncStatus;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getSyncedAt() {
        return syncedAt;
    }

    public Instant getConsentAt() {
        return consentAt;
    }

    public String getConsentNote() {
        return consentNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DeviceUserMap that)) {
            return false;
        }
        return Objects.equals(mapId, that.mapId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mapId);
    }
}