package com.inkcore.domain.accessdevice.exception;

import com.inkcore.domain.shared.exception.DomainException;

public class InvalidWebhookTokenException extends DomainException {

    public InvalidWebhookTokenException() {
        super("INVALID_WEBHOOK_TOKEN", "Token de webhook inválido o dispositivo inactivo");
    }
}