package com.inkcore.infrastructure.out.persistence.inkpreset.repository;

import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPressProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InkPressProfileJpaRepository extends JpaRepository<InkPressProfileEntity, String> {
    List<InkPressProfileEntity> findByCompanyIdOrderByNameAsc(String companyId);
    Optional<InkPressProfileEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<InkPressProfileEntity> findByCompanyIdAndMachineId(String companyId, String machineId);
}
