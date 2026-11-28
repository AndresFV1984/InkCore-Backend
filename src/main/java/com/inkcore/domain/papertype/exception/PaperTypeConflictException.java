package com.inkcore.domain.papertype.exception;

import com.inkcore.domain.shared.exception.DomainException;

/** Conflicto con el catálogo de tipos de papel (HTTP 409). */
public class PaperTypeConflictException extends DomainException {

    public PaperTypeConflictException(String code, String message) {
        super(code, message);
    }

    public static PaperTypeConflictException duplicateName(String name) {
        return new PaperTypeConflictException(
                "PAPER_TYPE_NAME_CONFLICT",
                "Ya existe un tipo de papel con el nombre \"" + name + "\""
        );
    }

    public static PaperTypeConflictException inUse(String name, long papers) {
        return new PaperTypeConflictException(
                "PAPER_TYPE_IN_USE",
                "No se puede borrar el tipo \"" + name + "\": lo usan " + papers + " papel"
                        + (papers == 1 ? "" : "es") + ". Puede inactivarlo."
        );
    }
}
