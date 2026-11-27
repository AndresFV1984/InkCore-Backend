package com.inkcore.infrastructure.out.persistence.accessdevice.mapper;

import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceUserMapEntity;
import org.springframework.stereotype.Component;

@Component
public class DeviceUserMapPersistenceMapper {

    public DeviceUserMapEntity toNewEntity(DeviceUserMap map) {
        DeviceUserMapEntity e = new DeviceUserMapEntity();
        copyScalars(map, e);
        return e;
    }

    public void copyScalars(DeviceUserMap map, DeviceUserMapEntity e) {
        e.setMapId(map.getMapId());
        e.setDeviceId(map.getDeviceId());
        e.setCompanyId(map.getCompanyId());
        e.setUserId(map.getUserId());
        e.setEmployeeNo(map.getEmployeeNo());
        e.setSyncStatus(map.getSyncStatus());
        e.setLastError(map.getLastError());
        e.setSyncedAt(map.getSyncedAt());
        e.setConsentAt(map.getConsentAt());
        e.setConsentNote(map.getConsentNote());
        e.setCreatedAt(map.getCreatedAt());
        e.setUpdatedAt(map.getUpdatedAt());
    }

    public DeviceUserMap toDomain(DeviceUserMapEntity e) {
        return DeviceUserMap.reconstitute(
                e.getMapId(),
                e.getDeviceId(),
                e.getCompanyId(),
                e.getUserId(),
                e.getEmployeeNo(),
                e.getSyncStatus(),
                e.getLastError(),
                e.getSyncedAt(),
                e.getConsentAt(),
                e.getConsentNote(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}