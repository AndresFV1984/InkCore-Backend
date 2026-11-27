package com.inkcore.infrastructure.out.persistence.inkpreset.repository;

import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPresetJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InkPresetJobJpaRepository extends JpaRepository<InkPresetJobEntity, String> {
    List<InkPresetJobEntity> findByCompanyIdOrderByCreatedAtDesc(String companyId);
    Optional<InkPresetJobEntity> findByIdAndCompanyId(String id, String companyId);
    List<InkPresetJobEntity> findByCompanyIdAndJobNameContainingIgnoreCaseOrderByCreatedAtDesc(
            String companyId, String q
    );
    List<InkPresetJobEntity> findByCompanyIdAndProductionOrderIdOrderByCreatedAtDesc(
            String companyId, String productionOrderId
    );
    long countByCompanyIdAndProductionOrderId(String companyId, String productionOrderId);
}
