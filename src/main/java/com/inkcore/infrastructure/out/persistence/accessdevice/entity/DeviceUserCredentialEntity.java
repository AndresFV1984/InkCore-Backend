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
@Table(name = "device_user_credentials", schema = "indicolors")
public class DeviceUserCredentialEntity implements org.springframework.data.domain.Persistable<String> {

    @Id
    @Column(name = "credential_id", length = 64)
    private String credentialId;

    @Transient
    private boolean isNew = true;

    @Column(name = "map_id", nullable = false, length = 64)
    private String mapId;

    @Column(name = "company_id", nullable = false, length = 64)
    private String companyId;

    @Column(name = "credential_type", nullable = false, length = 20)
    private String credentialType;

    @Column(name = "card_no", length = 64)
    private String cardNo;

    @Column(name = "face_object_key", length = 512)
    private String faceObjectKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "fingerprint_slots")
    private Map<String, Object> fingerprintSlots;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_meta_json")
    private Map<String, Object> rawMetaJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public DeviceUserCredentialEntity() {
    }

    @Override
    public String getId() {
        return credentialId;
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

    public String getCredentialId() {
        return credentialId;
    }

    public void setCredentialId(String credentialId) {
        this.credentialId = credentialId;
    }

    public String getMapId() {
        return mapId;
    }

    public void setMapId(String mapId) {
        this.mapId = mapId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public String getCredentialType() {
        return credentialType;
    }

    public void setCredentialType(String credentialType) {
        this.credentialType = credentialType;
    }

    public String getCardNo() {
        return cardNo;
    }

    public void setCardNo(String cardNo) {
        this.cardNo = cardNo;
    }

    public String getFaceObjectKey() {
        return faceObjectKey;
    }

    public void setFaceObjectKey(String faceObjectKey) {
        this.faceObjectKey = faceObjectKey;
    }

    public Map<String, Object> getFingerprintSlots() {
        return fingerprintSlots;
    }

    public void setFingerprintSlots(Map<String, Object> fingerprintSlots) {
        this.fingerprintSlots = fingerprintSlots;
    }

    public Map<String, Object> getRawMetaJson() {
        return rawMetaJson;
    }

    public void setRawMetaJson(Map<String, Object> rawMetaJson) {
        this.rawMetaJson = rawMetaJson;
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