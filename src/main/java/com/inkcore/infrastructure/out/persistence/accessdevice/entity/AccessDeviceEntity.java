package com.inkcore.infrastructure.out.persistence.accessdevice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.Instant;

@Entity
@Table(name = "access_devices", schema = "indicolors")
public class AccessDeviceEntity implements org.springframework.data.domain.Persistable<String> {

    @Id
    @Column(name = "device_id", length = 64)
    private String deviceId;

    @Transient
    private boolean isNew = true;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 200)
    private String location;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(name = "serial_number", length = 120)
    private String serialNumber;

    @Column(name = "firmware_version", length = 80)
    private String firmwareVersion;

    @Column(name = "ip_address", nullable = false, length = 45)
    private String ipAddress;

    @Column(nullable = false)
    private int port;

    @Column(nullable = false, length = 8)
    private String protocol;

    @Column(name = "verify_tls", nullable = false)
    private boolean verifyTls;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(name = "password_ciphertext", nullable = false)
    private byte[] passwordCiphertext;

    @Column(name = "password_iv", nullable = false)
    private byte[] passwordIv;

    @Column(name = "password_tag", nullable = false)
    private byte[] passwordTag;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(name = "attendance_mode", nullable = false, length = 20)
    private String attendanceMode;

    @Column(name = "default_direction", nullable = false, length = 20)
    private String defaultDirection;

    @Column(name = "webhook_token", nullable = false, length = 64, unique = true)
    private String webhookToken;

    @Column(name = "webhook_enabled", nullable = false)
    private boolean webhookEnabled;

    @Column(name = "webhook_base_url", length = 512)
    private String webhookBaseUrl;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "last_event_at")
    private Instant lastEventAt;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "sync_log_retention_days", nullable = false)
    private int syncLogRetentionDays;

    @Column(name = "sync_log_max_per_device", nullable = false)
    private int syncLogMaxPerDevice;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

  public AccessDeviceEntity() {
    }

    @Override
    public String getId() {
        return deviceId;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getFirmwareVersion() {
        return firmwareVersion;
    }

    public void setFirmwareVersion(String firmwareVersion) {
        this.firmwareVersion = firmwareVersion;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public boolean isVerifyTls() {
        return verifyTls;
    }

    public void setVerifyTls(boolean verifyTls) {
        this.verifyTls = verifyTls;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public byte[] getPasswordCiphertext() {
        return passwordCiphertext;
    }

    public void setPasswordCiphertext(byte[] passwordCiphertext) {
        this.passwordCiphertext = passwordCiphertext;
    }

    public byte[] getPasswordIv() {
        return passwordIv;
    }

    public void setPasswordIv(byte[] passwordIv) {
        this.passwordIv = passwordIv;
    }

    public byte[] getPasswordTag() {
        return passwordTag;
    }

    public void setPasswordTag(byte[] passwordTag) {
        this.passwordTag = passwordTag;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public String getAttendanceMode() {
        return attendanceMode;
    }

    public void setAttendanceMode(String attendanceMode) {
        this.attendanceMode = attendanceMode;
    }

    public String getDefaultDirection() {
        return defaultDirection;
    }

    public void setDefaultDirection(String defaultDirection) {
        this.defaultDirection = defaultDirection;
    }

    public String getWebhookToken() {
        return webhookToken;
    }

    public void setWebhookToken(String webhookToken) {
        this.webhookToken = webhookToken;
    }

    public boolean isWebhookEnabled() {
        return webhookEnabled;
    }

    public void setWebhookEnabled(boolean webhookEnabled) {
        this.webhookEnabled = webhookEnabled;
    }

    public String getWebhookBaseUrl() {
        return webhookBaseUrl;
    }

    public void setWebhookBaseUrl(String webhookBaseUrl) {
        this.webhookBaseUrl = webhookBaseUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }

    public Instant getLastEventAt() {
        return lastEventAt;
    }

    public void setLastEventAt(Instant lastEventAt) {
        this.lastEventAt = lastEventAt;
    }

    public Instant getLastSyncAt() {
        return lastSyncAt;
    }

    public void setLastSyncAt(Instant lastSyncAt) {
        this.lastSyncAt = lastSyncAt;
    }

    public int getSyncLogRetentionDays() {
        return syncLogRetentionDays;
    }

    public void setSyncLogRetentionDays(int syncLogRetentionDays) {
        this.syncLogRetentionDays = syncLogRetentionDays;
    }

    public int getSyncLogMaxPerDevice() {
        return syncLogMaxPerDevice;
    }

    public void setSyncLogMaxPerDevice(int syncLogMaxPerDevice) {
        this.syncLogMaxPerDevice = syncLogMaxPerDevice;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}