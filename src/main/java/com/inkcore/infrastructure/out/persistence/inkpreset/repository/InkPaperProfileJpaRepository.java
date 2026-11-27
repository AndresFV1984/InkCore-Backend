package com.inkcore.infrastructure.out.persistence.inkpreset.repository;

import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPaperProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InkPaperProfileJpaRepository extends JpaRepository<InkPaperProfileEntity, String> {
    List<InkPaperProfileEntity> findByCompanyIdOrderByPaperAsc(String companyId);
    List<InkPaperProfileEntity> findByCompanyIdAndInkPressProfileId(String companyId, String pressId);
    Optional<InkPaperProfileEntity> findByIdAndCompanyId(String id, String companyId);
}
