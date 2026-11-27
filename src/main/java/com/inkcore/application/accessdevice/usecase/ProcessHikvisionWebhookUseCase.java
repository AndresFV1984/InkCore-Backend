package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.HikvisionWebhookEventProcessor;
import com.inkcore.domain.accessdevice.exception.InvalidWebhookTokenException;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProcessHikvisionWebhookUseCase {

    private final AccessDeviceRepositoryPort deviceRepository;
    private final HikvisionWebhookEventProcessor eventProcessor;

    public ProcessHikvisionWebhookUseCase(
            AccessDeviceRepositoryPort deviceRepository,
            HikvisionWebhookEventProcessor eventProcessor
    ) {
        this.deviceRepository = deviceRepository;
        this.eventProcessor = eventProcessor;
    }

    @Transactional
    public void execute(String deviceToken, String rawBody) {
        AccessDevice device = deviceRepository.findByWebhookToken(deviceToken)
                .filter(d -> d.isActive() && d.isWebhookEnabled())
                .orElseThrow(InvalidWebhookTokenException::new);
        eventProcessor.processWebhook(device, rawBody);
    }
}