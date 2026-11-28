package com.inkcore.domain.machine.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrintSheetLimitsTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void emptyLimitsAreValidAndNeverReportViolations() {
        PrintSheetLimits limits = PrintSheetLimits.of(null, null, null, null);
        assertTrue(limits.isEmpty());
        assertTrue(limits.violations(bd("500"), bd("500")).isEmpty());
    }

    @Test
    void rejectsNonPositiveValues() {
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(bd("0"), bd("360"), null, null));
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(bd("520"), bd("-1"), null, null));
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(null, null, bd("0"), bd("100")));
    }

    @Test
    void widthAndHeightOfEachLimitComeTogether() {
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(bd("520"), null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(null, bd("360"), null, null));
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(bd("520"), bd("360"), bd("210"), null));
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(null, null, null, bd("148")));
    }

    @Test
    void minimumCannotExceedMaximumComparingShortWithShortAndLongWithLong() {
        // mínima 400×300 vs máxima 520×360: lado menor 300 ≤ 360 y lado mayor 400 ≤ 520 → válida.
        PrintSheetLimits.of(bd("520"), bd("360"), bd("400"), bd("300"));
        // Orientación invertida también es válida (se comparan lados, no ejes).
        PrintSheetLimits.of(bd("520"), bd("360"), bd("300"), bd("400"));
        // Lado mayor de la mínima (600) supera el de la máxima (520).
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(bd("520"), bd("360"), bd("600"), bd("200")));
        // Lado menor de la mínima (400) supera el de la máxima (360).
        assertThrows(IllegalArgumentException.class,
                () -> PrintSheetLimits.of(bd("520"), bd("360"), bd("500"), bd("400")));
    }

    @Test
    void sheetWithinMaximumPassesRegardlessOfOrientation() {
        PrintSheetLimits limits = PrintSheetLimits.of(bd("520"), bd("360"), null, null);
        // 50 × 35 cm = 500 × 350 mm
        assertTrue(limits.violations(bd("50"), bd("35")).isEmpty());
        // Girada: 35 × 50 cm
        assertTrue(limits.violations(bd("35"), bd("50")).isEmpty());
        // Exactamente el máximo
        assertTrue(limits.violations(bd("52"), bd("36")).isEmpty());
    }

    @Test
    void sheetOverMaximumReportsSizeAndLimit() {
        PrintSheetLimits limits = PrintSheetLimits.of(bd("520"), bd("360"), null, null);
        var violations = limits.violations(bd("70"), bd("100"));
        assertEquals(1, violations.size());
        assertTrue(violations.get(0).contains("700 × 1000 mm"), violations.get(0));
        assertTrue(violations.get(0).contains("supera la hoja máxima de 520 × 360 mm"), violations.get(0));
    }

    @Test
    void oneSideOverMaximumIsEnough() {
        PrintSheetLimits limits = PrintSheetLimits.of(bd("520"), bd("360"), null, null);
        // 37 cm = 370 mm > lado menor 360
        assertEquals(1, limits.violations(bd("37"), bd("40")).size());
    }

    @Test
    void sheetUnderMinimumReportsSizeAndLimit() {
        PrintSheetLimits limits = PrintSheetLimits.of(null, null, bd("210"), bd("148"));
        var violations = limits.violations(bd("10"), bd("10"));
        assertEquals(1, violations.size());
        assertTrue(violations.get(0).contains("100 × 100 mm"), violations.get(0));
        assertTrue(violations.get(0).contains("menor que la hoja mínima de 210 × 148 mm"), violations.get(0));
    }

    @Test
    void validatesOnlyConfiguredLimits() {
        PrintSheetLimits onlyMax = PrintSheetLimits.of(bd("520"), bd("360"), null, null);
        assertTrue(onlyMax.violations(bd("1"), bd("1")).isEmpty(), "sin mínima no se valida mínimo");
        PrintSheetLimits onlyMin = PrintSheetLimits.of(null, null, bd("210"), bd("148"));
        assertTrue(onlyMin.violations(bd("500"), bd("500")).isEmpty(), "sin máxima no se valida máximo");
    }

    @Test
    void missingSheetSizeIsNotValidated() {
        PrintSheetLimits limits = PrintSheetLimits.of(bd("520"), bd("360"), null, null);
        assertTrue(limits.violations(null, bd("10")).isEmpty());
        assertTrue(limits.violations(bd("10"), null).isEmpty());
        assertFalse(limits.isEmpty());
    }

    @Test
    void decimalCentimetersConvertToMillimeters() {
        PrintSheetLimits limits = PrintSheetLimits.of(bd("520"), bd("360"), null, null);
        // 35.99 cm = 359.9 mm ≤ 360
        assertTrue(limits.violations(bd("35.99"), bd("50")).isEmpty());
        // 36.01 cm = 360.1 mm > 360
        assertEquals(1, limits.violations(bd("36.01"), bd("50")).size());
    }

    private static PrintSheetLimits withMargins(String gripper, String side, String tail) {
        return PrintSheetLimits.of(bd("520"), bd("360"), null, null,
                gripper == null ? null : bd(gripper),
                side == null ? null : bd(side),
                tail == null ? null : bd(tail));
    }

    @Test
    void marginsAreOptionalAndNullIsDifferentFromZero() {
        PrintSheetLimits empty = withMargins(null, null, null);
        assertEquals(null, empty.gripperMarginMm());
        assertEquals(null, empty.sideMarginMm());
        assertEquals(null, empty.tailMarginMm());

        PrintSheetLimits zeros = withMargins("0", "0", "0");
        assertEquals(bd("0.00"), zeros.gripperMarginMm());
        assertEquals(bd("0.00"), zeros.sideMarginMm());
        assertEquals(bd("0.00"), zeros.tailMarginMm());
    }

    @Test
    void marginsAcceptDecimalsAndAreNormalized() {
        PrintSheetLimits limits = withMargins("10.5", "4.25", "5");
        assertEquals(bd("10.50"), limits.gripperMarginMm());
        assertEquals(bd("4.25"), limits.sideMarginMm());
        assertEquals(bd("5.00"), limits.tailMarginMm());
    }

    @Test
    void rejectsNegativeMargins() {
        assertThrows(IllegalArgumentException.class, () -> withMargins("-1", null, null));
        assertThrows(IllegalArgumentException.class, () -> withMargins(null, "-0.5", null));
        assertThrows(IllegalArgumentException.class, () -> withMargins(null, null, "-2"));
    }

    @Test
    void gripperPlusTailMustBeLessThanShortSideOfMaxSheet() {
        // Lado menor de 520 × 360 = 360
        withMargins("300", null, "59.99");
        IllegalArgumentException equal = assertThrows(IllegalArgumentException.class,
                () -> withMargins("300", null, "60"));
        assertTrue(equal.getMessage().contains("lado menor"), equal.getMessage());
        // Vacío cuenta como 0
        assertThrows(IllegalArgumentException.class, () -> withMargins("360", null, null));
        assertThrows(IllegalArgumentException.class, () -> withMargins(null, null, "360"));
    }

    @Test
    void twiceSideMarginMustBeLessThanLongSideOfMaxSheet() {
        // Lado mayor de 520 × 360 = 520 → lateral < 260
        withMargins(null, "259.99", null);
        IllegalArgumentException equal = assertThrows(IllegalArgumentException.class,
                () -> withMargins(null, "260", null));
        assertTrue(equal.getMessage().contains("lado mayor"), equal.getMessage());
    }

    @Test
    void withoutMaxSheetMarginsAreOnlyCheckedForNegatives() {
        PrintSheetLimits limits = PrintSheetLimits.of(null, null, null, null, bd("900"), bd("900"), bd("900"));
        assertEquals(bd("900.00"), limits.gripperMarginMm());
        assertTrue(limits.isEmpty(), "los márgenes no son límites de hoja");
    }

    @Test
    void marginsDoNotChangeSheetSizeValidation() {
        PrintSheetLimits limits = withMargins("10", "4", "5");
        assertTrue(limits.violations(bd("35"), bd("50")).isEmpty());
        assertEquals(1, limits.violations(bd("70"), bd("100")).size());
    }
}
