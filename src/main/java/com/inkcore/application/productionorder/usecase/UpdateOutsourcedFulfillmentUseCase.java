package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Flujo independiente del menú Tercerización.
 * Persiste solo el ciclo operativo (envío / retorno / recepción / estado)
 * sin tocar cobro, slots ni pasos del wizard de Producción.
 */
@Service
public class UpdateOutsourcedFulfillmentUseCase {

    private final ProductionOrderSupport support;
    private final OutsourcedStagesApplier outsourcedStagesApplier;

    public UpdateOutsourcedFulfillmentUseCase(
            ProductionOrderSupport support,
            OutsourcedStagesApplier outsourcedStagesApplier
    ) {
        this.support = support;
        this.outsourcedStagesApplier = outsourcedStagesApplier;
    }

    @Transactional
    public ProductionOrder execute(
            String productionOrderId,
            UpdateOutsourcedFulfillmentCommand command,
            Authentication authentication
    ) {
        if (command == null) {
            throw new ProductionOrderBusinessRuleException(
                    "Regla de negocio incumplida",
                    List.of("body de tercerización requerido")
            );
        }
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        support.assertVersion(order, command.version());

        outsourcedStagesApplier.applyFulfillmentCycles(order, command.stages());

        order.setUpdatedAt(support.now());
        order.setUpdatedBy(userId);
        return support.repository().save(order);
    }
}
