package com.inkcore.infrastructure.out.persistence.machine.mapper;

import com.inkcore.domain.machine.model.Machine;
import com.inkcore.domain.machine.model.MachineType;
import com.inkcore.domain.machine.model.PrintSheetLimits;
import com.inkcore.infrastructure.out.persistence.machine.entity.MachineEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MachinePersistenceMapperTest {

    private final MachinePersistenceMapper mapper = new MachinePersistenceMapper();

    private static Machine printing(PrintSheetLimits limits) {
        return Machine.createNew(
                "company-1", "GTO 52", MachineType.IMPRESION, null, null,
                new BigDecimal("100000"), new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1600"), 0, null, null, limits, false, true,
                LocalDate.of(2026, 11, 27), LocalDateTime.of(2026, 11, 27, 10, 0));
    }

    @Test
    void persistsAndReloadsPrintMargins() {
        Machine machine = printing(new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), null, null,
                new BigDecimal("10.5"), new BigDecimal("0"), new BigDecimal("5")));

        MachineEntity entity = mapper.toNewEntity(machine);
        assertEquals(new BigDecimal("10.50"), entity.getGripperMarginMm());
        assertEquals(new BigDecimal("0.00"), entity.getSideMarginMm());
        assertEquals(new BigDecimal("5.00"), entity.getTailMarginMm());

        PrintSheetLimits reloaded = mapper.toDomain(entity).getPrintSheetLimits();
        assertEquals(new BigDecimal("10.50"), reloaded.gripperMarginMm());
        assertEquals(new BigDecimal("0.00"), reloaded.sideMarginMm(), "0 se conserva como 0");
        assertEquals(new BigDecimal("5.00"), reloaded.tailMarginMm());
    }

    @Test
    void existingMachinesWithoutMarginsKeepNull() {
        MachineEntity entity = mapper.toNewEntity(printing(new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), null, null)));
        assertNull(entity.getGripperMarginMm());
        assertNull(entity.getSideMarginMm());
        assertNull(entity.getTailMarginMm());

        PrintSheetLimits reloaded = mapper.toDomain(entity).getPrintSheetLimits();
        assertNull(reloaded.gripperMarginMm(), "vacío = sin configurar, no 0");
        assertNull(reloaded.sideMarginMm());
        assertNull(reloaded.tailMarginMm());
    }
}
