package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListDeviceUsersUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final DeviceUserMapRepositoryPort userMapRepository;

    public ListDeviceUsersUseCase(AccessDeviceSupport deviceSupport, DeviceUserMapRepositoryPort userMapRepository) {
        this.deviceSupport = deviceSupport;
        this.userMapRepository = userMapRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<DeviceUserMap> execute(String deviceId, String companyId, PageQuery pageQuery) {
        deviceSupport.requireDevice(deviceId, companyId);
        return userMapRepository.findPageByDeviceAndCompany(deviceId, companyId, pageQuery);
    }
}