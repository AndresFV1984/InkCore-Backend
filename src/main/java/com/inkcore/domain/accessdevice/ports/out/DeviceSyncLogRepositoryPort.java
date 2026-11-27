package com.inkcore.domain.accessdevice.ports.out;

import com.inkcore.domain.accessdevice.model.DeviceSyncLog;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;

import java.time.Instant;

public interface DeviceSyncLogRepositoryPort {

    DeviceSyncLog save(DeviceSyncLog log);

    PageResult<DeviceSyncLog> findPageByDevice(String deviceId, String companyId, PageQuery pageQuery);

    int deleteOlderThanForDevice(String deviceId, Instant cutoff);

    int trimExcessForDevice(String deviceId, int maxKeep);
}