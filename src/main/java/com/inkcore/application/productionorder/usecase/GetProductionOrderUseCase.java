package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.model.ProductionOrder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetProductionOrderUseCase {

    private final ProductionOrderSupport support;

    public GetProductionOrderUseCase(ProductionOrderSupport support) {
        this.support = support;
    }

    /**
     * Detalle completo (etapas de planta). Solo lectura: no sincroniza costeo ni
     * recalcula progreso. {@code quoted_price} se actualiza en los PUT de etapa / cobro
     * vía {@link ProductionOrderCostingCoordinator}; el GET debe ser rápido al abrir una OP.
     */
    @Transactional(readOnly = true)
    public ProductionOrder execute(String productionOrderId, Authentication authentication) {
        return support.requireOrder(productionOrderId, support.companyId(authentication));
    }
}
