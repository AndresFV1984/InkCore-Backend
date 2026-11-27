package com.inkcore.domain.accessdevice.model;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class DeviceUserCredential {

    private final String credentialId;
    private final String mapId;
    private final String companyId;
    private final String credentialType;
    private final String cardNo;
    private final String faceObjectKey;
    private final Map<String, Object> fingerprintSlots;
    private final Map<String, Object> rawMetaJson;
    private final Instant createdAt;
    private final Instant updatedAt;

    private DeviceUserCredential(
            String credentialId,
            String mapId,
            String companyId,
            String credentialType,
            String cardNo,
            String faceObjectKey,
            Map<String, Object> fingerprintSlots,
            Map<String, Object> rawMetaJson,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.credentialId = credentialId;
        this.mapId = mapId;
        this.companyId = companyId;
        this.credentialType = credentialType;
        this.cardNo = cardNo;
        this.faceObjectKey = faceObjectKey;
        this.fingerprintSlots = fingerprintSlots;
        this.rawMetaJson = rawMetaJson;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static DeviceUserCredential createNew(
            String mapId,
            String companyId,
            String credentialType,
            String cardNo,
            String faceObjectKey,
            Map<String, Object> fingerprintSlots,
            Map<String, Object> rawMetaJson,
            Instant now
    ) {
        return new DeviceUserCredential(
                UUID.randomUUID().toString(),
                mapId,
                companyId,
                credentialType,
                cardNo,
                faceObjectKey,
                fingerprintSlots,
                rawMetaJson,
                now,
                now
        );
    }

    public static DeviceUserCredential reconstitute(
            String credentialId,
            String mapId,
            String companyId,
            String credentialType,
            String cardNo,
            String faceObjectKey,
            Map<String, Object> fingerprintSlots,
            Map<String, Object> rawMetaJson,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new DeviceUserCredential(
                credentialId, mapId, companyId, credentialType, cardNo, faceObjectKey,
                fingerprintSlots, rawMetaJson, createdAt, updatedAt
        );
    }

    public String getCredentialId() {
        return credentialId;
    }

    public String getMapId() {
        return mapId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getCredentialType() {
        return credentialType;
    }

    public String getCardNo() {
        return cardNo;
    }

    public String getFaceObjectKey() {
        return faceObjectKey;
    }

    public Map<String, Object> getFingerprintSlots() {
        return fingerprintSlots;
    }

    public Map<String, Object> getRawMetaJson() {
        return rawMetaJson;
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
        if (!(o instanceof DeviceUserCredential that)) {
            return false;
        }
        return Objects.equals(credentialId, that.credentialId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(credentialId);
    }
}