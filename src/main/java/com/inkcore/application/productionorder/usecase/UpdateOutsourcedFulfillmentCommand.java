package com.inkcore.application.productionorder.usecase;

import java.util.List;

/**
 * Comando del menú Tercerización: ciclo operativo por etapa, aislado del wizard OP.
 */
public record UpdateOutsourcedFulfillmentCommand(
        Long version,
        List<OutsourcedFulfillmentCycleCommand> stages
) {
}
