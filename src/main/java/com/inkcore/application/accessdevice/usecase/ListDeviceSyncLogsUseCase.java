package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.domain.accessdevice.model.DeviceSyncLog;
import com.inkcore.domain.accessdevice.ports.out.DeviceSyncLogRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListDeviceSyncLogsUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final DeviceSyncLogRepositoryPort syncLogRepository;

    public ListDeviceSyncLogsUseCase(AccessDeviceSupport deviceSupport, DeviceSyncLogRepositoryPort syncLogRepository) {
        this.deviceSupport = deviceSupport;
        this.syncLogRepository = syncLogRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<DeviceSyncLog> execute(String deviceId, String companyId, PageQuery pageQuery) {
        deviceSupport.requireDevice(deviceId, companyId);
        return syncLogRepository.findPageByDevice(deviceId, companyId, pageQuery);
    }
}