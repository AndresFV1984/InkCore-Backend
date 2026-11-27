package com.inkcore.infrastructure.out.persistence.productionorder.adapter;

import com.inkcore.domain.productionorder.model.ActualCostLine;
import com.inkcore.domain.productionorder.ports.out.ActualCostLineRepositoryPort;
import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderActualCostLineEntity;
import com.inkcore.infrastructure.out.persistence.productionorder.repository.JpaProductionOrderActualCostLineRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class ActualCostLinePersistenceAdapter implements ActualCostLineRepositoryPort {

    private final JpaProductionOrderActualCostLineRepository repository;

    public ActualCostLinePersistenceAdapter(JpaProductionOrderActualCostLineRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActualCostLine> findByProductionOrderId(String companyId, String productionOrderId) {
        return repository
                .findAllByCompanyIdAndProductionOrderIdOrderByCostDateDescCreatedAtDesc(companyId, productionOrderId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ActualCostLine> findById(String companyId, String productionOrderId, String lineId) {
        return repository
                .findByCompanyIdAndProductionOrderIdAndProductionOrderActualCostLineId(
                        companyId, productionOrderId, lineId)
                .map(this::toDomain);
    }

    @Override
    @Transactional
    public ActualCostLine save(ActualCostLine line) {
        ProductionOrderActualCostLineEntity entity = toEntity(line);
        entity.markNew();
        return toDomain(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public ActualCostLine update(ActualCostLine line) {
        ProductionOrderActualCostLineEntity entity = repository
                .findByCompanyIdAndProductionOrderIdAndProductionOrderActualCostLineId(
                        line.getCompanyId(),
                        line.getProductionOrderId(),
                        line.getProductionOrderActualCostLineId()
                )
                .orElseThrow(() -> new IllegalArgumentException("Línea de costo real no encontrada"));
        copy(line, entity);
        return toDomain(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public void delete(String companyId, String productionOrderId, String lineId) {
        ProductionOrderActualCostLineEntity entity = repository
                .findByCompanyIdAndProductionOrderIdAndProductionOrderActualCostLineId(
                        companyId, productionOrderId, lineId)
                .orElseThrow(() -> new IllegalArgumentException("Línea de costo real no encontrada"));
        repository.delete(entity);
        repository.flush();
    }

    private ActualCostLine toDomain(ProductionOrderActualCostLineEntity entity) {
        ActualCostLine line = new ActualCostLine();
        line.setProductionOrderActualCostLineId(entity.getProductionOrderActualCostLineId());
        line.setCompanyId(entity.getCompanyId());
        line.setProductionOrderId(entity.getProductionOrderId());
        line.setPhase(entity.getPhase());
        line.setBaselineLineId(entity.getBaselineLineId());
        line.setSupplyName(entity.getSupplyName());
        line.setQuantity(entity.getQuantity());
        line.setUnitCost(entity.getUnitCost());
        line.setTotalCost(entity.getTotalCost());
        line.setSupplierId(entity.getSupplierId());
        line.setSupplierName(entity.getSupplierName());
        line.setCostDate(entity.getCostDate());
        line.setNotes(entity.getNotes());
        line.setCreatedBy(entity.getCreatedBy());
        line.setCreatedAt(entity.getCreatedAt());
        line.setUpdatedAt(entity.getUpdatedAt());
        if (line.getTotalCost() == null) {
            line.recalculateTotal();
        }
        return line;
    }

    private ProductionOrderActualCostLineEntity toEntity(ActualCostLine line) {
        ProductionOrderActualCostLineEntity entity = new ProductionOrderActualCostLineEntity();
        entity.setProductionOrderActualCostLineId(line.getProductionOrderActualCostLineId());
        copy(line, entity);
        return entity;
    }

    private void copy(ActualCostLine line, ProductionOrderActualCostLineEntity entity) {
        entity.setCompanyId(line.getCompanyId());
        entity.setProductionOrderId(line.getProductionOrderId());
        entity.setPhase(line.getPhase());
        entity.setBaselineLineId(blankToNull(line.getBaselineLineId()));
        entity.setSupplyName(line.getSupplyName());
        entity.setQuantity(line.getQuantity());
        entity.setUnitCost(line.getUnitCost());
        entity.setSupplierId(blankToNull(line.getSupplierId()));
        entity.setSupplierName(blankToNull(line.getSupplierName()));
        entity.setCostDate(line.getCostDate());
        entity.setNotes(blankToNull(line.getNotes()));
        entity.setCreatedBy(line.getCreatedBy());
        entity.setCreatedAt(line.getCreatedAt());
        entity.setUpdatedAt(line.getUpdatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
