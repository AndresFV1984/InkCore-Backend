package com.inkcore.domain.printingrate.service;

import com.inkcore.domain.printingrate.model.PrintingInkType;
import com.inkcore.domain.printingrate.model.PrintingThousandRate;
import com.inkcore.domain.productionorder.model.FlipType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * Cobro de Impresión por millar según la configuración (misma regla que el frontend,
 * {@code printingThousandCharge.ts}):
 *
 * <ol>
 *   <li>Tarifa: la activa del tipo (Pantone si la plancha lleva alguna tinta Pantone; si no, Color básico)
 *       y del volteo del registro.</li>
 *   <li>Millares = hojas impresas ÷ 1.000 (sin redondear); no se multiplica por colores.</li>
 *   <li>Tramos acumulados; el último (sin límite) cubre el resto. Total al peso; cobro mínimo = 1 millar del
 *       primer tramo.</li>
 * </ol>
 */
public final class PrintingThousandChargeCalculator {

    private static final int SCALE = 6;
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(PrintingThousandRate.THOUSAND);

    private PrintingThousandChargeCalculator() {
    }

    /**
     * @param firstRateId primer tramo de la tarifa usada (se guarda en el registro de la OP)
     * @param thousands   millares (2 decimales)
     * @param total       cobro final con el mínimo (al peso)
     */
    public record Charge(String firstRateId, String name, BigDecimal firstValuePerThousand, BigDecimal thousands,
                         BigDecimal total) {
    }

    /** Tramos activos de la combinación, ordenados por "desde". */
    public static List<PrintingThousandRate> activeFor(List<PrintingThousandRate> rates, PrintingInkType inkType,
                                                       FlipType flipType) {
        return rates.stream()
                .filter(r -> r.state() && r.inkType() == inkType && r.flipType() == flipType)
                .sorted(Comparator.comparingInt(PrintingThousandRate::unitsFrom))
                .toList();
    }

    /** Cobro con los tramos de una tarifa. Null si no hay tramos o no cubren la cantidad. */
    public static Charge charge(List<PrintingThousandRate> group, int units) {
        List<PrintingThousandRate> tiers = group.stream()
                .sorted(Comparator.comparingInt(PrintingThousandRate::unitsFrom))
                .toList();
        if (tiers.isEmpty()) {
            return null;
        }
        BigDecimal thousands = BigDecimal.valueOf(Math.max(0, units)).divide(THOUSAND, SCALE, RoundingMode.HALF_UP);
        BigDecimal remaining = thousands;
        BigDecimal raw = BigDecimal.ZERO;
        int expectedFrom = 1;
        for (PrintingThousandRate tier : tiers) {
            if (remaining.signum() <= 0) {
                break;
            }
            if (tier.unitsFrom() != expectedFrom) {
                return null;
            }
            boolean unlimited = tier.unitsTo() == null;
            BigDecimal take;
            if (unlimited) {
                take = remaining;
            } else {
                BigDecimal capacity = BigDecimal.valueOf(tier.unitsTo() - tier.unitsFrom() + 1)
                        .divide(THOUSAND, SCALE, RoundingMode.HALF_UP);
                take = remaining.min(capacity);
                expectedFrom = tier.unitsTo() + 1;
            }
            raw = raw.add(take.multiply(tier.valuePerThousand()));
            remaining = remaining.subtract(take);
            if (unlimited) {
                break;
            }
        }
        if (remaining.signum() > 0) {
            return null;
        }
        PrintingThousandRate first = tiers.get(0);
        BigDecimal minimum = first.valuePerThousand().setScale(0, RoundingMode.HALF_UP);
        BigDecimal total = raw.setScale(0, RoundingMode.HALF_UP);
        if (thousands.signum() == 0) {
            total = BigDecimal.ZERO;
        } else if (total.compareTo(minimum) < 0) {
            total = minimum;
        }
        return new Charge(first.printingThousandRateId(), first.name(), first.valuePerThousand(),
                thousands.setScale(2, RoundingMode.HALF_UP), total.setScale(2, RoundingMode.HALF_UP));
    }

    public static String missingMessage(PrintingInkType inkType, FlipType flipType) {
        return "No hay una tarifa por millar activa para " + inkLabel(inkType) + " " + flipLabel(flipType)
                + ". Regístrela en Tarifas por millar.";
    }

    public static String inkLabel(PrintingInkType inkType) {
        return inkType == PrintingInkType.PANTONE ? "Pantone" : "Color básico";
    }

    public static String flipLabel(FlipType flipType) {
        if (flipType == FlipType.GRIPPER_FLIP) {
            return "con volteo pinza";
        }
        if (flipType == FlipType.SQUARE_FLIP) {
            return "con volteo escuadra";
        }
        return "sin volteo";
    }
}
