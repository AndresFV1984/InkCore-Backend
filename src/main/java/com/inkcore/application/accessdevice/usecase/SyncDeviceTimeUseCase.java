package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceSyncLogger;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Service
public class SyncDeviceTimeUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final AccessDeviceRepositoryPort deviceRepository;
    private final HikvisionDevicePort hikvisionDevicePort;
    private final DeviceSyncLogger syncLogger;
    private final Clock clock;

    public SyncDeviceTimeUseCase(
            AccessDeviceSupport deviceSupport,
            AccessDeviceRepositoryPort deviceRepository,
            HikvisionDevicePort hikvisionDevicePort,
            DeviceSyncLogger syncLogger,
            Clock clock
    ) {
        this.deviceSupport = deviceSupport;
        this.deviceRepository = deviceRepository;
        this.hikvisionDevicePort = hikvisionDevicePort;
        this.syncLogger = syncLogger;
        this.clock = clock;
    }

    @Transactional
    public void execute(String deviceId, String companyId) {
        AccessDevice device = deviceSupport.requireDevice(deviceId, companyId);
        try {
            hikvisionDevicePort.syncTime(deviceSupport.connectionParams(device), device.getTimezone());
            Instant now = Instant.now(clock);
            deviceRepository.save(device.withLastSyncAt(now, now));
            syncLogger.log(deviceId, companyId, "sync_time", true, "Hora sincronizada", Map.of("timezone", device.getTimezone()));
        } catch (RuntimeException ex) {
            syncLogger.log(deviceId, companyId, "sync_time", false, ex.getMessage(), Map.of());
            throw ex;
        }
    }
}