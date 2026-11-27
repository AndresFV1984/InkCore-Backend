package com.inkcore.application.accessdevice;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.infrastructure.config.DeviceProperties;

public final class DeviceWebhookUrlSupport {

    private DeviceWebhookUrlSupport() {
    }

    public static String resolveBaseUrl(AccessDevice device, DeviceProperties deviceProperties) {
        String deviceBase = device.getWebhookBaseUrl();
        if (deviceBase != null && !deviceBase.isBlank()) {
            return deviceBase.trim();
        }
        String global = deviceProperties.getPublicBaseUrl();
        return global == null ? "" : global.trim();
    }

    public static String buildWebhookUrl(String baseUrl, String webhookToken) {
        if (webhookToken == null || webhookToken.isBlank()) {
            return "";
        }
        if (baseUrl == null || baseUrl.isBlank()) {
            return "/hikvision/events/" + webhookToken;
        }
        return baseUrl.replaceAll("/$", "") + "/hikvision/events/" + webhookToken;
    }
}