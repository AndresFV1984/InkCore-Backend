package com.inkcore.application.accessdevice.usecase;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.DeviceSyncLogRepositoryPort;
import com.inkcore.infrastructure.config.DeviceProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Mantiene {@code device_sync_logs} pequeña: purga por edad y tope por dispositivo.
 */
@Service
public class CleanupDeviceSyncLogsUseCase {

    private static final Logger log = LoggerFactory.getLogger(CleanupDeviceSyncLogsUseCase.class);

    private final DeviceSyncLogRepositoryPort syncLogRepository;
    private final AccessDeviceRepositoryPort deviceRepository;
    private final DeviceProperties deviceProperties;
    private final Clock clock;

    public CleanupDeviceSyncLogsUseCase(
            DeviceSyncLogRepositoryPort syncLogRepository,
            AccessDeviceRepositoryPort deviceRepository,
            DeviceProperties deviceProperties,
            Clock clock
    ) {
        this.syncLogRepository = syncLogRepository;
        this.deviceRepository = deviceRepository;
        this.deviceProperties = deviceProperties;
        this.clock = clock;
    }

    @Transactional
    public CleanupResult execute() {
        int byAge = 0;
        int byCap = 0;
        Instant now = Instant.now(clock);
        for (AccessDevice device : deviceRepository.findActiveDevices()) {
            int retentionDays = resolveRetentionDays(device);
            if (retentionDays > 0) {
                Instant cutoff = now.minus(retentionDays, ChronoUnit.DAYS);
                byAge += syncLogRepository.deleteOlderThanForDevice(device.getDeviceId(), cutoff);
            }
            int maxPerDevice = resolveMaxPerDevice(device);
            if (maxPerDevice > 0) {
                byCap += syncLogRepository.trimExcessForDevice(device.getDeviceId(), maxPerDevice);
            }
        }
        if (byAge > 0 || byCap > 0) {
            log.info("Purga device_sync_logs: {} por edad, {} por tope", byAge, byCap);
        }
        return new CleanupResult(byAge, byCap);
    }

    private int resolveRetentionDays(AccessDevice device) {
        int days = device.getSyncLogRetentionDays();
        return days > 0 ? days : deviceProperties.getSyncLogRetentionDays();
    }

    private int resolveMaxPerDevice(AccessDevice device) {
        int max = device.getSyncLogMaxPerDevice();
        return max > 0 ? max : deviceProperties.getSyncLogMaxPerDevice();
    }

    public record CleanupResult(int deletedByAge, int deletedByCap) {
    }
}