package com.inkcore.domain.productionorder.ports.out;

import com.inkcore.domain.productionorder.model.OutsourcedItemUsage;

import java.util.List;

public interface OutsourcedItemUsageRepositoryPort {

    List<OutsourcedItemUsage> findByProductionOrderId(String companyId, String productionOrderId);

    List<OutsourcedItemUsage> findByProductionOrderIdAndPhase(
            String companyId,
            String productionOrderId,
            String phase
    );

    void deleteByProductionOrderIdAndPhase(String productionOrderId, String phase);

    List<OutsourcedItemUsage> replacePhase(
            String productionOrderId,
            String phase,
            List<OutsourcedItemUsage> usages
    );
}
