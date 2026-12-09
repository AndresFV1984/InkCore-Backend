package com.inkcore.domain.cutrate.service;

import com.inkcore.domain.cutrate.model.CutRate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Cobro del corte por tramos acumulados (Tarifas de corte).
 * <p>
 * Una sola función usada por el registro de Corte y por "Probar tarifa":
 * <ol>
 *   <li>Selección: tarifas activas del tipo de papel para ese empaque y tamaños por pliego; si no
 *       hay o no cubren los pliegos, las de "Todos los tipos" (con aviso). Nunca se mezclan. Papel
 *       sin tipo → "Todos" con advertencia.</li>
 *   <li>Empaques = pliegos ÷ unidad de empaque (sin redondear, como el cálculo actual).</li>
 *   <li>Cada tramo cubre hasta (pliegos hasta ÷ empaque) empaques acumulados y cobra
 *       min(capacidad, pendientes) × valor por empaque; el último (sin límite) cubre el resto.</li>
 *   <li>Total al peso. Cobro mínimo: el valor de 1 empaque del primer tramo.</li>
 * </ol>
 */
public final class CutChargeCalculator {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final int SCALE = 6;

    private CutChargeCalculator() {
    }

    /** Tramo cobrado. */
    public record TierCharge(
            String cutRateId,
            String name,
            int sheetsFrom,
            Integer sheetsTo,
            BigDecimal packages,
            BigDecimal valuePerPackage,
            BigDecimal subtotal
    ) {
    }

    /** Resultado del cobro. */
    public record CutCharge(
            boolean allTypes,
            String paperTypeId,
            int packageUnit,
            int sizesPerSheet,
            BigDecimal sheets,
            BigDecimal packages,
            List<TierCharge> tiers,
            BigDecimal total,
            boolean minimumApplied,
            List<String> warnings
    ) {
        /** Primer tramo cobrado (referencia de "tarifa usada"). */
        public TierCharge firstTier() {
            return tiers.isEmpty() ? null : tiers.get(0);
        }
    }

    /** Tramos elegidos (antes de cobrar). */
    public record Selection(boolean allTypes, List<CutRate> tiers, List<String> warnings) {
    }

    /** No hay tarifa que cubra el cobro. */
    public static final class MissingCutRateException extends RuntimeException {
        public MissingCutRateException(String message) {
            super(message);
        }
    }

    /**
     * Mensaje estándar cuando no hay tarifa.
     *
     * @param paperTypeLabel nombre del tipo de papel, o null si el papel no tiene tipo
     */
    public static String missingMessage(String paperTypeLabel, int packageUnit, int sizesPerSheet, BigDecimal sheets) {
        String type = paperTypeLabel == null || paperTypeLabel.isBlank() ? "Todos los tipos" : paperTypeLabel;
        return "No hay tarifa de corte activa para " + type + ", empaque de " + packageUnit + ", "
                + sizesPerSheet + " tamaños por pliego y " + formatSheets(sheets)
                + " pliegos. Regístrala en Catálogos > Papel > Tarifas de corte antes de guardar.";
    }

    public static Selection select(List<CutRate> rates, String paperTypeId, int packageUnit, int sizesPerSheet) {
        List<CutRate> candidates = (rates == null ? List.<CutRate>of() : rates).stream()
                .filter(Objects::nonNull)
                .filter(CutRate::isState)
                .filter(rate -> rate.getPackageUnit() != null && rate.getPackageUnit() == packageUnit)
                .filter(rate -> rate.covers(sizesPerSheet))
                .toList();
        List<String> warnings = new ArrayList<>();
        String typeId = paperTypeId == null || paperTypeId.isBlank() ? null : paperTypeId.trim();
        if (typeId != null) {
            List<CutRate> specific = candidates.stream().filter(r -> typeId.equals(r.getPaperTypeId())).toList();
            if (!specific.isEmpty()) {
                return new Selection(false, sortTiers(specific), warnings);
            }
        } else {
            warnings.add("El papel no tiene tipo asignado; se aplicó la tarifa de \"Todos los tipos\".");
        }
        List<CutRate> general = candidates.stream().filter(r -> r.getPaperTypeId() == null).toList();
        return new Selection(true, sortTiers(general), warnings);
    }

    /**
     * Cobro del corte. Lanza {@link MissingCutRateException} si no hay tramos o no cubren los pliegos.
     *
     * @param paperTypeLabel solo para el mensaje de error (nombre del tipo)
     */
    public static CutCharge calculate(
            List<CutRate> rates,
            String paperTypeId,
            String paperTypeLabel,
            int packageUnit,
            int sizesPerSheet,
            BigDecimal sheets
    ) {
        if (packageUnit <= 0) {
            throw new IllegalArgumentException("La unidad de empaque debe ser mayor que 0");
        }
        BigDecimal sheetCount = sheets == null || sheets.signum() < 0 ? BigDecimal.ZERO : sheets;
        Selection selection = select(rates, paperTypeId, packageUnit, sizesPerSheet);
        String missing = missingMessage(selection.allTypes() ? null : paperTypeLabel, packageUnit, sizesPerSheet, sheetCount);
        if (selection.tiers().isEmpty()) {
            throw new MissingCutRateException(missing);
        }
        try {
            return charge(selection, packageUnit, sizesPerSheet, sheetCount, missing);
        } catch (MissingCutRateException ex) {
            // La tarifa del tipo no cubre esos pliegos: se usa la de "Todos los tipos" (mismo empaque y
            // despiece) si la cubre. Nunca se mezclan tramos de las dos.
            if (selection.allTypes()) {
                throw ex;
            }
            List<CutRate> general = sortTiers(candidates(rates, packageUnit, sizesPerSheet).stream()
                    .filter(r -> r.getPaperTypeId() == null)
                    .toList());
            if (general.isEmpty()) {
                throw ex;
            }
            List<String> warnings = new ArrayList<>(selection.warnings());
            warnings.add(fallbackWarning(paperTypeLabel, packageUnit, sheetCount));
            try {
                return charge(new Selection(true, general, warnings), packageUnit, sizesPerSheet, sheetCount, missing);
            } catch (MissingCutRateException ignored) {
                throw ex;
            }
        }
    }

    /**
     * Cobro con una tarifa elegida a mano: los tramos de su grupo (mismo tipo, empaque y despiece).
     * Lanza {@link MissingCutRateException} si los tramos no cubren los pliegos.
     */
    public static CutCharge calculateGroup(
            List<CutRate> groupTiers,
            String paperTypeLabel,
            int packageUnit,
            int sizesPerSheet,
            BigDecimal sheets
    ) {
        if (packageUnit <= 0) {
            throw new IllegalArgumentException("La unidad de empaque debe ser mayor que 0");
        }
        BigDecimal sheetCount = sheets == null || sheets.signum() < 0 ? BigDecimal.ZERO : sheets;
        List<CutRate> tiers = sortTiers(groupTiers == null ? List.of() : groupTiers);
        boolean allTypes = tiers.isEmpty() || tiers.get(0).getPaperTypeId() == null;
        String missing = missingMessage(allTypes ? null : paperTypeLabel, packageUnit, sizesPerSheet, sheetCount);
        if (tiers.isEmpty()) {
            throw new MissingCutRateException(missing);
        }
        return charge(new Selection(allTypes, tiers, new ArrayList<>()), packageUnit, sizesPerSheet, sheetCount, missing);
    }

    /** Aviso cuando la tarifa del tipo no cubre los pliegos y se aplicó la de "Todos los tipos". */
    public static String fallbackWarning(String paperTypeLabel, int packageUnit, BigDecimal sheets) {
        String type = paperTypeLabel == null || paperTypeLabel.isBlank() ? "del tipo de papel" : "de " + paperTypeLabel;
        return "La tarifa " + type + " (empaque de " + packageUnit + ") no cubre " + formatSheets(sheets)
                + " pliegos; se aplicó la tarifa de \"Todos los tipos\".";
    }

    private static List<CutRate> candidates(List<CutRate> rates, int packageUnit, int sizesPerSheet) {
        return (rates == null ? List.<CutRate>of() : rates).stream()
                .filter(Objects::nonNull)
                .filter(CutRate::isState)
                .filter(rate -> rate.getPackageUnit() != null && rate.getPackageUnit() == packageUnit)
                .filter(rate -> rate.covers(sizesPerSheet))
                .toList();
    }

    private static CutCharge charge(
            Selection selection,
            int packageUnit,
            int sizesPerSheet,
            BigDecimal sheetCount,
            String missing
    ) {
        BigDecimal unit = BigDecimal.valueOf(packageUnit);
        BigDecimal packages = sheetCount.divide(unit, SCALE, RoundingMode.HALF_UP);
        List<TierCharge> charged = new ArrayList<>();
        BigDecimal remaining = packages;
        BigDecimal raw = BigDecimal.ZERO;
        int expectedFrom = 1;
        boolean unlimited = false;
        for (CutRate tier : selection.tiers()) {
            if (remaining.signum() <= 0) {
                break;
            }
            if (tier.getSheetsFrom() != expectedFrom) {
                // Hueco o cruce entre tramos: los pliegos de ese punto no tienen tarifa.
                throw new MissingCutRateException(missing);
            }
            BigDecimal take;
            if (tier.getSheetsTo() == null) {
                take = remaining;
                unlimited = true;
            } else {
                BigDecimal capacity = BigDecimal.valueOf(tier.getSheetsTo() - tier.getSheetsFrom() + 1L)
                        .divide(unit, SCALE, RoundingMode.HALF_UP);
                take = remaining.min(capacity);
                expectedFrom = tier.getSheetsTo() + 1;
            }
            BigDecimal subtotal = take.multiply(tier.getCutValue());
            raw = raw.add(subtotal);
            remaining = remaining.subtract(take);
            charged.add(new TierCharge(
                    tier.getCutRateId(),
                    tier.getName(),
                    tier.getSheetsFrom(),
                    tier.getSheetsTo(),
                    take.stripTrailingZeros(),
                    tier.getCutValue(),
                    subtotal.setScale(2, RoundingMode.HALF_UP)
            ));
            if (unlimited) {
                break;
            }
        }
        if (remaining.signum() > 0) {
            throw new MissingCutRateException(missing);
        }

        List<String> warnings = new ArrayList<>(selection.warnings());
        BigDecimal total = raw.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
        boolean minimumApplied = false;
        BigDecimal minimum = selection.tiers().get(0).getCutValue();
        if (packages.signum() > 0 && total.compareTo(minimum) < 0) {
            total = minimum.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
            minimumApplied = true;
            warnings.add("Se aplicó el cobro mínimo: 1 empaque del primer tramo.");
        }
        if (packages.signum() == 0) {
            total = ZERO;
        }
        return new CutCharge(
                selection.allTypes(),
                selection.allTypes() ? null : selection.tiers().get(0).getPaperTypeId(),
                packageUnit,
                sizesPerSheet,
                sheetCount,
                packages.stripTrailingZeros(),
                List.copyOf(charged),
                total,
                minimumApplied,
                List.copyOf(warnings)
        );
    }

    /**
     * Continuidad de los tramos activos por grupo (tipo o "Todos", empaque y rango de tamaños):
     * empezar en 1, ser contiguos, no cruzarse y terminar con un tramo sin "hasta".
     *
     * @return problemas por grupo (clave legible → lista de mensajes); vacío si todo está completo
     */
    public static Map<String, List<String>> validateGroups(List<CutRate> rates, java.util.function.Function<String, String> typeName) {
        Map<String, List<CutRate>> groups = new LinkedHashMap<>();
        for (CutRate rate : rates == null ? List.<CutRate>of() : rates) {
            if (rate == null || !rate.isState() || rate.getPackageUnit() == null) {
                continue;
            }
            String key = groupLabel(rate, typeName);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(rate);
        }
        Map<String, List<String>> problems = new LinkedHashMap<>();
        groups.forEach((key, list) -> {
            List<String> issues = continuityIssues(sortTiers(list));
            if (!issues.isEmpty()) {
                problems.put(key, issues);
            }
        });
        return problems;
    }

    /** Problemas de continuidad de un grupo ya ordenado por "pliegos desde". */
    public static List<String> continuityIssues(List<CutRate> sorted) {
        List<String> issues = new ArrayList<>();
        if (sorted.isEmpty()) {
            return issues;
        }
        if (sorted.get(0).getSheetsFrom() != 1) {
            issues.add("Falta el tramo desde 1 pliego (el primero empieza en " + sorted.get(0).getSheetsFrom() + ").");
        }
        for (int i = 1; i < sorted.size(); i++) {
            CutRate prev = sorted.get(i - 1);
            CutRate next = sorted.get(i);
            if (prev.getSheetsTo() == null) {
                issues.add("El tramo \"" + prev.getName() + "\" no tiene límite y se cruza con \"" + next.getName() + "\".");
                continue;
            }
            int expected = prev.getSheetsTo() + 1;
            if (next.getSheetsFrom() > expected) {
                issues.add("Faltan los pliegos " + expected + " a " + (next.getSheetsFrom() - 1)
                        + " entre \"" + prev.getName() + "\" y \"" + next.getName() + "\".");
            } else if (next.getSheetsFrom() < expected) {
                issues.add("Los tramos \"" + prev.getName() + "\" y \"" + next.getName() + "\" se cruzan.");
            }
        }
        if (sorted.get(sorted.size() - 1).getSheetsTo() != null) {
            issues.add("Falta un último tramo sin \"Pliegos hasta\" (después de "
                    + sorted.get(sorted.size() - 1).getSheetsTo() + " pliegos).");
        }
        return issues;
    }

    public static String groupLabel(CutRate rate, java.util.function.Function<String, String> typeName) {
        String type = rate.getPaperTypeId() == null
                ? "Todos los tipos"
                : Optional.ofNullable(typeName == null ? null : typeName.apply(rate.getPaperTypeId())).orElse("Tipo sin nombre");
        return type + " · empaque " + rate.getPackageUnit() + " · " + rate.rangeLabel() + " tamaños por pliego";
    }

    private static List<CutRate> sortTiers(List<CutRate> list) {
        return list.stream().sorted(Comparator.comparingInt(CutRate::getSheetsFrom)).toList();
    }

    private static String formatSheets(BigDecimal sheets) {
        return sheets == null ? "0" : sheets.stripTrailingZeros().toPlainString();
    }
}
