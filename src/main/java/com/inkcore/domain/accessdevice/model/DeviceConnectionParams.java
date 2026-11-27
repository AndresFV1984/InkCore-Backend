package com.inkcore.domain.accessdevice.model;

/**
 * Parámetros de conexión ISAPI (con contraseña en memoria; nunca serializar a JSON de salida).
 */
public record DeviceConnectionParams(
        String protocol,
        String ipAddress,
        int port,
        boolean verifyTls,
        String username,
        String password
) {

    public String baseUrl() {
        String scheme = "https".equalsIgnoreCase(protocol) ? "https" : "http";
        return scheme + "://" + ipAddress + ":" + port;
    }
}