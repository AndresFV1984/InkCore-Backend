package com.inkcore.infrastructure.out.persistence.accessdevice.mapper;

import com.inkcore.domain.accessdevice.model.DeviceUserCredential;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceUserCredentialEntity;
import org.springframework.stereotype.Component;

@Component
public class DeviceUserCredentialPersistenceMapper {

    public DeviceUserCredentialEntity toNewEntity(DeviceUserCredential credential) {
        DeviceUserCredentialEntity e = new DeviceUserCredentialEntity();
        copyScalars(credential, e);
        return e;
    }

    public void copyScalars(DeviceUserCredential credential, DeviceUserCredentialEntity e) {
        e.setCredentialId(credential.getCredentialId());
        e.setMapId(credential.getMapId());
        e.setCompanyId(credential.getCompanyId());
        e.setCredentialType(credential.getCredentialType());
        e.setCardNo(credential.getCardNo());
        e.setFaceObjectKey(credential.getFaceObjectKey());
        e.setFingerprintSlots(credential.getFingerprintSlots());
        e.setRawMetaJson(credential.getRawMetaJson());
        e.setCreatedAt(credential.getCreatedAt());
        e.setUpdatedAt(credential.getUpdatedAt());
    }

    public DeviceUserCredential toDomain(DeviceUserCredentialEntity e) {
        return DeviceUserCredential.reconstitute(
                e.getCredentialId(),
                e.getMapId(),
                e.getCompanyId(),
                e.getCredentialType(),
                e.getCardNo(),
                e.getFaceObjectKey(),
                e.getFingerprintSlots(),
                e.getRawMetaJson(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}