package com.inkcore.infrastructure.out.persistence.papertype.repository;

import com.inkcore.infrastructure.out.persistence.papertype.entity.PaperTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JpaPaperTypeRepository extends JpaRepository<PaperTypeEntity, String> {

    List<PaperTypeEntity> findAllByCompanyIdOrderByNameAsc(String companyId);

    @Query("""
            SELECT CASE WHEN COUNT(t) > 0 THEN TRUE ELSE FALSE END
            FROM PaperTypeEntity t
            WHERE t.companyId = :companyId
              AND LOWER(TRIM(t.name)) = LOWER(TRIM(:name))
              AND t.paperTypeId <> :excludeId
            """)
    boolean existsByCompanyIdAndNameIgnoreCaseExcluding(
            @Param("companyId") String companyId,
            @Param("name") String name,
            @Param("excludeId") String excludeId
    );

    @Query("SELECT COUNT(p) FROM PaperEntity p WHERE p.paperTypeId = :paperTypeId")
    long countPapersUsing(@Param("paperTypeId") String paperTypeId);
}
