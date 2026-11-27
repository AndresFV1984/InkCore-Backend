package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetAccessDeviceByIdUseCase {

    private final AccessDeviceSupport deviceSupport;

    public GetAccessDeviceByIdUseCase(AccessDeviceSupport deviceSupport) {
        this.deviceSupport = deviceSupport;
    }

    @Transactional(readOnly = true)
    public AccessDevice execute(String deviceId, String companyId) {
        return deviceSupport.requireDevice(deviceId, companyId);
    }
}