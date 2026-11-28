package com.inkcore.domain.machine.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MachineTest {

    @Test
    void createNewValidatesInputsAndLeavesCostPerHourToTheDatabase() {
        Machine machine = Machine.createNew(
                "company-1",
                "Offset",
                MachineType.IMPRESION,
                null,
                null,
                new BigDecimal("100000"),
                new BigDecimal("10"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("5"),
                new BigDecimal("1600"),
                15,
                null,
                null,
                PrintSheetLimits.NONE,
                true,
                true,
                LocalDate.of(2026, 9, 24),
                LocalDateTime.of(2026, 9, 24, 10, 0)
        );
        assertEquals(MachineType.IMPRESION, machine.getMachineType());
        assertNull(machine.getCostPerHour());
        assertEquals(15, machine.getSetupMinutes());
        assertNull(machine.getInkZones());
        assertNull(machine.getUsableWidthMm());
        assertTrue(machine.isPreferred());
    }

    @Test
    void createNewRequiresCpcGeometryForPreajuste() {
        Machine machine = Machine.createNew(
                "company-1",
                "GTO VP 52",
                MachineType.IMPRESION_PREAJUSTE,
                "Heidelberg",
                "GTO VP 52",
                new BigDecimal("100000"),
                new BigDecimal("10"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("1600"),
                0,
                16,
                new BigDecimal("520"),
                PrintSheetLimits.NONE,
                true,
                true,
                LocalDate.of(2026, 9, 24),
                LocalDateTime.of(2026, 9, 24, 10, 0)
        );
        assertEquals(16, machine.getInkZones());
        assertEquals(new BigDecimal("520.000"), machine.getUsableWidthMm());
    }

    @Test
    void rejectsPreajusteWithoutInkZones() {
        assertThrows(IllegalArgumentException.class, () -> Machine.createNew(
                "company-1",
                "GTO",
                MachineType.IMPRESION_PREAJUSTE,
                null,
                null,
                new BigDecimal("100000"),
                new BigDecimal("10"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("1600"),
                0,
                null,
                new BigDecimal("520"),
                PrintSheetLimits.NONE,
                false,
                true,
                LocalDate.of(2026, 9, 24),
                LocalDateTime.of(2026, 9, 24, 10, 0)
        ));
    }

    @Test
    void rejectsNonPositiveUsefulLife() {
        assertThrows(IllegalArgumentException.class, () -> Machine.createNew(
                "company-1",
                "Offset",
                MachineType.IMPRESION,
                null,
                null,
                new BigDecimal("100000"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("1600"),
                0,
                null,
                null,
                PrintSheetLimits.NONE,
                false,
                true,
                LocalDate.of(2026, 9, 24),
                LocalDateTime.of(2026, 9, 24, 10, 0)
        ));
    }

    @Test
    void rejectsNegativeSetupMinutes() {
        assertThrows(IllegalArgumentException.class, () -> Machine.createNew(
                "company-1",
                "Offset",
                MachineType.IMPRESION,
                null,
                null,
                new BigDecimal("100000"),
                new BigDecimal("10"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("1600"),
                -1,
                null,
                null,
                PrintSheetLimits.NONE,
                false,
                true,
                LocalDate.of(2026, 9, 24),
                LocalDateTime.of(2026, 9, 24, 10, 0)
        ));
    }

    @Test
    void nullSetupMinutesDefaultsToZero() {
        Machine machine = Machine.createNew(
                "company-1",
                "Offset",
                MachineType.IMPRESION,
                null,
                null,
                new BigDecimal("100000"),
                new BigDecimal("10"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("1600"),
                null,
                null,
                null,
                PrintSheetLimits.NONE,
                false,
                true,
                LocalDate.of(2026, 9, 24),
                LocalDateTime.of(2026, 9, 24, 10, 0)
        );
        assertEquals(0, machine.getSetupMinutes());
        assertFalse(machine.isPreferred());
    }

    private static Machine create(MachineType type, PrintSheetLimits limits) {
        return Machine.createNew(
                "company-1",
                "Maquina " + type.getApiValue(),
                type,
                null,
                null,
                new BigDecimal("100000"),
                new BigDecimal("10"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("1600"),
                0,
                type == MachineType.IMPRESION_PREAJUSTE ? 16 : null,
                type == MachineType.IMPRESION_PREAJUSTE ? new BigDecimal("520") : null,
                limits,
                false,
                true,
                LocalDate.of(2026, 9, 24),
                LocalDateTime.of(2026, 9, 24, 10, 0)
        );
    }

    @Test
    void existingMachinesWithoutSheetLimitsKeepWorking() {
        Machine machine = create(MachineType.IMPRESION, PrintSheetLimits.NONE);
        assertTrue(machine.getPrintSheetLimits().isEmpty());
        assertTrue(machine.getPrintSheetLimits().violations(new BigDecimal("99"), new BigDecimal("99")).isEmpty());
        assertTrue(create(MachineType.IMPRESION, null).getPrintSheetLimits().isEmpty());
    }

    @Test
    void printingMachinesKeepSheetLimits() {
        for (MachineType type : new MachineType[]{MachineType.IMPRESION, MachineType.IMPRESION_PREAJUSTE}) {
            Machine machine = create(type, new PrintSheetLimits(
                    new BigDecimal("520"), new BigDecimal("360"), new BigDecimal("210"), new BigDecimal("148")));
            PrintSheetLimits limits = machine.getPrintSheetLimits();
            assertEquals(new BigDecimal("520.00"), limits.maxWidthMm());
            assertEquals(new BigDecimal("360.00"), limits.maxHeightMm());
            assertEquals(new BigDecimal("210.00"), limits.minWidthMm());
            assertEquals(new BigDecimal("148.00"), limits.minHeightMm());
        }
    }

    @Test
    void minimumIsOptional() {
        Machine machine = create(MachineType.IMPRESION, new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), null, null));
        assertTrue(machine.getPrintSheetLimits().hasMax());
        assertFalse(machine.getPrintSheetLimits().hasMin());
    }

    @Test
    void nonPrintingMachinesDiscardSheetLimits() {
        Machine machine = create(MachineType.CORTE_PAPEL, new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), null, null));
        assertTrue(machine.getPrintSheetLimits().isEmpty());
    }

    @Test
    void rejectsInvalidSheetLimitsOnCreateAndUpdate() {
        assertThrows(IllegalArgumentException.class, () -> create(MachineType.IMPRESION, new PrintSheetLimits(
                new BigDecimal("520"), null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> create(MachineType.IMPRESION, new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), new BigDecimal("600"), new BigDecimal("200"))));

        Machine machine = create(MachineType.IMPRESION, PrintSheetLimits.NONE);
        assertThrows(IllegalArgumentException.class, () -> machine.update(
                "Offset", MachineType.IMPRESION, null, null,
                new BigDecimal("100000"), new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1600"), 0, null, null,
                new PrintSheetLimits(BigDecimal.ZERO, new BigDecimal("360"), null, null),
                false, true, LocalDateTime.of(2026, 9, 25, 10, 0)));
    }

    @Test
    void updateReplacesSheetLimitsAndCanClearThem() {
        Machine machine = create(MachineType.IMPRESION, new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), new BigDecimal("210"), new BigDecimal("148")));
        Machine updated = machine.update(
                machine.getName(), MachineType.IMPRESION, null, null,
                new BigDecimal("100000"), new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1600"), 0, null, null,
                new PrintSheetLimits(new BigDecimal("700"), new BigDecimal("500"), null, null),
                false, true, LocalDateTime.of(2026, 9, 25, 10, 0));
        assertEquals(new BigDecimal("700.00"), updated.getPrintSheetLimits().maxWidthMm());
        assertFalse(updated.getPrintSheetLimits().hasMin());

        Machine cleared = updated.update(
                updated.getName(), MachineType.IMPRESION, null, null,
                new BigDecimal("100000"), new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1600"), 0, null, null,
                PrintSheetLimits.NONE,
                false, true, LocalDateTime.of(2026, 9, 26, 10, 0));
        assertTrue(cleared.getPrintSheetLimits().isEmpty());
    }

    @Test
    void changingToNonPrintingTypeDropsSheetLimits() {
        Machine machine = create(MachineType.IMPRESION, new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), null, null));
        Machine updated = machine.update(
                machine.getName(), MachineType.ACABADOS, null, null,
                new BigDecimal("100000"), new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1600"), 0, null, null,
                machine.getPrintSheetLimits(),
                false, true, LocalDateTime.of(2026, 9, 25, 10, 0));
        assertTrue(updated.getPrintSheetLimits().isEmpty());
    }

    @Test
    void printingMachinesKeepMarginsAndOthersDiscardThem() {
        PrintSheetLimits withMargins = new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), null, null,
                new BigDecimal("10"), new BigDecimal("4"), new BigDecimal("5"));
        PrintSheetLimits kept = create(MachineType.IMPRESION, withMargins).getPrintSheetLimits();
        assertEquals(new BigDecimal("10.00"), kept.gripperMarginMm());
        assertEquals(new BigDecimal("4.00"), kept.sideMarginMm());
        assertEquals(new BigDecimal("5.00"), kept.tailMarginMm());

        PrintSheetLimits dropped = create(MachineType.CORTE_PAPEL, withMargins).getPrintSheetLimits();
        assertEquals(null, dropped.gripperMarginMm());
        assertEquals(null, dropped.sideMarginMm());
        assertEquals(null, dropped.tailMarginMm());
    }

    @Test
    void rejectsMarginsThatDoNotFitTheMaxSheet() {
        assertThrows(IllegalArgumentException.class, () -> create(MachineType.IMPRESION, new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), null, null,
                new BigDecimal("200"), null, new BigDecimal("160"))));
    }
}
