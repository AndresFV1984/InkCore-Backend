package com.inkcore.infrastructure.out.persistence.accessdevice.mapper;

import com.inkcore.domain.accessdevice.model.DeviceSyncLog;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceSyncLogEntity;
import org.springframework.stereotype.Component;

@Component
public class DeviceSyncLogPersistenceMapper {

    public DeviceSyncLogEntity toNewEntity(DeviceSyncLog log) {
        DeviceSyncLogEntity e = new DeviceSyncLogEntity();
        copyScalars(log, e);
        return e;
    }

    public void copyScalars(DeviceSyncLog log, DeviceSyncLogEntity e) {
        e.setLogId(log.getLogId());
        e.setDeviceId(log.getDeviceId());
        e.setCompanyId(log.getCompanyId());
        e.setAction(log.getAction());
        e.setSuccess(log.isSuccess());
        e.setMessage(log.getMessage());
        e.setPayload(log.getPayload());
        e.setCreatedAt(log.getCreatedAt());
    }

    public DeviceSyncLog toDomain(DeviceSyncLogEntity e) {
        return DeviceSyncLog.reconstitute(
                e.getLogId(),
                e.getDeviceId(),
                e.getCompanyId(),
                e.getAction(),
                e.isSuccess(),
                e.getMessage(),
                e.getPayload(),
                e.getCreatedAt()
        );
    }
}