package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceSyncLogger;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class OpenDeviceDoorUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final HikvisionDevicePort hikvisionDevicePort;
    private final DeviceSyncLogger syncLogger;

    public OpenDeviceDoorUseCase(
            AccessDeviceSupport deviceSupport,
            HikvisionDevicePort hikvisionDevicePort,
            DeviceSyncLogger syncLogger
    ) {
        this.deviceSupport = deviceSupport;
        this.hikvisionDevicePort = hikvisionDevicePort;
        this.syncLogger = syncLogger;
    }

    @Transactional
    public void execute(String deviceId, String companyId, int doorIndex) {
        AccessDevice device = deviceSupport.requireDevice(deviceId, companyId);
        try {
            hikvisionDevicePort.openDoor(deviceSupport.connectionParams(device), doorIndex);
            syncLogger.log(deviceId, companyId, "open_door", true, "Puerta abierta", Map.of("doorIndex", doorIndex));
        } catch (RuntimeException ex) {
            syncLogger.log(deviceId, companyId, "open_door", false, ex.getMessage(), Map.of("doorIndex", doorIndex));
            throw ex;
        }
    }
}