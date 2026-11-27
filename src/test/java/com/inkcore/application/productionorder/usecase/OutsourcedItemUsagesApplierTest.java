package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.OutsourcedItemUsage;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.OutsourcedItemUsageRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutsourcedItemUsagesApplierTest {

    private MemoryRepo repo;
    private OutsourcedItemUsagesApplier applier;
    private ProductionOrder order;

    @BeforeEach
    void setUp() {
        repo = new MemoryRepo();
        applier = new OutsourcedItemUsagesApplier(
                repo,
                Clock.fixed(Instant.parse("2026-11-05T12:00:00Z"), ZoneOffset.UTC)
        );
        order = ProductionOrder.createNew(
                "company-1",
                "OP-1",
                "client-1",
                "Trabajo",
                null,
                LocalDate.of(2026, 11, 5),
                1000,
                null,
                null,
                "user-1",
                LocalDateTime.of(2026, 11, 5, 12, 0)
        );
    }

    @Test
    void nullInputDoesNotTouchRepository() {
        applier.applyPhase(order, "terminados", null);
        assertTrue(repo.rows.isEmpty());
        assertEquals(0, repo.replaceCalls);
    }

    @Test
    void emptyListClearsPhase() {
        repo.rows.add(sample("terminados", "p1", "t1"));
        applier.applyPhase(order, "terminados", List.of());
        assertTrue(repo.rows.isEmpty());
        assertEquals(1, repo.deleteCalls);
    }

    @Test
    void replacesPhaseAndComputesSellPrice() {
        applier.applyPhase(order, "acabados", List.of(
                new OutsourcedItemUsageInput(
                        "plate-1",
                        "finish-1",
                        "Frente · Barniz",
                        "supplier-1",
                        "Acabados XYZ",
                        new BigDecimal("100000"),
                        new BigDecimal("50"),
                        null
                ),
                new OutsourcedItemUsageInput(
                        "plate-1",
                        "finish-2",
                        "Frente · Troquel",
                        "supplier-1",
                        "Acabados XYZ",
                        new BigDecimal("50000"),
                        new BigDecimal("0"),
                        null
                )
        ));

        assertEquals(1, repo.replaceCalls);
        assertEquals(2, repo.rows.size());
        assertEquals(0, new BigDecimal("150000.00").compareTo(repo.rows.get(0).getSellPrice()));
        assertEquals(0, new BigDecimal("50000.00").compareTo(repo.rows.get(1).getSellPrice()));
        assertEquals("supplier-1", repo.rows.get(0).getSupplierId());
        assertEquals("supplier-1", repo.rows.get(1).getSupplierId());
    }

    @Test
    void rejectsDuplicateSlot() {
        assertThrows(ProductionOrderBusinessRuleException.class, () ->
                applier.applyPhase(order, "terminados", List.of(
                        new OutsourcedItemUsageInput(
                                "p1", "t1", null, "s1", null, BigDecimal.TEN, BigDecimal.ZERO, null),
                        new OutsourcedItemUsageInput(
                                "p1", "t1", null, "s2", null, BigDecimal.ONE, BigDecimal.ZERO, null)
                )));
    }

    @Test
    void rejectsMissingSupplier() {
        assertThrows(ProductionOrderBusinessRuleException.class, () ->
                applier.applyPhase(order, "terminados", List.of(
                        new OutsourcedItemUsageInput(
                                "p1", "t1", null, "  ", null, BigDecimal.TEN, BigDecimal.ZERO, null)
                )));
    }

    @Test
    void acceptsPlateOnlySlotInPreprensa() {
        applier.applyPhase(order, "preprensa", List.of(
                new OutsourcedItemUsageInput(
                        "plate-1",
                        "__plate__",
                        "70×100 · Frente",
                        "supplier-1",
                        "Terceros SA",
                        new BigDecimal("80000"),
                        new BigDecimal("20"),
                        null
                )
        ));

        assertEquals(1, repo.replaceCalls);
        assertEquals(1, repo.rows.size());
        assertEquals("preprensa", repo.rows.get(0).getPhase());
        assertEquals("__plate__", repo.rows.get(0).getCatalogItemId());
    }

    private OutsourcedItemUsage sample(String phase, String plateId, String catalogItemId) {
        return OutsourcedItemUsage.of(
                order.getCompanyId(),
                order.getProductionOrderId(),
                phase,
                plateId,
                catalogItemId,
                null,
                "supplier-1",
                "Proveedor",
                BigDecimal.TEN,
                BigDecimal.ZERO,
                null
        );
    }

    private static final class MemoryRepo implements OutsourcedItemUsageRepositoryPort {
        private final List<OutsourcedItemUsage> rows = new ArrayList<>();
        private int replaceCalls;
        private int deleteCalls;

        @Override
        public List<OutsourcedItemUsage> findByProductionOrderId(String companyId, String productionOrderId) {
            return List.copyOf(rows);
        }

        @Override
        public List<OutsourcedItemUsage> findByProductionOrderIdAndPhase(
                String companyId,
                String productionOrderId,
                String phase
        ) {
            return rows.stream().filter(row -> phase.equals(row.getPhase())).toList();
        }

        @Override
        public void deleteByProductionOrderIdAndPhase(String productionOrderId, String phase) {
            deleteCalls++;
            rows.removeIf(row -> phase.equals(row.getPhase()));
        }

        @Override
        public List<OutsourcedItemUsage> replacePhase(
                String productionOrderId,
                String phase,
                List<OutsourcedItemUsage> usages
        ) {
            replaceCalls++;
            rows.removeIf(row -> phase.equals(row.getPhase()));
            rows.addAll(usages);
            return usages;
        }
    }
}
