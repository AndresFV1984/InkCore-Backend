package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceSyncLogger;
import com.inkcore.application.accessdevice.DeviceWebhookUrlSupport;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.AttendanceSchedule;
import com.inkcore.domain.accessdevice.model.DeviceConnectionParams;
import com.inkcore.domain.accessdevice.ports.out.DeviceAttendanceScheduleRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import com.inkcore.infrastructure.config.DeviceProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApplyDeviceConfigUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final DeviceAttendanceScheduleRepositoryPort scheduleRepository;
    private final HikvisionDevicePort hikvisionDevicePort;
    private final DeviceSyncLogger syncLogger;
    private final DeviceProperties deviceProperties;

    public ApplyDeviceConfigUseCase(
            AccessDeviceSupport deviceSupport,
            DeviceAttendanceScheduleRepositoryPort scheduleRepository,
            HikvisionDevicePort hikvisionDevicePort,
            DeviceSyncLogger syncLogger,
            DeviceProperties deviceProperties
    ) {
        this.deviceSupport = deviceSupport;
        this.scheduleRepository = scheduleRepository;
        this.hikvisionDevicePort = hikvisionDevicePort;
        this.syncLogger = syncLogger;
        this.deviceProperties = deviceProperties;
    }

    @Transactional
    public Map<String, Object> execute(String deviceId, String companyId) {
        AccessDevice device = deviceSupport.requireDevice(deviceId, companyId);
        List<AttendanceSchedule> schedules = scheduleRepository.findByDeviceId(deviceId);
        String webhookUrl = DeviceWebhookUrlSupport.buildWebhookUrl(
                DeviceWebhookUrlSupport.resolveBaseUrl(device, deviceProperties),
                device.getWebhookToken()
        );

        DeviceConnectionParams params = deviceSupport.connectionParams(device);
        Map<String, Object> results = new LinkedHashMap<>();
        Map<String, Object> config = new HashMap<>();
        config.put("attendanceMode", device.getAttendanceMode());
        config.put("defaultDirection", device.getDefaultDirection());
        config.put("timezone", device.getTimezone());
        config.put("webhookUrl", webhookUrl);
        config.put("webhookEnabled", device.isWebhookEnabled());
        config.put("schedules", schedules.stream().map(this::schedulePayload).toList());

        Map<String, Object> timeStep = new LinkedHashMap<>();
        try {
            hikvisionDevicePort.syncTime(params, device.getTimezone());
            timeStep.put("status", "ok");
            timeStep.put("timezone", device.getTimezone());
        } catch (RuntimeException ex) {
            timeStep.put("status", "error");
            timeStep.put("message", ex.getMessage());
        }
        results.put("time", timeStep);

        Map<String, Object> webhookStep = new LinkedHashMap<>();
        webhookStep.put("status", "ok");
        webhookStep.put("url", webhookUrl);
        results.put("webhook", webhookStep);

        Map<String, Object> attendanceStep = new LinkedHashMap<>();
        try {
            hikvisionDevicePort.applyAttendanceConfig(params, config);
            attendanceStep.put("status", "ok");
            attendanceStep.put("schedules", schedules.size());
        } catch (RuntimeException ex) {
            attendanceStep.put("status", "error");
            attendanceStep.put("message", ex.getMessage());
            syncLogger.log(deviceId, companyId, "apply_config", false, ex.getMessage(), config);
            throw ex;
        }
        results.put("attendance", attendanceStep);
        syncLogger.log(deviceId, companyId, "apply_config", true, "Configuración aplicada", config);
        return results;
    }

    private Map<String, Object> schedulePayload(AttendanceSchedule schedule) {
        Map<String, Object> map = new HashMap<>();
        map.put("status", schedule.getStatus());
        map.put("startTime", schedule.formatStartTime());
        map.put("endTime", schedule.formatEndTime());
        map.put("daysOfWeek", schedule.getDaysOfWeekList());
        map.put("active", schedule.isActive());
        return map;
    }
}