package com.inkcore.domain.accessdevice.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class AccessDevice {

    private static final Set<String> PROTOCOLS = Set.of("http", "https");
    private static final Set<String> ATTENDANCE_MODES = Set.of("manual", "auto", "manual_auto");
    private static final Set<String> DIRECTIONS = Set.of("check_in", "check_out");
    private static final Set<String> STATUSES = Set.of("online", "offline", "unknown");
    private static final int DEFAULT_SYNC_LOG_RETENTION_DAYS = 14;
    private static final int DEFAULT_SYNC_LOG_MAX_PER_DEVICE = 200;

    private final String deviceId;
    private final String companyId;
    private final String name;
    private final String description;
    private final String location;
    private final String model;
    private final String serialNumber;
    private final String firmwareVersion;
    private final String ipAddress;
    private final int port;
    private final String protocol;
    private final boolean verifyTls;
    private final String username;
    private final EncryptedDevicePassword encryptedPassword;
    private final String timezone;
    private final String attendanceMode;
    private final String defaultDirection;
    private final String webhookToken;
    private final boolean webhookEnabled;
    private final String webhookBaseUrl;
    private final String status;
    private final Instant lastSeenAt;
    private final Instant lastEventAt;
    private final Instant lastSyncAt;
    private final int syncLogRetentionDays;
    private final int syncLogMaxPerDevice;
    private final boolean active;
    private final String createdBy;
    private final Instant createdAt;
    private final Instant updatedAt;

    private AccessDevice(
            String deviceId,
            String companyId,
            String name,
            String description,
            String location,
            String model,
            String serialNumber,
            String firmwareVersion,
            String ipAddress,
            int port,
            String protocol,
            boolean verifyTls,
            String username,
            EncryptedDevicePassword encryptedPassword,
            String timezone,
            String attendanceMode,
            String defaultDirection,
            String webhookToken,
            boolean webhookEnabled,
            String webhookBaseUrl,
            String status,
            Instant lastSeenAt,
            Instant lastEventAt,
            Instant lastSyncAt,
            int syncLogRetentionDays,
            int syncLogMaxPerDevice,
            boolean active,
            String createdBy,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.deviceId = deviceId;
        this.companyId = companyId;
        this.name = name;
        this.description = description;
        this.location = location;
        this.model = model;
        this.serialNumber = serialNumber;
        this.firmwareVersion = firmwareVersion;
        this.ipAddress = ipAddress;
        this.port = port;
        this.protocol = protocol;
        this.verifyTls = verifyTls;
        this.username = username;
        this.encryptedPassword = encryptedPassword;
        this.timezone = timezone;
        this.attendanceMode = attendanceMode;
        this.defaultDirection = defaultDirection;
        this.webhookToken = webhookToken;
        this.webhookEnabled = webhookEnabled;
        this.webhookBaseUrl = webhookBaseUrl;
        this.status = status;
        this.lastSeenAt = lastSeenAt;
        this.lastEventAt = lastEventAt;
        this.lastSyncAt = lastSyncAt;
        this.syncLogRetentionDays = syncLogRetentionDays;
        this.syncLogMaxPerDevice = syncLogMaxPerDevice;
        this.active = active;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static AccessDevice createNew(
            String companyId,
            String name,
            String description,
            String location,
            String model,
            String serialNumber,
            String ipAddress,
            int port,
            String protocol,
            boolean verifyTls,
            String username,
            EncryptedDevicePassword encryptedPassword,
            String timezone,
            String attendanceMode,
            String defaultDirection,
            boolean webhookEnabled,
            String webhookBaseUrl,
            Integer syncLogRetentionDays,
            Integer syncLogMaxPerDevice,
            String createdBy,
            Instant now
    ) {
        requireNotBlank(companyId, "La empresa es obligatoria");
        requireNotBlank(name, "El nombre es obligatorio");
        requireNotBlank(ipAddress, "La dirección IP es obligatoria");
        requireNotBlank(username, "El usuario del dispositivo es obligatorio");
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Puerto inválido");
        }
        String normalizedProtocol = normalize(protocol, PROTOCOLS, "protocol");
        String normalizedMode = normalize(attendanceMode, ATTENDANCE_MODES, "attendanceMode");
        String normalizedDirection = normalize(defaultDirection, DIRECTIONS, "defaultDirection");
        String safeModel = model == null || model.isBlank() ? "DS-K1T320MFX" : model.trim();
        String safeTimezone = timezone == null || timezone.isBlank() ? "America/Bogota" : timezone.trim();
        int retentionDays = syncLogRetentionDays != null ? syncLogRetentionDays : DEFAULT_SYNC_LOG_RETENTION_DAYS;
        int maxPerDevice = syncLogMaxPerDevice != null ? syncLogMaxPerDevice : DEFAULT_SYNC_LOG_MAX_PER_DEVICE;
        validateSyncLogRetentionDays(retentionDays);
        validateSyncLogMaxPerDevice(maxPerDevice);

        return new AccessDevice(
                UUID.randomUUID().toString(),
                companyId.trim(),
                name.trim(),
                trimToNull(description),
                trimToNull(location),
                safeModel,
                trimToNull(serialNumber),
                null,
                ipAddress.trim(),
                port,
                normalizedProtocol,
                verifyTls,
                username.trim(),
                Objects.requireNonNull(encryptedPassword, "encryptedPassword"),
                safeTimezone,
                normalizedMode,
                normalizedDirection,
                UUID.randomUUID().toString().replace("-", ""),
                webhookEnabled,
                trimToNull(webhookBaseUrl),
                "unknown",
                null,
                null,
                null,
                retentionDays,
                maxPerDevice,
                true,
                createdBy,
                now,
                now
        );
    }

    public AccessDevice withConnectionUpdate(
            String name,
            String description,
            String location,
            String model,
            String serialNumber,
            String ipAddress,
            int port,
            String protocol,
            boolean verifyTls,
            String username,
            EncryptedDevicePassword encryptedPasswordOrNull,
            String timezone,
            String attendanceMode,
            String defaultDirection,
            boolean webhookEnabled,
            String webhookBaseUrl,
            int syncLogRetentionDays,
            int syncLogMaxPerDevice,
            Instant now
    ) {
        validateSyncLogRetentionDays(syncLogRetentionDays);
        validateSyncLogMaxPerDevice(syncLogMaxPerDevice);
        return new AccessDevice(
                deviceId,
                companyId,
                name.trim(),
                trimToNull(description),
                trimToNull(location),
                model == null || model.isBlank() ? this.model : model.trim(),
                trimToNull(serialNumber),
                firmwareVersion,
                ipAddress.trim(),
                port,
                normalize(protocol, PROTOCOLS, "protocol"),
                verifyTls,
                username.trim(),
                encryptedPasswordOrNull != null ? encryptedPasswordOrNull : encryptedPassword,
                timezone == null || timezone.isBlank() ? this.timezone : timezone.trim(),
                normalize(attendanceMode, ATTENDANCE_MODES, "attendanceMode"),
                normalize(defaultDirection, DIRECTIONS, "defaultDirection"),
                webhookToken,
                webhookEnabled,
                webhookBaseUrl == null ? this.webhookBaseUrl : trimToNull(webhookBaseUrl),
                status,
                lastSeenAt,
                lastEventAt,
                lastSyncAt,
                syncLogRetentionDays,
                syncLogMaxPerDevice,
                active,
                createdBy,
                createdAt,
                now
        );
    }

    public AccessDevice deactivate(Instant now) {
        return new AccessDevice(
                deviceId, companyId, name, description, location, model, serialNumber, firmwareVersion,
                ipAddress, port, protocol, verifyTls, username, encryptedPassword, timezone, attendanceMode,
                defaultDirection, webhookToken, webhookEnabled, webhookBaseUrl, status, lastSeenAt, lastEventAt, lastSyncAt,
                syncLogRetentionDays, syncLogMaxPerDevice,
                false, createdBy, createdAt, now
        );
    }

    public AccessDevice withStatus(String status, Instant lastSeenAt, Instant now) {
        String normalized = normalize(status, STATUSES, "status");
        return new AccessDevice(
                deviceId, companyId, name, description, location, model, serialNumber, firmwareVersion,
                ipAddress, port, protocol, verifyTls, username, encryptedPassword, timezone, attendanceMode,
                defaultDirection, webhookToken, webhookEnabled, webhookBaseUrl, normalized, lastSeenAt, lastEventAt, lastSyncAt,
                syncLogRetentionDays, syncLogMaxPerDevice,
                active, createdBy, createdAt, now
        );
    }

    public AccessDevice withDeviceInfo(String serialNumber, String firmwareVersion, Instant now) {
        return new AccessDevice(
                deviceId, companyId, name, description, location, model, trimToNull(serialNumber), trimToNull(firmwareVersion),
                ipAddress, port, protocol, verifyTls, username, encryptedPassword, timezone, attendanceMode,
                defaultDirection, webhookToken, webhookEnabled, webhookBaseUrl, status, lastSeenAt, lastEventAt, lastSyncAt,
                syncLogRetentionDays, syncLogMaxPerDevice,
                active, createdBy, createdAt, now
        );
    }

    public AccessDevice withLastEventAt(Instant lastEventAt, Instant now) {
        return new AccessDevice(
                deviceId, companyId, name, description, location, model, serialNumber, firmwareVersion,
                ipAddress, port, protocol, verifyTls, username, encryptedPassword, timezone, attendanceMode,
                defaultDirection, webhookToken, webhookEnabled, webhookBaseUrl, status, lastSeenAt, lastEventAt, lastSyncAt,
                syncLogRetentionDays, syncLogMaxPerDevice,
                active, createdBy, createdAt, now
        );
    }

    public AccessDevice withLastSyncAt(Instant lastSyncAt, Instant now) {
        return new AccessDevice(
                deviceId, companyId, name, description, location, model, serialNumber, firmwareVersion,
                ipAddress, port, protocol, verifyTls, username, encryptedPassword, timezone, attendanceMode,
                defaultDirection, webhookToken, webhookEnabled, webhookBaseUrl, status, lastSeenAt, lastEventAt, lastSyncAt,
                syncLogRetentionDays, syncLogMaxPerDevice,
                active, createdBy, createdAt, now
        );
    }

    public AccessDevice withRegeneratedWebhookToken(Instant now) {
        return new AccessDevice(
                deviceId, companyId, name, description, location, model, serialNumber, firmwareVersion,
                ipAddress, port, protocol, verifyTls, username, encryptedPassword, timezone, attendanceMode,
                defaultDirection, UUID.randomUUID().toString().replace("-", ""), webhookEnabled, webhookBaseUrl, status,
                lastSeenAt, lastEventAt, lastSyncAt, syncLogRetentionDays, syncLogMaxPerDevice,
                active, createdBy, createdAt, now
        );
    }

    public static AccessDevice reconstitute(
            String deviceId,
            String companyId,
            String name,
            String description,
            String location,
            String model,
            String serialNumber,
            String firmwareVersion,
            String ipAddress,
            int port,
            String protocol,
            boolean verifyTls,
            String username,
            EncryptedDevicePassword encryptedPassword,
            String timezone,
            String attendanceMode,
            String defaultDirection,
            String webhookToken,
            boolean webhookEnabled,
            String webhookBaseUrl,
            String status,
            Instant lastSeenAt,
            Instant lastEventAt,
            Instant lastSyncAt,
            int syncLogRetentionDays,
            int syncLogMaxPerDevice,
            boolean active,
            String createdBy,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new AccessDevice(
                deviceId, companyId, name, description, location, model, serialNumber, firmwareVersion,
                ipAddress, port, protocol, verifyTls, username, encryptedPassword, timezone, attendanceMode,
                defaultDirection, webhookToken, webhookEnabled, webhookBaseUrl, status, lastSeenAt, lastEventAt, lastSyncAt,
                syncLogRetentionDays, syncLogMaxPerDevice,
                active, createdBy, createdAt, updatedAt
        );
    }

    public DeviceConnectionParams toConnectionParams(String plaintextPassword) {
        return new DeviceConnectionParams(protocol, ipAddress, port, verifyTls, username, plaintextPassword);
    }

    private static String normalize(String value, Set<String> allowed, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " es obligatorio");
        }
        String trimmed = value.trim().toLowerCase();
        if ("attendanceMode".equals(field)) {
            trimmed = value.trim();
            for (String a : allowed) {
                if (a.equalsIgnoreCase(trimmed)) {
                    return a;
                }
            }
        } else {
            for (String a : allowed) {
                if (a.equalsIgnoreCase(trimmed)) {
                    return a;
                }
            }
        }
        throw new IllegalArgumentException(field + " inválido");
    }

    private static void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static void validateSyncLogRetentionDays(int days) {
        if (days < 1 || days > 3650) {
            throw new IllegalArgumentException("syncLogRetentionDays debe estar entre 1 y 3650");
        }
    }

    private static void validateSyncLogMaxPerDevice(int max) {
        if (max < 10 || max > 100_000) {
            throw new IllegalArgumentException("syncLogMaxPerDevice debe estar entre 10 y 100000");
        }
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getModel() {
        return model;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public String getFirmwareVersion() {
        return firmwareVersion;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public int getPort() {
        return port;
    }

    public String getProtocol() {
        return protocol;
    }

    public boolean isVerifyTls() {
        return verifyTls;
    }

    public String getUsername() {
        return username;
    }

    public EncryptedDevicePassword getEncryptedPassword() {
        return encryptedPassword;
    }

    public String getTimezone() {
        return timezone;
    }

    public String getAttendanceMode() {
        return attendanceMode;
    }

    public String getDefaultDirection() {
        return defaultDirection;
    }

    public String getWebhookToken() {
        return webhookToken;
    }

    public boolean isWebhookEnabled() {
        return webhookEnabled;
    }

    public String getWebhookBaseUrl() {
        return webhookBaseUrl;
    }

    public String getStatus() {
        return status;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public Instant getLastEventAt() {
        return lastEventAt;
    }

    public Instant getLastSyncAt() {
        return lastSyncAt;
    }

    public int getSyncLogRetentionDays() {
        return syncLogRetentionDays;
    }

    public int getSyncLogMaxPerDevice() {
        return syncLogMaxPerDevice;
    }

    public boolean isActive() {
        return active;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}