package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.domain.accessdevice.model.AttendanceEvent;
import com.inkcore.domain.accessdevice.ports.out.AttendanceEventRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListAttendanceEventsUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final AttendanceEventRepositoryPort eventRepository;

    public ListAttendanceEventsUseCase(AccessDeviceSupport deviceSupport, AttendanceEventRepositoryPort eventRepository) {
        this.deviceSupport = deviceSupport;
        this.eventRepository = eventRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<AttendanceEvent> execute(String deviceId, String companyId, PageQuery pageQuery) {
        deviceSupport.requireDevice(deviceId, companyId);
        return eventRepository.findPageByDevice(deviceId, companyId, pageQuery);
    }
}