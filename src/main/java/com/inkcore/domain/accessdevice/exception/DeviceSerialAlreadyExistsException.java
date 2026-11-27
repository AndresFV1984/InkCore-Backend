package com.inkcore.domain.accessdevice.exception;

import com.inkcore.domain.shared.exception.DomainException;

public class DeviceSerialAlreadyExistsException extends DomainException {

    public DeviceSerialAlreadyExistsException(String serialNumber) {
        super("DEVICE_SERIAL_EXISTS", "Ya existe un terminal con serial " + serialNumber);
    }
}