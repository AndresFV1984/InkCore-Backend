package com.inkcore.domain.accessdevice.ports.out;

import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;

import java.util.List;
import java.util.Optional;

public interface DeviceUserMapRepositoryPort {

    DeviceUserMap save(DeviceUserMap map);

    Optional<DeviceUserMap> findByIdAndCompanyId(String mapId, String companyId);

    Optional<DeviceUserMap> findByDeviceIdAndUserId(String deviceId, String userId);

    Optional<DeviceUserMap> findByDeviceIdAndEmployeeNo(String deviceId, String employeeNo);

    PageResult<DeviceUserMap> findPageByDeviceAndCompany(String deviceId, String companyId, PageQuery pageQuery);

    List<DeviceUserMap> findByDeviceId(String deviceId);

    void deleteById(String mapId);
}