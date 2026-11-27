package com.inkcore.application.accessdevice;

import com.inkcore.domain.accessdevice.model.DeviceSyncLog;
import com.inkcore.domain.accessdevice.ports.out.DeviceSyncLogRepositoryPort;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Component
public class DeviceSyncLogger {

    private final DeviceSyncLogRepositoryPort syncLogRepository;
    private final Clock clock;

    public DeviceSyncLogger(DeviceSyncLogRepositoryPort syncLogRepository, Clock clock) {
        this.syncLogRepository = syncLogRepository;
        this.clock = clock;
    }

    public void log(String deviceId, String companyId, String action, boolean success, String message, Map<String, Object> payload) {
        Instant now = Instant.now(clock);
        syncLogRepository.save(DeviceSyncLog.createNew(deviceId, companyId, action, success, message, payload, now));
    }
}