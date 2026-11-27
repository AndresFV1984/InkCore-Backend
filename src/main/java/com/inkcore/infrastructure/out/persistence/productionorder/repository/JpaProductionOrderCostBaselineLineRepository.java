package com.inkcore.infrastructure.out.persistence.productionorder.repository;

import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderCostBaselineLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JpaProductionOrderCostBaselineLineRepository
        extends JpaRepository<ProductionOrderCostBaselineLineEntity, String> {

    List<ProductionOrderCostBaselineLineEntity> findAllByCompanyIdAndProductionOrderIdOrderByPhaseAscSupplyNameAsc(
            String companyId,
            String productionOrderId
    );

    void deleteAllByCompanyIdAndProductionOrderId(String companyId, String productionOrderId);
}
