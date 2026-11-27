package com.inkcore.infrastructure.out.persistence.productionorder.adapter;

import com.inkcore.domain.productionorder.model.OutsourcedItemUsage;
import com.inkcore.domain.productionorder.ports.out.OutsourcedItemUsageRepositoryPort;
import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderOutsourcedItemUsageEntity;
import com.inkcore.infrastructure.out.persistence.productionorder.repository.JpaProductionOrderOutsourcedItemUsageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OutsourcedItemUsagePersistenceAdapter implements OutsourcedItemUsageRepositoryPort {

    private final JpaProductionOrderOutsourcedItemUsageRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    public OutsourcedItemUsagePersistenceAdapter(JpaProductionOrderOutsourcedItemUsageRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutsourcedItemUsage> findByProductionOrderId(String companyId, String productionOrderId) {
        return repository
                .findAllByCompanyIdAndProductionOrderIdOrderByPhaseAscCreatedAtAsc(companyId, productionOrderId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutsourcedItemUsage> findByProductionOrderIdAndPhase(
            String companyId,
            String productionOrderId,
            String phase
    ) {
        return repository
                .findAllByCompanyIdAndProductionOrderIdAndPhase(companyId, productionOrderId, phase)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void deleteByProductionOrderIdAndPhase(String productionOrderId, String phase) {
        repository.deleteByProductionOrderIdAndPhase(productionOrderId, phase);
        entityManager.flush();
    }

    @Override
    @Transactional
    public List<OutsourcedItemUsage> replacePhase(
            String productionOrderId,
            String phase,
            List<OutsourcedItemUsage> usages
    ) {
        String companyId = usages.isEmpty() ? null : usages.get(0).getCompanyId();
        List<ProductionOrderOutsourcedItemUsageEntity> previous = companyId == null
                ? List.of()
                : repository.findAllByCompanyIdAndProductionOrderIdAndPhase(companyId, productionOrderId, phase);
        Map<String, ProductionOrderOutsourcedItemUsageEntity> bySlot = new LinkedHashMap<>();
        for (ProductionOrderOutsourcedItemUsageEntity entity : previous) {
            bySlot.put(slotKey(entity.getPlateId(), entity.getCatalogItemId()), entity);
        }
        repository.deleteByProductionOrderIdAndPhase(productionOrderId, phase);
        entityManager.flush();

        List<OutsourcedItemUsage> saved = new ArrayList<>();
        for (OutsourcedItemUsage usage : usages) {
            ProductionOrderOutsourcedItemUsageEntity prior = bySlot.get(
                    slotKey(usage.getPlateId(), usage.getCatalogItemId())
            );
            if (prior != null && usage.getCreatedAt() == null) {
                usage.setCreatedAt(prior.getCreatedAt());
            }
            ProductionOrderOutsourcedItemUsageEntity entity = toNewEntity(usage);
            ProductionOrderOutsourcedItemUsageEntity stored = repository.save(entity);
            entityManager.flush();
            saved.add(toDomain(stored));
        }
        return saved;
    }

    private static String slotKey(String plateId, String catalogItemId) {
        return (plateId == null ? "" : plateId.trim()) + '\u0001'
                + (catalogItemId == null ? "" : catalogItemId.trim());
    }

    private ProductionOrderOutsourcedItemUsageEntity toNewEntity(OutsourcedItemUsage usage) {
        ProductionOrderOutsourcedItemUsageEntity entity = new ProductionOrderOutsourcedItemUsageEntity();
        entity.setProductionOrderOutsourcedItemUsageId(usage.getOutsourcedItemUsageId());
        entity.setCompanyId(usage.getCompanyId());
        entity.setProductionOrderId(usage.getProductionOrderId());
        entity.setPhase(usage.getPhase());
        entity.setPlateId(usage.getPlateId());
        entity.setCatalogItemId(usage.getCatalogItemId());
        entity.setCatalogItemNameSnapshot(blankToNull(usage.getCatalogItemNameSnapshot()));
        entity.setSupplierId(usage.getSupplierId());
        entity.setSupplierName(blankToNull(usage.getSupplierName()));
        entity.setVendorCost(usage.getVendorCost());
        entity.setMarkupPercent(usage.getMarkupPercent());
        entity.setSellPrice(usage.getSellPrice());
        entity.setCreatedAt(usage.getCreatedAt());
        entity.setUpdatedAt(usage.getUpdatedAt());
        return entity;
    }

    private OutsourcedItemUsage toDomain(ProductionOrderOutsourcedItemUsageEntity entity) {
        OutsourcedItemUsage usage = new OutsourcedItemUsage();
        usage.setOutsourcedItemUsageId(entity.getProductionOrderOutsourcedItemUsageId());
        usage.setCompanyId(entity.getCompanyId());
        usage.setProductionOrderId(entity.getProductionOrderId());
        usage.setPhase(entity.getPhase());
        usage.setPlateId(entity.getPlateId());
        usage.setCatalogItemId(entity.getCatalogItemId());
        usage.setCatalogItemNameSnapshot(entity.getCatalogItemNameSnapshot());
        usage.setSupplierId(entity.getSupplierId());
        usage.setSupplierName(entity.getSupplierName());
        usage.setVendorCost(entity.getVendorCost());
        usage.setMarkupPercent(entity.getMarkupPercent());
        usage.setSellPrice(entity.getSellPrice());
        usage.setCreatedAt(entity.getCreatedAt());
        usage.setUpdatedAt(entity.getUpdatedAt());
        return usage;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
