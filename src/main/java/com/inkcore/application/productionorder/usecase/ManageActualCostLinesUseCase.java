package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.ActualCostLine;
import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.ActualCostLineRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.domain.station.model.StationPhase;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class ManageActualCostLinesUseCase {

    private final ProductionOrderSupport support;
    private final ActualCostLineRepositoryPort actualCostLineRepository;
    private final CostBaselineLineRepositoryPort baselineLineRepository;

    public ManageActualCostLinesUseCase(
            ProductionOrderSupport support,
            ActualCostLineRepositoryPort actualCostLineRepository,
            CostBaselineLineRepositoryPort baselineLineRepository
    ) {
        this.support = support;
        this.actualCostLineRepository = actualCostLineRepository;
        this.baselineLineRepository = baselineLineRepository;
    }

    @Transactional(readOnly = true)
    public List<ActualCostLine> list(String productionOrderId, Authentication authentication) {
        String companyId = support.companyId(authentication);
        support.requireOrder(productionOrderId, companyId);
        return actualCostLineRepository.findByProductionOrderId(companyId, productionOrderId);
    }

    @Transactional(readOnly = true)
    public List<CostBaselineLine> listBaseline(String productionOrderId, Authentication authentication) {
        String companyId = support.companyId(authentication);
        support.requireOrder(productionOrderId, companyId);
        return baselineLineRepository.findByProductionOrderId(companyId, productionOrderId);
    }

    @Transactional
    public ActualCostLine create(String productionOrderId, ActualCostLineCommand command, Authentication authentication) {
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        assertFrozen(order);
        ActualCostLine line = new ActualCostLine();
        apply(line, order, command, userId, true);
        return actualCostLineRepository.save(line);
    }

    @Transactional
    public ActualCostLine update(
            String productionOrderId,
            String lineId,
            ActualCostLineCommand command,
            Authentication authentication
    ) {
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        assertFrozen(order);
        ActualCostLine line = actualCostLineRepository.findById(companyId, productionOrderId, lineId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ACTUAL_COST_LINE_NOT_FOUND",
                        "Línea de costo real no encontrada"
                ));
        apply(line, order, command, userId, false);
        return actualCostLineRepository.update(line);
    }

    @Transactional
    public void delete(String productionOrderId, String lineId, Authentication authentication) {
        String companyId = support.companyId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        assertFrozen(order);
        actualCostLineRepository.delete(companyId, productionOrderId, lineId);
    }

    private void apply(
            ActualCostLine line,
            ProductionOrder order,
            ActualCostLineCommand command,
            String userId,
            boolean creating
    ) {
        StationPhase phase = StationPhase.fromApiValue(command.phase());
        if (phase == StationPhase.COBRO || phase == StationPhase.JORNADA) {
            throw new ProductionOrderBusinessRuleException("La fase no admite costos reales de material");
        }
        if (command.supplyName() == null || command.supplyName().isBlank()) {
            throw new ProductionOrderBusinessRuleException("El insumo es obligatorio");
        }
        BigDecimal quantity = requireNonNegative(command.quantity(), "La cantidad no puede ser negativa");
        BigDecimal unitCost = requireNonNegative(command.unitCost(), "El costo unitario no puede ser negativo");
        if (command.baselineLineId() != null && !command.baselineLineId().isBlank()) {
            boolean exists = baselineLineRepository
                    .findByProductionOrderId(order.getCompanyId(), order.getProductionOrderId())
                    .stream()
                    .anyMatch(base -> command.baselineLineId().equals(base.getProductionOrderCostBaselineLineId()));
            if (!exists) {
                throw new ProductionOrderBusinessRuleException("La línea de baseline no pertenece a esta orden");
            }
        }

        line.setCompanyId(order.getCompanyId());
        line.setProductionOrderId(order.getProductionOrderId());
        line.setPhase(phase.getApiValue());
        line.setBaselineLineId(blankToNull(command.baselineLineId()));
        line.setSupplyName(command.supplyName().trim());
        line.setQuantity(quantity.setScale(4, RoundingMode.HALF_UP));
        line.setUnitCost(unitCost.setScale(4, RoundingMode.HALF_UP));
        line.recalculateTotal();
        line.setSupplierId(blankToNull(command.supplierId()));
        line.setSupplierName(blankToNull(command.supplierName()));
        line.setCostDate(command.costDate() == null ? support.now().toLocalDate() : command.costDate());
        line.setNotes(blankToNull(command.notes()));
        line.setUpdatedAt(support.now());
        if (creating) {
            line.setCreatedBy(userId);
            line.setCreatedAt(support.now());
        }
    }

    private static void assertFrozen(ProductionOrder order) {
        if (!order.isEstimatesFrozen()) {
            throw new ProductionOrderBusinessRuleException(
                    "Solo se registran costos reales después de aprobar la cotización (En Proceso)");
        }
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String message) {
        BigDecimal normalized = value == null ? BigDecimal.ZERO : value;
        if (normalized.signum() < 0) {
            throw new ProductionOrderBusinessRuleException(message);
        }
        return normalized;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record ActualCostLineCommand(
            String phase,
            String baselineLineId,
            String supplyName,
            BigDecimal quantity,
            BigDecimal unitCost,
            String supplierId,
            String supplierName,
            LocalDate costDate,
            String notes
    ) {
    }
}
