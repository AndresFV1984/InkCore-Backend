package com.inkcore.domain.postpressrate.exception;

import com.inkcore.domain.shared.exception.DomainException;

/** Tarifa por millar de Terminados/Acabados inválida o en conflicto con otra (HTTP 409). */
public class PostpressThousandRateConflictException extends DomainException {

    public PostpressThousandRateConflictException(String code, String message) {
        super(code, message);
    }

    public static PostpressThousandRateConflictException invalid(String message) {
        return new PostpressThousandRateConflictException("POSTPRESS_THOUSAND_RATE_INVALID", message);
    }

    public static PostpressThousandRateConflictException duplicateName(String name) {
        return new PostpressThousandRateConflictException("POSTPRESS_THOUSAND_RATE_NAME_CONFLICT",
                "Ya existe otra tarifa por millar con el nombre \"" + name + "\"");
    }

    /** Ya hay otra tarifa activa para el mismo terminado/acabado (o genérica). */
    public static PostpressThousandRateConflictException duplicateGroup(String otherName) {
        return new PostpressThousandRateConflictException("POSTPRESS_THOUSAND_RATE_GROUP_CONFLICT",
                "Ya existe la tarifa activa \"" + otherName + "\" para este ítem. Edítela o inactívela antes de crear otra.");
    }
}
