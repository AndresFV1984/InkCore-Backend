package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class RegenerateDeviceWebhookTokenUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final AccessDeviceRepositoryPort deviceRepository;
    private final Clock clock;

    public RegenerateDeviceWebhookTokenUseCase(
            AccessDeviceSupport deviceSupport,
            AccessDeviceRepositoryPort deviceRepository,
            Clock clock
    ) {
        this.deviceSupport = deviceSupport;
        this.deviceRepository = deviceRepository;
        this.clock = clock;
    }

    @Transactional
    public AccessDevice execute(String deviceId, String companyId) {
        AccessDevice current = deviceSupport.requireDevice(deviceId, companyId);
        Instant now = Instant.now(clock);
        return deviceRepository.save(current.withRegeneratedWebhookToken(now));
    }
}