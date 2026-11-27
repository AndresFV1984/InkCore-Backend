package com.inkcore.domain.accessdevice.model;

import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AttendanceSchedule {

    private static final Set<String> STATUSES = Set.of(
            "check_in",
            "check_out",
            "break_in",
            "break_out",
            "overtime_in",
            "overtime_out"
    );
    private static final DateTimeFormatter TIME_HM = DateTimeFormatter.ofPattern("H:mm");

    private final String scheduleId;
    private final String deviceId;
    private final String companyId;
    private final String status;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int[] daysOfWeek;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;

    private AttendanceSchedule(
            String scheduleId,
            String deviceId,
            String companyId,
            String status,
            LocalTime startTime,
            LocalTime endTime,
            int[] daysOfWeek,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.scheduleId = scheduleId;
        this.deviceId = deviceId;
        this.companyId = companyId;
        this.status = status;
        this.startTime = startTime;
        this.endTime = endTime;
        this.daysOfWeek = daysOfWeek;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static AttendanceSchedule createNew(
            String deviceId,
            String companyId,
            String status,
            String startTimeHm,
            String endTimeHm,
            List<Integer> daysOfWeek,
            boolean active,
            Instant now
    ) {
        return new AttendanceSchedule(
                UUID.randomUUID().toString(),
                deviceId,
                companyId,
                normalizeStatus(status),
                parseTime(startTimeHm, "startTime"),
                parseTime(endTimeHm, "endTime"),
                normalizeDays(daysOfWeek),
                active,
                now,
                now
        );
    }

    public static AttendanceSchedule reconstitute(
            String scheduleId,
            String deviceId,
            String companyId,
            String status,
            LocalTime startTime,
            LocalTime endTime,
            int[] daysOfWeek,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new AttendanceSchedule(
                scheduleId,
                deviceId,
                companyId,
                status,
                startTime,
                endTime,
                daysOfWeek == null ? new int[0] : daysOfWeek.clone(),
                active,
                createdAt,
                updatedAt
        );
    }

    public String formatStartTime() {
        return startTime.format(TIME_HM);
    }

    public String formatEndTime() {
        return endTime.format(TIME_HM);
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("status es obligatorio");
        }
        String trimmed = status.trim();
        for (String allowed : STATUSES) {
            if (allowed.equalsIgnoreCase(trimmed)) {
                return allowed;
            }
        }
        throw new IllegalArgumentException("status inválido");
    }

    private static LocalTime parseTime(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " es obligatorio");
        }
        try {
            return LocalTime.parse(value.trim(), TIME_HM);
        } catch (DateTimeParseException ex) {
            try {
                return LocalTime.parse(value.trim(), DateTimeFormatter.ofPattern("HH:mm"));
            } catch (DateTimeParseException ex2) {
                throw new IllegalArgumentException(field + " inválido (use HH:mm)");
            }
        }
    }

    private static int[] normalizeDays(List<Integer> days) {
        if (days == null || days.isEmpty()) {
            throw new IllegalArgumentException("daysOfWeek no puede estar vacío");
        }
        int[] normalized = days.stream().mapToInt(Integer::intValue).sorted().distinct().toArray();
        for (int day : normalized) {
            if (day < 0 || day > 6) {
                throw new IllegalArgumentException("daysOfWeek debe estar entre 0 y 6");
            }
        }
        return normalized;
    }

    public String getScheduleId() {
        return scheduleId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getStatus() {
        return status;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public int[] getDaysOfWeek() {
        return daysOfWeek.clone();
    }

    public List<Integer> getDaysOfWeekList() {
        return Arrays.stream(daysOfWeek).boxed().toList();
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}