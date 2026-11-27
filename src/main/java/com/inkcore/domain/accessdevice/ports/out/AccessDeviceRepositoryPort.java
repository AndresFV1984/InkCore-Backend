package com.inkcore.domain.accessdevice.ports.out;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;

import java.util.List;
import java.util.Optional;

public interface AccessDeviceRepositoryPort {

    AccessDevice save(AccessDevice device);

    Optional<AccessDevice> findById(String deviceId);

    Optional<AccessDevice> findByIdAndCompanyId(String deviceId, String companyId);

    Optional<AccessDevice> findByWebhookToken(String webhookToken);

    PageResult<AccessDevice> findPageByCompanyId(String companyId, Boolean active, PageQuery pageQuery);

    boolean existsByCompanyIdAndSerialNumberExcludingDevice(String companyId, String serialNumber, String excludeDeviceId);

    List<AccessDevice> findActiveDevices();
}