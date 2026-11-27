package com.inkcore.infrastructure.out.persistence.accessdevice.mapper;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.EncryptedDevicePassword;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.AccessDeviceEntity;
import org.springframework.stereotype.Component;

@Component
public class AccessDevicePersistenceMapper {

    public AccessDeviceEntity toNewEntity(AccessDevice device) {
        AccessDeviceEntity e = new AccessDeviceEntity();
        copyScalars(device, e);
        return e;
    }

    public void copyScalars(AccessDevice device, AccessDeviceEntity e) {
        e.setDeviceId(device.getDeviceId());
        e.setCompanyId(device.getCompanyId());
        e.setName(device.getName());
        e.setDescription(device.getDescription());
        e.setLocation(device.getLocation());
        e.setModel(device.getModel());
        e.setSerialNumber(device.getSerialNumber());
        e.setFirmwareVersion(device.getFirmwareVersion());
        e.setIpAddress(device.getIpAddress());
        e.setPort(device.getPort());
        e.setProtocol(device.getProtocol());
        e.setVerifyTls(device.isVerifyTls());
        e.setUsername(device.getUsername());
        EncryptedDevicePassword enc = device.getEncryptedPassword();
        e.setPasswordCiphertext(enc.ciphertext());
        e.setPasswordIv(enc.iv());
        e.setPasswordTag(enc.tag());
        e.setTimezone(device.getTimezone());
        e.setAttendanceMode(device.getAttendanceMode());
        e.setDefaultDirection(device.getDefaultDirection());
        e.setWebhookToken(device.getWebhookToken());
        e.setWebhookEnabled(device.isWebhookEnabled());
        e.setWebhookBaseUrl(device.getWebhookBaseUrl());
        e.setStatus(device.getStatus());
        e.setLastSeenAt(device.getLastSeenAt());
        e.setLastEventAt(device.getLastEventAt());
        e.setLastSyncAt(device.getLastSyncAt());
        e.setSyncLogRetentionDays(device.getSyncLogRetentionDays());
        e.setSyncLogMaxPerDevice(device.getSyncLogMaxPerDevice());
        e.setActive(device.isActive());
        e.setCreatedBy(device.getCreatedBy());
        e.setCreatedAt(device.getCreatedAt());
        e.setUpdatedAt(device.getUpdatedAt());
    }

    public AccessDevice toDomain(AccessDeviceEntity e) {
        return AccessDevice.reconstitute(
                e.getDeviceId(),
                e.getCompanyId(),
                e.getName(),
                e.getDescription(),
                e.getLocation(),
                e.getModel(),
                e.getSerialNumber(),
                e.getFirmwareVersion(),
                e.getIpAddress(),
                e.getPort(),
                e.getProtocol(),
                e.isVerifyTls(),
                e.getUsername(),
                new EncryptedDevicePassword(e.getPasswordCiphertext(), e.getPasswordIv(), e.getPasswordTag()),
                e.getTimezone(),
                e.getAttendanceMode(),
                e.getDefaultDirection(),
                e.getWebhookToken(),
                e.isWebhookEnabled(),
                e.getWebhookBaseUrl(),
                e.getStatus(),
                e.getLastSeenAt(),
                e.getLastEventAt(),
                e.getLastSyncAt(),
                e.getSyncLogRetentionDays(),
                e.getSyncLogMaxPerDevice(),
                e.isActive(),
                e.getCreatedBy(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}