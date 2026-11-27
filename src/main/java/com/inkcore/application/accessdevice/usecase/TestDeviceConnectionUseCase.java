package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceSyncLogger;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.DeviceConnectionParams;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort.DeviceProbeResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Service
public class TestDeviceConnectionUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final AccessDeviceRepositoryPort deviceRepository;
    private final HikvisionDevicePort hikvisionDevicePort;
    private final DeviceSyncLogger syncLogger;
    private final Clock clock;

    public TestDeviceConnectionUseCase(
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
    public DeviceProbeResult executeForDevice(String deviceId, String companyId) {
        AccessDevice device = deviceSupport.requireDevice(deviceId, companyId);
        DeviceConnectionParams params = deviceSupport.connectionParams(device);
        return runProbe(device, params, "test_connection", true);
    }

    /**
     * Health check periódico: actualiza status/last_seen pero solo escribe bitácora
     * si falla o si cambia online↔offline (evita crecer device_sync_logs cada 5 min).
     */
    @Transactional
    public DeviceProbeResult executeHealthCheck(String deviceId, String companyId) {
        AccessDevice device = deviceSupport.requireDevice(deviceId, companyId);
        DeviceConnectionParams params = deviceSupport.connectionParams(device);
        return runProbe(device, params, "health_check", false);
    }

    @Transactional(readOnly = true)
    public DeviceProbeResult executeProbe(DeviceConnectionParams params) {
        return hikvisionDevicePort.probeDeviceInfo(params);
    }

    private DeviceProbeResult runProbe(
            AccessDevice device,
            DeviceConnectionParams params,
            String action,
            boolean logSuccessAlways
    ) {
        Instant now = Instant.now(clock);
        String previousStatus = device.getStatus();
        try {
            DeviceProbeResult result = hikvisionDevicePort.probeDeviceInfo(params);
            AccessDevice updated = device
                    .withStatus("online", now, now)
                    .withDeviceInfo(result.serialNumber(), result.firmwareVersion(), now);
            deviceRepository.save(updated);
            boolean statusChanged = !"online".equals(previousStatus);
            if (logSuccessAlways || statusChanged) {
                syncLogger.log(
                        device.getDeviceId(),
                        device.getCompanyId(),
                        action,
                        true,
                        statusChanged ? "Terminal en línea" : "Conexión OK",
                        Map.of()
                );
            }
            return result;
        } catch (RuntimeException ex) {
            deviceRepository.save(device.withStatus("offline", device.getLastSeenAt(), now));
            syncLogger.log(device.getDeviceId(), device.getCompanyId(), action, false, ex.getMessage(), Map.of());
            throw ex;
        }
    }
}