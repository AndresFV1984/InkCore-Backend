package com.inkcore.infrastructure.out.persistence.productionorder.repository;

import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderOutsourcedItemUsageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JpaProductionOrderOutsourcedItemUsageRepository
        extends JpaRepository<ProductionOrderOutsourcedItemUsageEntity, String> {

    List<ProductionOrderOutsourcedItemUsageEntity>
    findAllByCompanyIdAndProductionOrderIdOrderByPhaseAscCreatedAtAsc(
            String companyId,
            String productionOrderId
    );

    List<ProductionOrderOutsourcedItemUsageEntity> findAllByCompanyIdAndProductionOrderIdAndPhase(
            String companyId,
            String productionOrderId,
            String phase
    );

    @Modifying
    @Query("""
            DELETE FROM ProductionOrderOutsourcedItemUsageEntity u
            WHERE u.productionOrderId = :productionOrderId
              AND u.phase = :phase
            """)
    void deleteByProductionOrderIdAndPhase(
            @Param("productionOrderId") String productionOrderId,
            @Param("phase") String phase
    );
}
