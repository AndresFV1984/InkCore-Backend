package com.inkcore.infrastructure.out.persistence.productionorder.repository;

import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderActualCostLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JpaProductionOrderActualCostLineRepository
        extends JpaRepository<ProductionOrderActualCostLineEntity, String> {

    List<ProductionOrderActualCostLineEntity> findAllByCompanyIdAndProductionOrderIdOrderByCostDateDescCreatedAtDesc(
            String companyId,
            String productionOrderId
    );

    Optional<ProductionOrderActualCostLineEntity> findByCompanyIdAndProductionOrderIdAndProductionOrderActualCostLineId(
            String companyId,
            String productionOrderId,
            String productionOrderActualCostLineId
    );
}
