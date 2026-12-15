package com.inkcore.domain.postpressrate.service;

import com.inkcore.domain.postpressrate.model.PostpressThousandRate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Cobro por millar de un terminado o acabado, por tramos acumulados (misma regla que el frontend,
 * {@code postpressThousandCharge.ts}, y que Tarifas de corte):
 *
 * <ol>
 *   <li>Selección: tarifas activas del ítem (la preferida primero, luego por nombre); si ninguna cubre la
 *       cantidad, las genéricas (con aviso). Cada tarifa es un grupo de tramos; nunca se mezclan.</li>
 *   <li>Millares = tamaños buenos ÷ 1.000 (sin redondear).</li>
 *   <li>Cada tramo cubre (unidades del tramo ÷ 1.000) millares y cobra min(capacidad, pendientes) × valor por
 *       millar; el último (sin límite) cubre el resto.</li>
 *   <li>Total al peso. Cobro mínimo: el valor de 1 millar del primer tramo.</li>
 * </ol>
 */
public final class PostpressThousandChargeCalculator {

    private static final int SCALE = 6;
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(PostpressThousandRate.THOUSAND);

    private PostpressThousandChargeCalculator() {
    }

    public record TierCharge(String rateId, String name, int unitsFrom, Integer unitsTo,
                             BigDecimal thousands, BigDecimal valuePerThousand, BigDecimal subtotal) {
    }

    /**
     * @param total          cobro final (con mínimo)
     * @param calculated     cobro de los tramos antes del mínimo (al peso)
     * @param minimum        valor de 1 millar del primer tramo
     * @param firstRateId    primer tramo del grupo usado (se guarda en la línea de la OP)
     */
    public record Charge(boolean generic, String firstRateId, BigDecimal thousands, List<TierCharge> tiers,
                         BigDecimal calculated, BigDecimal minimum, BigDecimal total, boolean minimumApplied,
                         List<String> warnings) {
    }

    public static class MissingThousandRateException extends RuntimeException {
        public MissingThousandRateException(String message) {
            super(message);
        }
    }

    public static Charge calculate(List<PostpressThousandRate> rates, String catalogItemId, String itemName, int units) {
        List<PostpressThousandRate> active = rates.stream().filter(PostpressThousandRate::state).toList();
        List<List<PostpressThousandRate>> specific = catalogItemId == null ? List.of() : groups(active.stream()
                .filter(r -> catalogItemId.equals(r.catalogItemId())).toList());
        List<List<PostpressThousandRate>> generic = groups(active.stream().filter(PostpressThousandRate::isGeneric).toList());
        String missing = missingMessage(itemName, units);
        for (List<PostpressThousandRate> group : specific) {
            Charge charge = charge(group, false, units, List.of());
            if (charge != null) {
                return charge;
            }
        }
        List<String> warnings = specific.isEmpty()
                ? List.of()
                : List.of("La tarifa de " + label(itemName) + " no cubre " + format(units)
                + " unidades; se aplicó la tarifa genérica.");
        for (List<PostpressThousandRate> group : generic) {
            Charge charge = charge(group, true, units, warnings);
            if (charge != null) {
                return charge;
            }
        }
        throw new MissingThousandRateException(missing);
    }

    /** Tramos agrupados por tarifa: la preferida primero, luego por nombre. */
    static List<List<PostpressThousandRate>> groups(List<PostpressThousandRate> rates) {
        java.util.Map<String, List<PostpressThousandRate>> byGroup = new java.util.LinkedHashMap<>();
        for (PostpressThousandRate rate : rates) {
            byGroup.computeIfAbsent(rate.rateGroupId(), k -> new ArrayList<>()).add(rate);
        }
        return byGroup.values().stream()
                .sorted(Comparator.<List<PostpressThousandRate>, Boolean>comparing(g -> !g.get(0).preferred())
                        .thenComparing(g -> g.get(0).name().toLowerCase(java.util.Locale.ROOT)))
                .toList();
    }

    /** Cobro con un grupo de tramos ya elegido (ordenados por "desde"). Null si los tramos no cubren. */
    public static Charge charge(List<PostpressThousandRate> group, boolean generic, int units, List<String> baseWarnings) {
        List<PostpressThousandRate> tiers = sorted(group);
        if (tiers.isEmpty()) {
            return null;
        }
        BigDecimal thousands = BigDecimal.valueOf(Math.max(0, units)).divide(THOUSAND, SCALE, RoundingMode.HALF_UP);
        BigDecimal remaining = thousands;
        BigDecimal raw = BigDecimal.ZERO;
        int expectedFrom = 1;
        List<TierCharge> charged = new ArrayList<>();
        for (PostpressThousandRate tier : tiers) {
            if (remaining.signum() <= 0) {
                break;
            }
            if (tier.unitsFrom() != expectedFrom) {
                return null;
            }
            BigDecimal take;
            boolean unlimited = tier.unitsTo() == null;
            if (unlimited) {
                take = remaining;
            } else {
                BigDecimal capacity = BigDecimal.valueOf(tier.unitsTo() - tier.unitsFrom() + 1)
                        .divide(THOUSAND, SCALE, RoundingMode.HALF_UP);
                take = remaining.min(capacity);
                expectedFrom = tier.unitsTo() + 1;
            }
            BigDecimal subtotal = take.multiply(tier.valuePerThousand());
            raw = raw.add(subtotal);
            remaining = remaining.subtract(take);
            charged.add(new TierCharge(tier.postpressThousandRateId(), tier.name(), tier.unitsFrom(), tier.unitsTo(),
                    take, tier.valuePerThousand(), subtotal.setScale(2, RoundingMode.HALF_UP)));
            if (unlimited) {
                break;
            }
        }
        if (remaining.signum() > 0) {
            return null;
        }
        List<String> warnings = new ArrayList<>(baseWarnings);
        BigDecimal minimum = tiers.get(0).valuePerThousand().setScale(0, RoundingMode.HALF_UP);
        BigDecimal calculated = raw.setScale(0, RoundingMode.HALF_UP);
        BigDecimal total = calculated;
        boolean minimumApplied = false;
        if (thousands.signum() == 0) {
            total = BigDecimal.ZERO;
        } else if (total.compareTo(minimum) < 0) {
            total = minimum;
            minimumApplied = true;
            warnings.add("Se aplicó el cobro mínimo: 1 millar del primer tramo.");
        }
        return new Charge(generic, tiers.get(0).postpressThousandRateId(), thousands, charged, calculated, minimum,
                total, minimumApplied, warnings);
    }

    public static String missingMessage(String itemName, int units) {
        return "No hay tarifa por millar activa para " + label(itemName) + " ni genérica que cubra " + format(units)
                + " unidades. Regístrela en Catálogos > Tarifas por millar (Terminados y Acabados).";
    }

    private static List<PostpressThousandRate> sorted(List<PostpressThousandRate> list) {
        return list.stream().sorted(Comparator.comparingInt(PostpressThousandRate::unitsFrom)).toList();
    }

    private static String label(String itemName) {
        return itemName == null || itemName.isBlank() ? "este ítem" : "«" + itemName.trim() + "»";
    }

    private static String format(int value) {
        return String.format(java.util.Locale.forLanguageTag("es-CO"), "%,d", value);
    }

    /** Tramos activos de un ítem (o genéricos si catalogItemId es null), ordenados. */
    public static List<PostpressThousandRate> activeFor(List<PostpressThousandRate> rates, String catalogItemId) {
        return sorted(rates.stream()
                .filter(r -> r.state() && Objects.equals(r.catalogItemId(), catalogItemId))
                .toList());
    }
}
