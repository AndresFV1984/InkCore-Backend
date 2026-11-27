package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.OutsourcedItemUsage;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.OutsourcedItemUsageRepositoryPort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Persistencia de tercerización por slot (plancha o plancha × ítem), análoga a
 * {@link ProductionOrderCostingCoordinator} con machineUsages.
 * null = no tocar; lista (también vacía) = replace de la fase.
 * <p>En preprensa/corte/impresión el slot es por plancha ({@code catalogItemId = __plate__}).
 * En terminados/acabados es plancha × ítem de catálogo.
 */
@Component
public class OutsourcedItemUsagesApplier {

    private static final Set<String> ALLOWED_PHASES = Set.of(
            ProductionOrderCostingCoordinator.PHASE_PREPRESS,
            ProductionOrderCostingCoordinator.PHASE_CUTTING,
            ProductionOrderCostingCoordinator.PHASE_PRINTING,
            ProductionOrderCostingCoordinator.PHASE_FINISHED,
            ProductionOrderCostingCoordinator.PHASE_FINISHING
    );

    private final OutsourcedItemUsageRepositoryPort repository;
    private final Clock clock;

    public OutsourcedItemUsagesApplier(OutsourcedItemUsageRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public void applyPhase(ProductionOrder order, String phase, List<OutsourcedItemUsageInput> inputs) {
        if (inputs == null) {
            return;
        }
        if (!ALLOWED_PHASES.contains(phase)) {
            throw new ProductionOrderBusinessRuleException(
                    "outsourcedItemUsages phase inválida: use preprensa|corte-papel|impresion|terminados|acabados"
            );
        }
        if (inputs.isEmpty()) {
            repository.deleteByProductionOrderIdAndPhase(order.getProductionOrderId(), phase);
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Set<String> seen = new HashSet<>();
        List<OutsourcedItemUsage> usages = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            OutsourcedItemUsageInput input = inputs.get(i);
            if (input == null) {
                throw new ProductionOrderBusinessRuleException(
                        "outsourcedItemUsages[" + i + "]: fila nula"
                );
            }
            String plateId = blankToNull(input.plateId());
            String catalogItemId = blankToNull(input.catalogItemId());
            String supplierId = blankToNull(input.supplierId());
            if (plateId == null || catalogItemId == null) {
                throw new ProductionOrderBusinessRuleException(
                        "outsourcedItemUsages[" + i + "]: plateId y catalogItemId son obligatorios"
                );
            }
            if (supplierId == null) {
                throw new ProductionOrderBusinessRuleException(
                        "outsourcedItemUsages[" + i + "].supplierId: obligatorio"
                );
            }
            String slotKey = plateId + '\u0001' + catalogItemId;
            if (!seen.add(slotKey)) {
                throw new ProductionOrderBusinessRuleException(
                        "outsourcedItemUsages[" + i + "]: el slot (plancha × ítem) está repetido"
                );
            }
            if (input.vendorCost() != null && input.vendorCost().signum() < 0) {
                throw new ProductionOrderBusinessRuleException(
                        "outsourcedItemUsages[" + i + "].vendorCost no puede ser negativo"
                );
            }
            if (input.markupPercent() != null && input.markupPercent().signum() < 0) {
                throw new ProductionOrderBusinessRuleException(
                        "outsourcedItemUsages[" + i + "].markupPercent no puede ser negativo"
                );
            }
            OutsourcedItemUsage usage = OutsourcedItemUsage.of(
                    order.getCompanyId(),
                    order.getProductionOrderId(),
                    phase,
                    plateId,
                    catalogItemId,
                    input.catalogItemNameSnapshot(),
                    supplierId,
                    input.supplierName(),
                    nullToZero(input.vendorCost()),
                    nullToZero(input.markupPercent()),
                    input.sellPrice()
            );
            usage.setCreatedAt(now);
            usage.setUpdatedAt(now);
            usages.add(usage);
        }
        repository.replacePhase(order.getProductionOrderId(), phase, usages);
    }

    private static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
