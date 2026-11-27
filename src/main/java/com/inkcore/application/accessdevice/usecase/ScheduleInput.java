package com.inkcore.application.accessdevice.usecase;

import java.util.List;

public record ScheduleInput(
        String status,
        String startTime,
        String endTime,
        List<Integer> daysOfWeek,
        boolean active
) {
}