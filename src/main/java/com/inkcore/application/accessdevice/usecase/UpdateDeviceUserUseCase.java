package com.inkcore.application.accessdevice.usecase;

import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class UpdateDeviceUserUseCase {

    private final DeviceUserMapRepositoryPort userMapRepository;
    private final Clock clock;

    public UpdateDeviceUserUseCase(DeviceUserMapRepositoryPort userMapRepository, Clock clock) {
        this.userMapRepository = userMapRepository;
        this.clock = clock;
    }

    @Transactional
    public DeviceUserMap execute(String mapId, String companyId, String employeeNo, Instant consentAt, String consentNote) {
        DeviceUserMap map = userMapRepository.findByIdAndCompanyId(mapId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("DEVICE_USER_MAP_NOT_FOUND", "Enrolamiento no encontrado"));
        Instant now = Instant.now(clock);
        DeviceUserMap updated = map.updateEmployeeNo(employeeNo, now);
        if (consentAt != null || consentNote != null) {
            updated = DeviceUserMap.reconstitute(
                    updated.getMapId(),
                    updated.getDeviceId(),
                    updated.getCompanyId(),
                    updated.getUserId(),
                    updated.getEmployeeNo(),
                    updated.getSyncStatus(),
                    updated.getLastError(),
                    updated.getSyncedAt(),
                    consentAt != null ? consentAt : updated.getConsentAt(),
                    consentNote != null ? consentNote : updated.getConsentNote(),
                    updated.getCreatedAt(),
                    now
            );
        }
        return userMapRepository.save(updated);
    }
}