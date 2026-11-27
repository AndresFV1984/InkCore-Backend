package com.inkcore.infrastructure.out.persistence.productionorder.adapter;

import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderCostBaselineLineEntity;
import com.inkcore.infrastructure.out.persistence.productionorder.repository.JpaProductionOrderCostBaselineLineRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Component
public class CostBaselineLinePersistenceAdapter implements CostBaselineLineRepositoryPort {

    private final JpaProductionOrderCostBaselineLineRepository repository;

    public CostBaselineLinePersistenceAdapter(JpaProductionOrderCostBaselineLineRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CostBaselineLine> findByProductionOrderId(String companyId, String productionOrderId) {
        return repository
                .findAllByCompanyIdAndProductionOrderIdOrderByPhaseAscSupplyNameAsc(companyId, productionOrderId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void replaceAllForOrder(String companyId, String productionOrderId, List<CostBaselineLine> lines) {
        repository.deleteAllByCompanyIdAndProductionOrderId(companyId, productionOrderId);
        repository.flush();
        appendAll(lines);
    }

    @Override
    @Transactional
    public void appendAll(List<CostBaselineLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        List<ProductionOrderCostBaselineLineEntity> entities = new ArrayList<>();
        for (CostBaselineLine line : lines) {
            ProductionOrderCostBaselineLineEntity entity = toEntity(line);
            entity.markNew();
            entities.add(entity);
        }
        repository.saveAll(entities);
    }

    private CostBaselineLine toDomain(ProductionOrderCostBaselineLineEntity entity) {
        CostBaselineLine line = new CostBaselineLine();
        line.setProductionOrderCostBaselineLineId(entity.getProductionOrderCostBaselineLineId());
        line.setCompanyId(entity.getCompanyId());
        line.setProductionOrderId(entity.getProductionOrderId());
        line.setPhase(entity.getPhase());
        line.setLineKind(entity.getLineKind());
        line.setSourceRefId(entity.getSourceRefId());
        line.setSupplyName(entity.getSupplyName());
        line.setQuantity(entity.getQuantity());
        line.setUnitCost(entity.getUnitCost());
        line.setTotalCost(entity.getTotalCost());
        line.setFrozenAt(entity.getFrozenAt());
        return line;
    }

    private ProductionOrderCostBaselineLineEntity toEntity(CostBaselineLine line) {
        ProductionOrderCostBaselineLineEntity entity = new ProductionOrderCostBaselineLineEntity();
        entity.setProductionOrderCostBaselineLineId(line.getProductionOrderCostBaselineLineId());
        entity.setCompanyId(line.getCompanyId());
        entity.setProductionOrderId(line.getProductionOrderId());
        entity.setPhase(line.getPhase());
        entity.setLineKind(line.getLineKind());
        entity.setSourceRefId(line.getSourceRefId());
        entity.setSupplyName(line.getSupplyName());
        entity.setQuantity(line.getQuantity());
        entity.setUnitCost(line.getUnitCost());
        entity.setTotalCost(line.getTotalCost());
        entity.setFrozenAt(line.getFrozenAt());
        return entity;
    }
}
