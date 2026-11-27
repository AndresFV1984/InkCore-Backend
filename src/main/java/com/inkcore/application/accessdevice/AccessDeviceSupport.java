package com.inkcore.application.accessdevice;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.DeviceConnectionParams;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.infrastructure.security.DevicePasswordCipher;
import org.springframework.stereotype.Component;

@Component
public class AccessDeviceSupport {

    private final AccessDeviceRepositoryPort deviceRepository;
    private final DevicePasswordCipher passwordCipher;

    public AccessDeviceSupport(AccessDeviceRepositoryPort deviceRepository, DevicePasswordCipher passwordCipher) {
        this.deviceRepository = deviceRepository;
        this.passwordCipher = passwordCipher;
    }

    public AccessDevice requireDevice(String deviceId, String companyId) {
        return deviceRepository.findByIdAndCompanyId(deviceId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ACCESS_DEVICE_NOT_FOUND",
                        "Terminal de acceso no encontrada"
                ));
    }

    public DeviceConnectionParams connectionParams(AccessDevice device) {
        String password = passwordCipher.decrypt(device.getEncryptedPassword());
        return device.toConnectionParams(password);
    }
}