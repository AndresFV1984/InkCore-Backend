package com.inkcore.domain.accessdevice.ports.out;

import com.inkcore.domain.accessdevice.model.DeviceConnectionParams;
import com.inkcore.domain.accessdevice.model.DeviceUserMap;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface HikvisionDevicePort {

    DeviceProbeResult probe(DeviceConnectionParams params);

    DeviceProbeResult probeDeviceInfo(DeviceConnectionParams params);

    void syncTime(DeviceConnectionParams params, String timezone);

    void openDoor(DeviceConnectionParams params, int doorIndex);

    void applyAttendanceConfig(DeviceConnectionParams params, Map<String, Object> config);

    List<Map<String, Object>> fetchAccessEvents(DeviceConnectionParams params, Instant since);

    void upsertEmployee(DeviceConnectionParams params, DeviceUserMap map, Map<String, Object> employeePayload);

    void deleteEmployee(DeviceConnectionParams params, String employeeNo);

    record DeviceProbeResult(boolean online, String serialNumber, String firmwareVersion, String rawBody) {
    }
}