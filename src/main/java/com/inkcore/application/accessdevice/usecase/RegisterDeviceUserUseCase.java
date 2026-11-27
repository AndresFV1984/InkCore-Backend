package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.domain.accessdevice.model.DeviceUserCredential;
import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserCredentialRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.domain.user.ports.out.UserRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class RegisterDeviceUserUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final DeviceUserMapRepositoryPort userMapRepository;
    private final DeviceUserCredentialRepositoryPort credentialRepository;
    private final UserRepositoryPort userRepository;
    private final Clock clock;

    public RegisterDeviceUserUseCase(
            AccessDeviceSupport deviceSupport,
            DeviceUserMapRepositoryPort userMapRepository,
            DeviceUserCredentialRepositoryPort credentialRepository,
            UserRepositoryPort userRepository,
            Clock clock
    ) {
        this.deviceSupport = deviceSupport;
        this.userMapRepository = userMapRepository;
        this.credentialRepository = credentialRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public DeviceUserMap execute(RegisterDeviceUserCommand command) {
        deviceSupport.requireDevice(command.deviceId(), command.companyId());
        userRepository.findById(command.userId()).orElseThrow(() ->
                new ResourceNotFoundException("USER_NOT_FOUND", "Usuario no encontrado"));
        if (userMapRepository.findByDeviceIdAndUserId(command.deviceId(), command.userId()).isPresent()) {
            throw new IllegalArgumentException("El usuario ya está enrolado en este terminal");
        }
        Instant now = Instant.now(clock);
        DeviceUserMap map = userMapRepository.save(DeviceUserMap.createNew(
                command.deviceId(),
                command.companyId(),
                command.userId(),
                command.employeeNo(),
                command.consentAt(),
                command.consentNote(),
                now
        ));
        if (command.credentials() != null) {
            for (CredentialInput cred : command.credentials()) {
                credentialRepository.save(DeviceUserCredential.createNew(
                        map.getMapId(),
                        command.companyId(),
                        cred.credentialType(),
                        cred.cardNo(),
                        cred.faceObjectKey(),
                        cred.fingerprintSlots(),
                        cred.rawMetaJson(),
                        now
                ));
            }
        }
        return map;
    }

    public record RegisterDeviceUserCommand(
            String companyId,
            String deviceId,
            String userId,
            String employeeNo,
            Instant consentAt,
            String consentNote,
            List<CredentialInput> credentials
    ) {
    }

    public record CredentialInput(
            String credentialType,
            String cardNo,
            String faceObjectKey,
            Map<String, Object> fingerprintSlots,
            Map<String, Object> rawMetaJson
    ) {
    }
}