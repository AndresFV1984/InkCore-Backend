package com.inkcore.infrastructure.out.persistence.cutrate.repository;

import com.inkcore.infrastructure.out.persistence.cutrate.entity.CutRateEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JpaCutRateRepository extends JpaRepository<CutRateEntity, String> {

    Page<CutRateEntity> findAllByCompanyId(String companyId, Pageable pageable);

    Page<CutRateEntity> findAllByCompanyIdAndState(String companyId, boolean state, Pageable pageable);

    List<CutRateEntity> findAllByCompanyIdOrderByMinSizesPerSheetAsc(String companyId);

    @Query("""
            SELECT CASE WHEN COUNT(c) > 0 THEN TRUE ELSE FALSE END
            FROM CutRateEntity c
            WHERE c.companyId = :companyId
              AND LOWER(TRIM(c.name)) = LOWER(TRIM(:name))
              AND c.cutRateId <> :excludeId
            """)
    boolean existsByCompanyIdAndNameIgnoreCaseExcluding(
            @Param("companyId") String companyId,
            @Param("name") String name,
            @Param("excludeId") String excludeId
    );
}
