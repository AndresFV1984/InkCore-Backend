package com.inkcore.application.accessdevice.usecase;

import java.util.List;

public record UpdateAccessDeviceCommand(
        String companyId,
        String deviceId,
        String name,
        String description,
        String location,
        String model,
        String serialNumber,
        String ipAddress,
        int port,
        String protocol,
        boolean verifyTls,
        String username,
        String passwordOrNull,
        String timezone,
        String attendanceMode,
        String defaultDirection,
        boolean webhookEnabled,
        String webhookBaseUrl,
        int syncLogRetentionDays,
        int syncLogMaxPerDevice,
        List<ScheduleInput> schedules
) {
}