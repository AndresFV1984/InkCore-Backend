package com.inkcore.application.accessdevice.usecase;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListAccessDevicesUseCase {

    private final AccessDeviceRepositoryPort deviceRepository;

    public ListAccessDevicesUseCase(AccessDeviceRepositoryPort deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<AccessDevice> execute(String companyId, Boolean active, PageQuery pageQuery) {
        PageQuery query = pageQuery == null ? PageQuery.of(0, PageQuery.DEFAULT_SIZE) : pageQuery;
        return deviceRepository.findPageByCompanyId(companyId, active, query);
    }
}