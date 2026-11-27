package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.machine.model.Machine;
import com.inkcore.domain.machine.model.MachineType;
import com.inkcore.domain.machine.model.PrintSheetLimits;
import com.inkcore.domain.machine.ports.out.MachineRepositoryPort;
import com.inkcore.domain.productionorder.model.CostSummary;
import com.inkcore.domain.productionorder.model.MachineUsage;
import com.inkcore.domain.productionorder.model.OutsourcedItemUsage;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProfitabilityRow;
import com.inkcore.domain.productionorder.model.WasteRecord;
import com.inkcore.domain.productionorder.ports.out.CostSummaryRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.MachineUsageRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.OutsourcedItemUsageRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.WasteRecordRepositoryPort;
import com.inkcore.domain.wastesettings.model.CompanyWasteSettings;
import com.inkcore.domain.wastesettings.ports.out.CompanyWasteSettingsRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MachineUsageSlotWasteTest {

    private MemoryUsages usages;
    private MemoryWaste waste;
    private ProductionOrderCostingCoordinator coordinator;
    private ProductionOrder order;

    @BeforeEach
    void setUp() {
        usages = new MemoryUsages();
        waste = new MemoryWaste();
        coordinator = new ProductionOrderCostingCoordinator(
                new MemoryMachines(),
                usages,
                new MemoryOutsourcedItemUsages(),
                waste,
                new MemorySettings(),
                new MemoryCostSummary(),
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
    void persistsPlannedWastePercentagePerSlotAndAveragesForPhaseWaste() {
        coordinator.afterPhase(
                order,
                "terminados",
                List.of(
                        new MachineUsageInput(
                                "machine-terminados-1",
                                10,
                                20,
                                "plate-1",
                                "finish-1",
                                "Frente · Barniz",
                                new BigDecimal("2.00")
                        ),
                        new MachineUsageInput(
                                "machine-terminados-1",
                                5,
                                15,
                                "plate-1",
                                "finish-2",
                                "Frente · Troquel",
                                new BigDecimal("4.00")
                        )
                ),
                null
        );

        assertEquals(2, usages.rows.size());
        assertEquals(0, new BigDecimal("2.00").compareTo(usages.rows.get(0).getPlannedWastePercentage()));
        assertEquals(0, new BigDecimal("4.00").compareTo(usages.rows.get(1).getPlannedWastePercentage()));

        List<WasteRecord> merma = waste.findByProductionOrderPhaseAndCategory(
                order.getCompanyId(), order.getProductionOrderId(), "terminados", "merma_operativa");
        assertEquals(1, merma.size());
        assertNotNull(merma.get(0).getPlannedQuantity());
    }

    private static final class MemoryUsages implements MachineUsageRepositoryPort {
        private final List<MachineUsage> rows = new ArrayList<>();

        @Override
        public List<MachineUsage> findByProductionOrderId(String companyId, String productionOrderId) {
            return List.copyOf(rows);
        }

        @Override
        public List<MachineUsage> findByProductionOrderIdAndPhase(
                String companyId,
                String productionOrderId,
                String phase
        ) {
            return rows.stream().filter(row -> phase.equals(row.getPhase())).toList();
        }

        @Override
        public void deleteByProductionOrderIdAndPhase(String productionOrderId, String phase) {
            rows.removeIf(row -> phase.equals(row.getPhase()));
        }

        @Override
        public void deleteByProductionOrderIdAndPhaseNot(String productionOrderId, String phase) {
            rows.removeIf(row -> !phase.equals(row.getPhase()));
        }

        @Override
        public MachineUsage save(MachineUsage usage) {
            rows.removeIf(row -> row.getMachineUsageId().equals(usage.getMachineUsageId()));
            rows.add(usage);
            return usage;
        }

        @Override
        public List<MachineUsage> replacePhase(String productionOrderId, String phase, List<MachineUsage> next) {
            rows.removeIf(row -> phase.equals(row.getPhase()));
            rows.addAll(next);
            return next;
        }
    }

    private static final class MemoryWaste implements WasteRecordRepositoryPort {
        private final List<WasteRecord> rows = new ArrayList<>();

        @Override
        public List<WasteRecord> findByProductionOrderId(String companyId, String productionOrderId) {
            return List.copyOf(rows);
        }

        @Override
        public List<WasteRecord> findByProductionOrderPhaseAndCategory(
                String companyId,
                String productionOrderId,
                String phase,
                String wasteCategory
        ) {
            return rows.stream()
                    .filter(row -> phase.equals(row.getPhase()) && wasteCategory.equals(row.getWasteCategory()))
                    .toList();
        }

        @Override
        public void deleteByProductionOrderId(String productionOrderId) {
            rows.clear();
        }

        @Override
        public void deleteByIds(List<String> wasteRecordIds) {
            if (wasteRecordIds == null || wasteRecordIds.isEmpty()) {
                return;
            }
            rows.removeIf(row -> wasteRecordIds.contains(row.getWasteRecordId()));
        }

        @Override
        public WasteRecord save(WasteRecord record) {
            if (record.getUnitCostSnapshot() == null) {
                record.setUnitCostSnapshot(BigDecimal.ZERO);
            }
            if (record.getPlannedQuantity() == null) {
                record.setPlannedQuantity(BigDecimal.ZERO);
            }
            record.setPlannedCost(record.getPlannedQuantity().multiply(record.getUnitCostSnapshot()));
            rows.removeIf(row -> row.getWasteRecordId().equals(record.getWasteRecordId()));
            rows.add(record);
            return record;
        }
    }

    private static final class MemoryMachines implements MachineRepositoryPort {
        @Override
        public Machine save(Machine machine, String changedBy) {
            return machine;
        }

        @Override
        public Optional<Machine> findById(String machineId) {
            return Optional.of(Machine.reconstitute(
                    machineId,
                    "company-1",
                    "Guillotina terminados",
                    MachineType.TERMINADOS,
                    null,
                    null,
                    new BigDecimal("1000000.00"),
                    new BigDecimal("10.00"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    new BigDecimal("2000.00"),
                    new BigDecimal("60000.00"),
                    10,
                    null,
                    null,
                    PrintSheetLimits.NONE,
                    true,
                    true,
                    LocalDate.of(2026, 1, 1),
                    LocalDateTime.of(2026, 1, 1, 0, 0)
            ));
        }

        @Override
        public com.inkcore.domain.shared.PageResult<Machine> findPage(
                String companyId,
                Boolean state,
                String machineType,
                com.inkcore.domain.shared.PageQuery pageQuery
        ) {
            return null;
        }

        @Override
        public boolean existsByCompanyIdAndNameIgnoreCase(String companyId, String name) {
            return false;
        }

        @Override
        public boolean existsByCompanyIdAndNameIgnoreCaseExcludingId(String companyId, String name, String machineId) {
            return false;
        }

        @Override
        public int snapshotActiveRates(String companyId, String changedBy) {
            return 0;
        }

        @Override
        public List<String> findCompanyIdsWithActiveMachines() {
            return List.of();
        }

        @Override
        public List<Machine> findActiveByCompanyId(String companyId) {
            return List.of();
        }

        @Override
        public List<Machine> findPreferredActiveByCompanyId(String companyId) {
            return List.of();
        }

        @Override
        public boolean existsPreferredByCompanyIdAndMachineType(String companyId, String machineType) {
            return false;
        }

        @Override
        public int clearPreferredForType(String companyId, String machineType, String excludeMachineId) {
            return 0;
        }
    }

    private static final class MemoryOutsourcedItemUsages implements OutsourcedItemUsageRepositoryPort {
        @Override
        public List<OutsourcedItemUsage> findByProductionOrderId(String companyId, String productionOrderId) {
            return List.of();
        }

        @Override
        public List<OutsourcedItemUsage> findByProductionOrderIdAndPhase(
                String companyId,
                String productionOrderId,
                String phase
        ) {
            return List.of();
        }

        @Override
        public void deleteByProductionOrderIdAndPhase(String productionOrderId, String phase) {
        }

        @Override
        public List<OutsourcedItemUsage> replacePhase(
                String productionOrderId,
                String phase,
                List<OutsourcedItemUsage> next
        ) {
            return next;
        }
    }

    private static final class MemorySettings implements CompanyWasteSettingsRepositoryPort {
        @Override
        public Optional<CompanyWasteSettings> findByCompanyId(String companyId) {
            return Optional.of(CompanyWasteSettings.initialSuggestion(companyId));
        }

        @Override
        public CompanyWasteSettings save(CompanyWasteSettings settings) {
            return settings;
        }
    }

    private static final class MemoryCostSummary implements CostSummaryRepositoryPort {
        @Override
        public Optional<CostSummary> findByProductionOrderId(String companyId, String productionOrderId) {
            return Optional.empty();
        }

        @Override
        public Map<String, BigDecimal> mapQuotedPriceByOrderIds(
                String companyId,
                Collection<String> productionOrderIds
        ) {
            return Map.of();
        }

        @Override
        public void upsertQuotedPrice(String productionOrderId, String companyId, BigDecimal quotedPrice) {
        }

        @Override
        public boolean isEstimatesFrozen(String companyId, String productionOrderId) {
            return false;
        }

        @Override
        public void markEstimatesFrozen(String productionOrderId, String companyId) {
        }

        @Override
        public List<ProfitabilityRow> findProfitability(
                String companyId,
                LocalDate from,
                LocalDate to,
                String clientId,
                String sellerId
        ) {
            return List.of();
        }
    }
}
