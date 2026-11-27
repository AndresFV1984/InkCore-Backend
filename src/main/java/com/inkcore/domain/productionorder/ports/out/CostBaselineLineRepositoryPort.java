package com.inkcore.domain.productionorder.ports.out;

import com.inkcore.domain.productionorder.model.CostBaselineLine;

import java.util.List;

public interface CostBaselineLineRepositoryPort {

    List<CostBaselineLine> findByProductionOrderId(String companyId, String productionOrderId);

    void replaceAllForOrder(String companyId, String productionOrderId, List<CostBaselineLine> lines);

    /** Inserta líneas nuevas sin borrar las existentes (p. ej. planchas agregadas tras congelar). */
    void appendAll(List<CostBaselineLine> lines);
}
