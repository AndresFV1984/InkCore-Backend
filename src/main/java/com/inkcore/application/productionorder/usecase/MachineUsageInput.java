package com.inkcore.application.productionorder.usecase;

import java.math.BigDecimal;

public record MachineUsageInput(
        String machineId,
        Integer estimatedSetupMinutes,
        Integer estimatedRunMinutes,
        /** Plancha / corteRowKey (terminados y acabados). */
        String plateId,
        /** Id de catálogo del terminado u operación de acabado. */
        String catalogItemId,
        /** Nombre del ítem al cotizar (opcional). */
        String catalogItemNameSnapshot,
        /** Merma esperada (%) del slot (terminados/acabados). */
        BigDecimal plannedWastePercentage
) {
    public MachineUsageInput(String machineId, Integer estimatedSetupMinutes, Integer estimatedRunMinutes) {
        this(machineId, estimatedSetupMinutes, estimatedRunMinutes, null, null, null, null);
    }

    public MachineUsageInput(
            String machineId,
            Integer estimatedSetupMinutes,
            Integer estimatedRunMinutes,
            String plateId,
            String catalogItemId,
            String catalogItemNameSnapshot
    ) {
        this(machineId, estimatedSetupMinutes, estimatedRunMinutes, plateId, catalogItemId, catalogItemNameSnapshot, null);
    }
}
