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

    /** El tramo de pliegos se cruza con otro tramo activo del mismo grupo. */
    public static CutRateConflictException overlappingTier(String sheetsLabel, String otherName, String otherSheets) {
        return new CutRateConflictException(
                "CUT_RATE_TIER_OVERLAP",
                "Los pliegos " + sheetsLabel + " se cruzan con el tramo activo \"" + otherName + "\" (" + otherSheets + ")"
        );
    }

    /** Tipo de papel o unidad de empaque que no existe en su fuente (Tipos de papel / Precios papel). */
    public static CutRateConflictException invalidSource(String message) {
        return new CutRateConflictException("CUT_RATE_SOURCE_INVALID", message);
    }
}
