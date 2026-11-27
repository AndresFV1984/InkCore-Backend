package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceSyncLogger;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.domain.user.ports.out.UserRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
public class SyncDeviceUserUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final DeviceUserMapRepositoryPort userMapRepository;
    private final HikvisionDevicePort hikvisionDevicePort;
    private final UserRepositoryPort userRepository;
    private final DeviceSyncLogger syncLogger;
    private final Clock clock;

    public SyncDeviceUserUseCase(
            AccessDeviceSupport deviceSupport,
            DeviceUserMapRepositoryPort userMapRepository,
            HikvisionDevicePort hikvisionDevicePort,
            UserRepositoryPort userRepository,
            DeviceSyncLogger syncLogger,
            Clock clock
    ) {
        this.deviceSupport = deviceSupport;
        this.userMapRepository = userMapRepository;
        this.hikvisionDevicePort = hikvisionDevicePort;
        this.userRepository = userRepository;
        this.syncLogger = syncLogger;
        this.clock = clock;
    }

    @Transactional
    public DeviceUserMap execute(String mapId, String companyId) {
        DeviceUserMap map = userMapRepository.findByIdAndCompanyId(mapId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("DEVICE_USER_MAP_NOT_FOUND", "Enrolamiento no encontrado"));
        AccessDevice device = deviceSupport.requireDevice(map.getDeviceId(), companyId);
        Map<String, Object> payload = new HashMap<>();
        String name = userRepository.findById(map.getUserId())
                .map(u -> u.getName() != null ? u.getName() : map.getEmployeeNo())
                .orElse(map.getEmployeeNo());
        payload.put("name", name);
        Instant now = Instant.now(clock);
        try {
            hikvisionDevicePort.upsertEmployee(deviceSupport.connectionParams(device), map, payload);
            DeviceUserMap synced = userMapRepository.save(map.withSyncResult("synced", null, now, now));
            syncLogger.log(device.getDeviceId(), companyId, "sync_user", true, "Usuario sincronizado", Map.of("employeeNo", map.getEmployeeNo()));
            return synced;
        } catch (RuntimeException ex) {
            DeviceUserMap errored = userMapRepository.save(map.withSyncResult("error", ex.getMessage(), null, now));
            syncLogger.log(device.getDeviceId(), companyId, "sync_user", false, ex.getMessage(), Map.of("employeeNo", map.getEmployeeNo()));
            throw ex;
        }
    }
}