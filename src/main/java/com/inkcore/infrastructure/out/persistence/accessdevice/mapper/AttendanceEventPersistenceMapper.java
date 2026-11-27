package com.inkcore.infrastructure.out.persistence.accessdevice.mapper;

import com.inkcore.domain.accessdevice.model.AttendanceEvent;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.AttendanceEventEntity;
import org.springframework.stereotype.Component;

@Component
public class AttendanceEventPersistenceMapper {

    public AttendanceEventEntity toNewEntity(AttendanceEvent event) {
        AttendanceEventEntity e = new AttendanceEventEntity();
        copyScalars(event, e);
        return e;
    }

    public void copyScalars(AttendanceEvent event, AttendanceEventEntity e) {
        e.setEventId(event.getEventId());
        e.setDeviceId(event.getDeviceId());
        e.setCompanyId(event.getCompanyId());
        e.setEmployeeNo(event.getEmployeeNo());
        e.setUserId(event.getUserId());
        e.setEmployeeName(event.getEmployeeName());
        e.setEventTime(event.getEventTime());
        e.setAttendanceStatus(event.getAttendanceStatus());
        e.setVerifyMode(event.getVerifyMode());
        e.setMajorEventType(event.getMajorEventType());
        e.setMinorEventType(event.getMinorEventType());
        e.setDeviceSerialNo(event.getDeviceSerialNo());
        e.setPhotoObjectKey(event.getPhotoObjectKey());
        e.setRawPayload(event.getRawPayload());
        e.setReceivedVia(event.getReceivedVia());
        e.setCreatedAt(event.getCreatedAt());
    }

    public AttendanceEvent toDomain(AttendanceEventEntity e) {
        return AttendanceEvent.reconstitute(
                e.getEventId(),
                e.getDeviceId(),
                e.getCompanyId(),
                e.getEmployeeNo(),
                e.getUserId(),
                e.getEmployeeName(),
                e.getEventTime(),
                e.getAttendanceStatus(),
                e.getVerifyMode(),
                e.getMajorEventType(),
                e.getMinorEventType(),
                e.getDeviceSerialNo(),
                e.getPhotoObjectKey(),
                e.getRawPayload(),
                e.getReceivedVia(),
                e.getCreatedAt()
        );
    }
}