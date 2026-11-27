package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AttendanceScheduleSupport;
import com.inkcore.domain.accessdevice.exception.DeviceSerialAlreadyExistsException;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.DeviceAttendanceScheduleRepositoryPort;
import com.inkcore.infrastructure.security.DevicePasswordCipher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class RegisterAccessDeviceUseCase {

    private final AccessDeviceRepositoryPort deviceRepository;
    private final DeviceAttendanceScheduleRepositoryPort scheduleRepository;
    private final DevicePasswordCipher passwordCipher;
    private final Clock clock;

    public RegisterAccessDeviceUseCase(
            AccessDeviceRepositoryPort deviceRepository,
            DeviceAttendanceScheduleRepositoryPort scheduleRepository,
            DevicePasswordCipher passwordCipher,
            Clock clock
    ) {
        this.deviceRepository = deviceRepository;
        this.scheduleRepository = scheduleRepository;
        this.passwordCipher = passwordCipher;
        this.clock = clock;
    }

    @Transactional
    public AccessDevice execute(RegisterAccessDeviceCommand command) {
        if (command.serialNumber() != null && !command.serialNumber().isBlank()
                && deviceRepository.existsByCompanyIdAndSerialNumberExcludingDevice(
                command.companyId(), command.serialNumber(), "")) {
            throw new DeviceSerialAlreadyExistsException(command.serialNumber());
        }
        Instant now = Instant.now(clock);
        AccessDevice device = AccessDevice.createNew(
                command.companyId(),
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
                passwordCipher.encrypt(command.password()),
                command.timezone(),
                command.attendanceMode(),
                command.defaultDirection(),
                command.webhookEnabled(),
                command.webhookBaseUrl(),
                command.syncLogRetentionDays(),
                command.syncLogMaxPerDevice(),
                command.createdBy(),
                now
        );
        AccessDevice saved = deviceRepository.save(device);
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
        return saved;
    }
}