package com.inkcore.domain.productionorder.ports.out;

import com.inkcore.domain.productionorder.model.ActualCostLine;

import java.util.List;
import java.util.Optional;

public interface ActualCostLineRepositoryPort {

    List<ActualCostLine> findByProductionOrderId(String companyId, String productionOrderId);

    Optional<ActualCostLine> findById(String companyId, String productionOrderId, String lineId);

    ActualCostLine save(ActualCostLine line);

    ActualCostLine update(ActualCostLine line);

    void delete(String companyId, String productionOrderId, String lineId);
}
