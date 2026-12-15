package com.inkcore.infrastructure.out.persistence.postpressrate.repository;

import com.inkcore.infrastructure.out.persistence.postpressrate.entity.PostpressThousandRateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JpaPostpressThousandRateRepository extends JpaRepository<PostpressThousandRateEntity, String> {

    List<PostpressThousandRateEntity> findAllByCompanyIdOrderByNameAscUnitsFromAsc(String companyId);

    List<PostpressThousandRateEntity> findAllByCompanyIdAndPostpressTypeOrderByNameAscUnitsFromAsc(
            String companyId, String postpressType);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM indicolors.production_order_postpress_lines l "
            + "WHERE l.thousand_rate_id = :rateId)", nativeQuery = true)
    boolean isReferencedByPostpressLines(@Param("rateId") String rateId);
}
