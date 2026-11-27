package com.inkcore.infrastructure.in.rest.devices;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(name = "ScheduleRequest", description = "Franja horaria de asistencia automática del terminal")
public record ScheduleRequest(
        @NotBlank
        @Schema(
                description = "Estado de asistencia que aplica la franja",
                allowableValues = {
                        "check_in", "check_out", "break_in", "break_out", "overtime_in", "overtime_out"
                },
                example = "check_in",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String status,
        @NotBlank
        @Schema(description = "Inicio HH:mm (hora local del terminal)", example = "06:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String startTime,
        @NotBlank
        @Schema(description = "Fin HH:mm (debe ser > startTime)", example = "10:00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String endTime,
        @NotEmpty
        @Schema(description = "Días 0=domingo … 6=sábado", example = "[1, 2, 3, 4, 5]",
                requiredMode = Schema.RequiredMode.REQUIRED)
        List<@NotNull Integer> daysOfWeek,
        @Schema(description = "true=franja activa", example = "true")
        boolean active
) {
}
