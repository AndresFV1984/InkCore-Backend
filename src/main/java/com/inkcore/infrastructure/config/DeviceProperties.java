package com.inkcore.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "inkcore.devices")
public class DeviceProperties {

    private String secretKeyHex;
    private int connectTimeoutMs = 5_000;
    private int readTimeoutMs = 30_000;
    private boolean jobsEnabled = true;
    private String healthCheckCron = "0 */5 * * * *";
    private String eventPollCron = "0 */10 * * * *";
    private String publicBaseUrl = "";
    /** Días a conservar en device_sync_logs (0 = no purgar por edad). */
    private int syncLogRetentionDays = 14;
    /** Máximo de filas por device_id (0 = sin tope). */
    private int syncLogMaxPerDevice = 200;
    private String syncLogCleanupCron = "0 20 3 * * *";

    public String getSecretKeyHex() {
        return secretKeyHex;
    }

    public void setSecretKeyHex(String secretKeyHex) {
        this.secretKeyHex = secretKeyHex;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }

    public boolean isJobsEnabled() {
        return jobsEnabled;
    }

    public void setJobsEnabled(boolean jobsEnabled) {
        this.jobsEnabled = jobsEnabled;
    }

    public String getHealthCheckCron() {
        return healthCheckCron;
    }

    public void setHealthCheckCron(String healthCheckCron) {
        this.healthCheckCron = healthCheckCron;
    }

    public String getEventPollCron() {
        return eventPollCron;
    }

    public void setEventPollCron(String eventPollCron) {
        this.eventPollCron = eventPollCron;
    }

    public String getPublicBaseUrl() {
        return publicBaseUrl;
    }

    public void setPublicBaseUrl(String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl;
    }

    public int getSyncLogRetentionDays() {
        return syncLogRetentionDays;
    }

    public void setSyncLogRetentionDays(int syncLogRetentionDays) {
        this.syncLogRetentionDays = syncLogRetentionDays;
    }

    public int getSyncLogMaxPerDevice() {
        return syncLogMaxPerDevice;
    }

    public void setSyncLogMaxPerDevice(int syncLogMaxPerDevice) {
        this.syncLogMaxPerDevice = syncLogMaxPerDevice;
    }

    public String getSyncLogCleanupCron() {
        return syncLogCleanupCron;
    }

    public void setSyncLogCleanupCron(String syncLogCleanupCron) {
        this.syncLogCleanupCron = syncLogCleanupCron;
    }
}