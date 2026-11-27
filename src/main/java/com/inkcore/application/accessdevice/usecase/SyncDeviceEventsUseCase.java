package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceSyncLogger;
import com.inkcore.application.accessdevice.HikvisionWebhookEventProcessor;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class SyncDeviceEventsUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final AccessDeviceRepositoryPort deviceRepository;
    private final HikvisionDevicePort hikvisionDevicePort;
    private final HikvisionWebhookEventProcessor eventProcessor;
    private final DeviceSyncLogger syncLogger;
    private final Clock clock;

    public SyncDeviceEventsUseCase(
            AccessDeviceSupport deviceSupport,
            AccessDeviceRepositoryPort deviceRepository,
            HikvisionDevicePort hikvisionDevicePort,
            HikvisionWebhookEventProcessor eventProcessor,
            DeviceSyncLogger syncLogger,
            Clock clock
    ) {
        this.deviceSupport = deviceSupport;
        this.deviceRepository = deviceRepository;
        this.hikvisionDevicePort = hikvisionDevicePort;
        this.eventProcessor = eventProcessor;
        this.syncLogger = syncLogger;
        this.clock = clock;
    }

    @Transactional
    public int execute(String deviceId, String companyId) {
        AccessDevice device = deviceSupport.requireDevice(deviceId, companyId);
        Instant since = device.getLastEventAt() != null ? device.getLastEventAt() : device.getCreatedAt();
        try {
            List<Map<String, Object>> rawEvents = hikvisionDevicePort.fetchAccessEvents(
                    deviceSupport.connectionParams(device),
                    since
            );
            int ingested = eventProcessor.ingestPollPayload(device, rawEvents);
            Instant now = Instant.now(clock);
            deviceRepository.save(device.withLastSyncAt(now, now).withLastEventAt(now, now));
            // Solo bitácora si hubo eventos o fue fallo (abajo); evita 1 fila cada 10 min en vacío.
            if (ingested > 0) {
                syncLogger.log(
                        deviceId,
                        companyId,
                        "sync_events",
                        true,
                        "Eventos sincronizados: " + ingested,
                        Map.of("count", ingested)
                );
            }
            return ingested;
        } catch (RuntimeException ex) {
            syncLogger.log(deviceId, companyId, "sync_events", false, ex.getMessage(), Map.of());
            throw ex;
        }
    }
}