package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.AttendanceScheduleSupport;
import com.inkcore.domain.accessdevice.exception.DeviceSerialAlreadyExistsException;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.EncryptedDevicePassword;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.DeviceAttendanceScheduleRepositoryPort;
import com.inkcore.infrastructure.security.DevicePasswordCipher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class UpdateAccessDeviceUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final AccessDeviceRepositoryPort deviceRepository;
    private final DeviceAttendanceScheduleRepositoryPort scheduleRepository;
    private final DevicePasswordCipher passwordCipher;
    private final Clock clock;

    public UpdateAccessDeviceUseCase(
            AccessDeviceSupport deviceSupport,
            AccessDeviceRepositoryPort deviceRepository,
            DeviceAttendanceScheduleRepositoryPort scheduleRepository,
            DevicePasswordCipher passwordCipher,
            Clock clock
    ) {
        this.deviceSupport = deviceSupport;
        this.deviceRepository = deviceRepository;
        this.scheduleRepository = scheduleRepository;
        this.passwordCipher = passwordCipher;
        this.clock = clock;
    }

    @Transactional
    public AccessDevice execute(UpdateAccessDeviceCommand command) {
        AccessDevice current = deviceSupport.requireDevice(command.deviceId(), command.companyId());
        if (command.serialNumber() != null && !command.serialNumber().isBlank()
                && deviceRepository.existsByCompanyIdAndSerialNumberExcludingDevice(
                command.companyId(), command.serialNumber(), command.deviceId())) {
            throw new DeviceSerialAlreadyExistsException(command.serialNumber());
        }
        EncryptedDevicePassword newPassword = null;
        if (command.passwordOrNull() != null && !command.passwordOrNull().isBlank()) {
            newPassword = passwordCipher.encrypt(command.passwordOrNull());
        }
        Instant now = Instant.now(clock);
        AccessDevice updated = current.withConnectionUpdate(
                command.name(),
                command.description(),
                command.location(),
                command.model(),
                command.serialNumber(),
                command.ipAddress(),
                command.port(),
                command.protocol(),
                command.verifyTls(),
                command.username(),
                newPassword,
                command.timezone(),
                command.attendanceMode(),
                command.defaultDirection(),
                command.webhookEnabled(),
                command.webhookBaseUrl(),
                command.syncLogRetentionDays(),
                command.syncLogMaxPerDevice(),
                now
        );
        AccessDevice saved = deviceRepository.save(updated);
        if (command.schedules() != null) {
            scheduleRepository.replaceAllForDevice(
                    saved.getDeviceId(),
                    saved.getCompanyId(),
                    AttendanceScheduleSupport.toSchedules(
                            saved.getDeviceId(),
                            saved.getCompanyId(),
                            command.schedules(),
                            now
                    )
            );
        }
        return saved;
    }
}