package com.inkcore.application.accessdevice.usecase;

import java.util.List;

public record RegisterAccessDeviceCommand(
        String companyId,
        String createdBy,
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
        String password,
        String timezone,
        String attendanceMode,
        String defaultDirection,
        boolean webhookEnabled,
        String webhookBaseUrl,
        Integer syncLogRetentionDays,
        Integer syncLogMaxPerDevice,
        List<ScheduleInput> schedules
) {
}