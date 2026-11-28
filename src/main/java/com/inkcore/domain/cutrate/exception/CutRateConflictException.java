package com.inkcore.domain.cutrate.exception;

import com.inkcore.domain.shared.exception.DomainException;

/** Conflicto con otra tarifa de corte: nombre repetido o rango activo cruzado (HTTP 409). */
public class CutRateConflictException extends DomainException {

    public CutRateConflictException(String code, String message) {
        super(code, message);
    }

    public static CutRateConflictException duplicateName(String name) {
        return new CutRateConflictException(
                "CUT_RATE_NAME_CONFLICT",
                "Ya existe una tarifa de corte con el nombre \"" + name + "\""
        );
    }

    public static CutRateConflictException overlappingRange(String rangeLabel, String otherName, String otherRange) {
        return new CutRateConflictException(
                "CUT_RATE_RANGE_OVERLAP",
                "El rango " + rangeLabel + " se cruza con la tarifa activa \"" + otherName + "\" (" + otherRange + ")"
        );
    }
}
