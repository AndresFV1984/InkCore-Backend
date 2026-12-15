package com.inkcore.infrastructure.out.persistence.printingrate.repository;

import com.inkcore.infrastructure.out.persistence.printingrate.entity.PrintingThousandRateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JpaPrintingThousandRateRepository extends JpaRepository<PrintingThousandRateEntity, String> {

    List<PrintingThousandRateEntity> findAllByCompanyIdOrderByNameAscUnitsFromAsc(String companyId);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM indicolors.production_order_print_entries e "
            + "WHERE e.printing_thousand_rate_id = :rateId OR e.pantone_printing_thousand_rate_id = :rateId)",
            nativeQuery = true)
    boolean isReferencedByPrintEntries(@Param("rateId") String rateId);
}
