package com.inkcore.domain.printingrate.exception;

import com.inkcore.domain.shared.exception.DomainException;

/** Tarifa por millar de Impresión inválida o en conflicto con otra (HTTP 409). */
public class PrintingThousandRateConflictException extends DomainException {

    public PrintingThousandRateConflictException(String code, String message) {
        super(code, message);
    }

    public static PrintingThousandRateConflictException invalid(String message) {
        return new PrintingThousandRateConflictException("PRINTING_THOUSAND_RATE_INVALID", message);
    }

    public static PrintingThousandRateConflictException duplicateName(String name) {
        return new PrintingThousandRateConflictException("PRINTING_THOUSAND_RATE_NAME_CONFLICT",
                "Ya existe otra tarifa por millar con el nombre \"" + name + "\"");
    }

    /** Ya hay otra tarifa activa con el mismo tipo y volteo. */
    public static PrintingThousandRateConflictException duplicateGroup(String otherName) {
        return new PrintingThousandRateConflictException("PRINTING_THOUSAND_RATE_GROUP_CONFLICT",
                "Ya existe la tarifa activa \"" + otherName + "\" con el mismo tipo y volteo. "
                        + "Edítela o inactívela antes de activar otra.");
    }
}
