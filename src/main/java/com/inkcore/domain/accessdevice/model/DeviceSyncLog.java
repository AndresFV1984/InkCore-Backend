package com.inkcore.domain.accessdevice.model;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class DeviceSyncLog {

    private final String logId;
    private final String deviceId;
    private final String companyId;
    private final String action;
    private final boolean success;
    private final String message;
    private final Map<String, Object> payload;
    private final Instant createdAt;

    private DeviceSyncLog(
            String logId,
            String deviceId,
            String companyId,
            String action,
            boolean success,
            String message,
            Map<String, Object> payload,
            Instant createdAt
    ) {
        this.logId = logId;
        this.deviceId = deviceId;
        this.companyId = companyId;
        this.action = action;
        this.success = success;
        this.message = message;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public static DeviceSyncLog createNew(
            String deviceId,
            String companyId,
            String action,
            boolean success,
            String message,
            Map<String, Object> payload,
            Instant now
    ) {
        return new DeviceSyncLog(
                UUID.randomUUID().toString(),
                deviceId,
                companyId,
                action,
                success,
                message,
                payload,
                now
        );
    }

    public static DeviceSyncLog reconstitute(
            String logId,
            String deviceId,
            String companyId,
            String action,
            boolean success,
            String message,
            Map<String, Object> payload,
            Instant createdAt
    ) {
        return new DeviceSyncLog(logId, deviceId, companyId, action, success, message, payload, createdAt);
    }

    public String getLogId() {
        return logId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getAction() {
        return action;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DeviceSyncLog that)) {
            return false;
        }
        return Objects.equals(logId, that.logId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(logId);
    }
}