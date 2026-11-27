package com.inkcore.application.accessdevice.usecase;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "inkcore.devices.jobs-enabled", havingValue = "true", matchIfMissing = true)
public class AccessDeviceJobs {

    private static final Logger log = LoggerFactory.getLogger(AccessDeviceJobs.class);

    private final AccessDeviceRepositoryPort deviceRepository;
    private final TestDeviceConnectionUseCase testDeviceConnectionUseCase;
    private final SyncDeviceEventsUseCase syncDeviceEventsUseCase;
    private final CleanupDeviceSyncLogsUseCase cleanupDeviceSyncLogsUseCase;

    public AccessDeviceJobs(
            AccessDeviceRepositoryPort deviceRepository,
            TestDeviceConnectionUseCase testDeviceConnectionUseCase,
            SyncDeviceEventsUseCase syncDeviceEventsUseCase,
            CleanupDeviceSyncLogsUseCase cleanupDeviceSyncLogsUseCase
    ) {
        this.deviceRepository = deviceRepository;
        this.testDeviceConnectionUseCase = testDeviceConnectionUseCase;
        this.syncDeviceEventsUseCase = syncDeviceEventsUseCase;
        this.cleanupDeviceSyncLogsUseCase = cleanupDeviceSyncLogsUseCase;
    }

    @Scheduled(cron = "${inkcore.devices.health-check-cron:0 */5 * * * *}")
    public void healthCheck() {
        for (AccessDevice device : deviceRepository.findActiveDevices()) {
            try {
                testDeviceConnectionUseCase.executeHealthCheck(device.getDeviceId(), device.getCompanyId());
            } catch (RuntimeException ex) {
                log.debug("Health check falló deviceId={}: {}", device.getDeviceId(), ex.getMessage());
            }
        }
    }

    @Scheduled(cron = "${inkcore.devices.event-poll-cron:0 */10 * * * *}")
    public void pollEvents() {
        for (AccessDevice device : deviceRepository.findActiveDevices()) {
            try {
                syncDeviceEventsUseCase.execute(device.getDeviceId(), device.getCompanyId());
            } catch (RuntimeException ex) {
                log.debug("Poll eventos falló deviceId={}: {}", device.getDeviceId(), ex.getMessage());
            }
        }
    }

    @Scheduled(cron = "${inkcore.devices.sync-log-cleanup-cron:0 20 3 * * *}")
    public void cleanupSyncLogs() {
        try {
            cleanupDeviceSyncLogsUseCase.execute();
        } catch (RuntimeException ex) {
            log.warn("Purga device_sync_logs falló: {}", ex.getMessage());
        }
    }
}