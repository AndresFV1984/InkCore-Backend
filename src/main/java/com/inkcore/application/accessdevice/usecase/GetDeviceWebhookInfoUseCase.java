package com.inkcore.application.accessdevice.usecase;

import com.inkcore.application.accessdevice.AccessDeviceSupport;
import com.inkcore.application.accessdevice.DeviceWebhookUrlSupport;
import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.infrastructure.config.DeviceProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetDeviceWebhookInfoUseCase {

    private final AccessDeviceSupport deviceSupport;
    private final DeviceProperties deviceProperties;

    public GetDeviceWebhookInfoUseCase(AccessDeviceSupport deviceSupport, DeviceProperties deviceProperties) {
        this.deviceSupport = deviceSupport;
        this.deviceProperties = deviceProperties;
    }

    @Transactional(readOnly = true)
    public WebhookInfo execute(String deviceId, String companyId) {
        AccessDevice device = deviceSupport.requireDevice(deviceId, companyId);
        String base = DeviceWebhookUrlSupport.resolveBaseUrl(device, deviceProperties);
        String url = DeviceWebhookUrlSupport.buildWebhookUrl(base, device.getWebhookToken());
        return new WebhookInfo(url, device.getWebhookToken(), device.isWebhookEnabled());
    }

    @Schema(name = "DeviceWebhookInfo", description = "URL completa y token del webhook Hikvision")
    public record WebhookInfo(
            @Schema(example = "https://inkcore.example.com/InkCore-backend/hikvision/events/seed-webhook-token-access-device-001")
            String webhookUrl,
            @Schema(example = "seed-webhook-token-access-device-001")
            String webhookToken,
            @Schema(example = "true")
            boolean webhookEnabled
    ) {
    }
}