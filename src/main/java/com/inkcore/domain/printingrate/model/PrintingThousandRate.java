package com.inkcore.domain.printingrate.model;

import com.inkcore.domain.productionorder.model.FlipType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tramo de una tarifa por millar de Impresión ({@code indicolors.printing_thousand_rates}).
 *
 * <p>Los tramos de un mismo grupo ({@code rateGroupId}) se cobran acumulados: cada tramo cubre
 * [unitsFrom, unitsTo] hojas impresas y cobra {@code valuePerThousand} por cada 1.000. Puede haber varias
 * tarifas activas por combinación {@code inkType} + {@code flipType}; una por tipo de tinta es la preferida.
 */
public record PrintingThousandRate(
        String printingThousandRateId,
        String rateGroupId,
        String companyId,
        PrintingInkType inkType,
        FlipType flipType,
        String name,
        int unitsFrom,
        Integer unitsTo,
        BigDecimal valuePerThousand,
        boolean state,
        LocalDate creationDate,
        boolean preferred
) {
    public static final int THOUSAND = 1000;

    /** Tramo retirado de su grupo: queda inactivo y aparte (grupo propio) para conservar el historial. */
    public PrintingThousandRate detachedInactive(String newGroupId) {
        return new PrintingThousandRate(printingThousandRateId, newGroupId, companyId, inkType, flipType, name,
                unitsFrom, unitsTo, valuePerThousand, false, creationDate, false);
    }

    /** Inactiva también deja de ser preferida. */
    public PrintingThousandRate withState(boolean newState) {
        return new PrintingThousandRate(printingThousandRateId, rateGroupId, companyId, inkType, flipType, name,
                unitsFrom, unitsTo, valuePerThousand, newState, creationDate, newState && preferred);
    }

    public PrintingThousandRate withPreferred(boolean newPreferred) {
        return new PrintingThousandRate(printingThousandRateId, rateGroupId, companyId, inkType, flipType, name,
                unitsFrom, unitsTo, valuePerThousand, state, creationDate, newPreferred);
    }
}
