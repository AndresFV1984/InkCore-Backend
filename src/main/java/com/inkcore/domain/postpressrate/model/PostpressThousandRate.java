package com.inkcore.domain.postpressrate.model;

import com.inkcore.domain.productionorder.model.PostpressType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tramo de una tarifa por millar de Terminados o Acabados ({@code indicolors.postpress_thousand_rates}).
 *
 * <p>Los tramos de un mismo grupo ({@code rateGroupId}) se cobran acumulados, igual que las Tarifas de corte:
 * cada tramo cubre [unitsFrom, unitsTo] tamaños buenos y cobra {@code valuePerThousand} por cada 1.000.
 * {@code catalogItemId} null = tarifa genérica (todos los terminados o todos los acabados).
 *
 * <p>Un ítem puede tener varias tarifas activas; {@code preferred} marca la que se usa por defecto en la OP
 * (una por ítem, o por las genéricas, en cada tipo). Una tarifa inactiva nunca es preferida.
 */
public record PostpressThousandRate(
        String postpressThousandRateId,
        String rateGroupId,
        String companyId,
        PostpressType postpressType,
        String catalogItemId,
        String name,
        int unitsFrom,
        Integer unitsTo,
        BigDecimal valuePerThousand,
        boolean state,
        LocalDate creationDate,
        boolean preferred
) {
    /** Unidades por millar. */
    public static final int THOUSAND = 1000;

    public boolean isGeneric() {
        return catalogItemId == null;
    }

    /** Tramo retirado de su grupo: queda inactivo y aparte (grupo propio) para conservar el historial. */
    public PostpressThousandRate detachedInactive(String newGroupId) {
        return new PostpressThousandRate(postpressThousandRateId, newGroupId, companyId, postpressType, catalogItemId,
                name, unitsFrom, unitsTo, valuePerThousand, false, creationDate, false);
    }

    public PostpressThousandRate withState(boolean newState) {
        return new PostpressThousandRate(postpressThousandRateId, rateGroupId, companyId, postpressType, catalogItemId,
                name, unitsFrom, unitsTo, valuePerThousand, newState, creationDate, newState && preferred);
    }

    public PostpressThousandRate withPreferred(boolean newPreferred) {
        return new PostpressThousandRate(postpressThousandRateId, rateGroupId, companyId, postpressType, catalogItemId,
                name, unitsFrom, unitsTo, valuePerThousand, state, creationDate, state && newPreferred);
    }
}
