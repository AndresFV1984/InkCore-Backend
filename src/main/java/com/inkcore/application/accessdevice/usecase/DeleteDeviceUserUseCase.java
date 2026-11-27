package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceSyncLogger;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserCredentialRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class DeleteDeviceUserUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final DeviceUserMapRepositoryPort userMapRepository;
    private final DeviceUserCredentialRepositoryPort credentialRepository;
    private final HikvisionDevicePort hikvisionDevicePort;
    private final DeviceSyncLogger syncLogger;

    public DeleteDeviceUserUseCase(
            AccessDeviceSupport deviceSupport,
            DeviceUserMapRepositoryPort userMapRepository,
            DeviceUserCredentialRepositoryPort credentialRepository,
            HikvisionDevicePort hikvisionDevicePort,
            DeviceSyncLogger syncLogger
    ) {
        this.deviceSupport = deviceSupport;
        this.userMapRepository = userMapRepository;
        this.credentialRepository = credentialRepository;
        this.hikvisionDevicePort = hikvisionDevicePort;
        this.syncLogger = syncLogger;
    }

    @Transactional
    public void execute(String mapId, String companyId) {
        DeviceUserMap map = userMapRepository.findByIdAndCompanyId(mapId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("DEVICE_USER_MAP_NOT_FOUND", "Enrolamiento no encontrado"));
        AccessDevice device = deviceSupport.requireDevice(map.getDeviceId(), companyId);
        try {
            hikvisionDevicePort.deleteEmployee(deviceSupport.connectionParams(device), map.getEmployeeNo());
            syncLogger.log(device.getDeviceId(), companyId, "delete_user", true, "Usuario eliminado del terminal", Map.of("employeeNo", map.getEmployeeNo()));
        } catch (RuntimeException ex) {
            syncLogger.log(device.getDeviceId(), companyId, "delete_user", false, ex.getMessage(), Map.of("employeeNo", map.getEmployeeNo()));
        }
        credentialRepository.deleteByMapId(mapId);
        userMapRepository.deleteById(mapId);
    }
}