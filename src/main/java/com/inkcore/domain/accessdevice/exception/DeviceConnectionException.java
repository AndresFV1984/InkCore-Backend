package com.inkcore.domain.accessdevice.exception;

import com.inkcore.domain.shared.exception.DomainException;

public class DeviceConnectionException extends DomainException {

    public DeviceConnectionException(String message) {
        super("DEVICE_CONNECTION_FAILED", message);
    }

    public DeviceConnectionException(String message, Throwable cause) {
        super("DEVICE_CONNECTION_FAILED", message, cause);
    }
}