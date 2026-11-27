package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.paper.model.PaperRemnant;
import com.inkcore.domain.paper.model.PaperRemnantStatus;
import com.inkcore.domain.paper.ports.out.PaperRemnantRepositoryPort;
import com.inkcore.domain.productionorder.model.OutsourcedStage;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStage;
import com.inkcore.domain.productionorder.model.ProductionOrderStatus;
import com.inkcore.domain.station.model.StationEventType;
import com.inkcore.domain.station.model.StationOperationEvent;
import com.inkcore.domain.station.model.StationPhase;
import com.inkcore.domain.station.model.StationProcessProgress;
import com.inkcore.domain.station.model.StationProcessStatus;
import com.inkcore.domain.station.ports.out.StationOperationEventRepositoryPort;
import com.inkcore.domain.station.ports.out.StationProcessProgressRepositoryPort;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Sincroniza remanentes de una OP con el estado de la etapa de corte de papel
 * (Estación / Tercerización), no con el estado global de la OP.
 */
@Component
public class PaperRemnantStatusSync {

    private static final String CORTE_PAPEL = StationPhase.CORTE_PAPEL.getApiValue();

    private final PaperRemnantRepositoryPort remnantRepository;
    private final StationProcessProgressRepositoryPort progressRepository;
    private final StationOperationEventRepositoryPort eventRepository;

    public PaperRemnantStatusSync(
            PaperRemnantRepositoryPort remnantRepository,
            StationProcessProgressRepositoryPort progressRepository,
            StationOperationEventRepositoryPort eventRepository
    ) {
        this.remnantRepository = remnantRepository;
        this.progressRepository = progressRepository;
        this.eventRepository = eventRepository;
    }

    /**
     * Compatibilidad: si solo se conoce el estado de OP, anulación → ANULADA;
     * en otro caso se requiere {@link #syncFromCuttingStage(ProductionOrder, LocalDateTime)}.
     */
    public void syncFromProductionOrder(
            String companyId,
            String productionOrderId,
            ProductionOrderStatus orderStatus,
            LocalDateTime now
    ) {
        if (productionOrderId == null || productionOrderId.isBlank() || orderStatus == null) {
            return;
        }
        if (orderStatus != ProductionOrderStatus.ANULADA) {
            return;
        }
        applyTarget(companyId, productionOrderId.trim(), PaperRemnantStatus.ANULADA, now);
    }

    /**
     * Alinea remanentes con corte de papel de la OP (planta o tercerizado).
     */
    public void syncFromCuttingStage(ProductionOrder order, LocalDateTime now) {
        if (order == null || order.getProductionOrderId() == null || order.getProductionOrderId().isBlank()) {
            return;
        }
        PaperRemnantStatus target = resolveTarget(order);
        applyTarget(order.getCompanyId(), order.getProductionOrderId().trim(), target, now);
    }

    public PaperRemnantStatus resolveTarget(ProductionOrder order) {
        if (order == null) {
            return PaperRemnantStatus.PENDING;
        }
        if (ProductionOrderStatus.isAnuladaAlias(order.getStatus())) {
            return PaperRemnantStatus.ANULADA;
        }
        OutsourcedStage cutting = findEnabledCutting(order);
        if (cutting != null) {
            return PaperRemnantStatus.fromOutsourcedCuttingFulfillment(cutting.getFulfillmentStatus());
        }
        return resolveFromPlantCutting(order);
    }

    private void applyTarget(
            String companyId,
            String productionOrderId,
            PaperRemnantStatus target,
            LocalDateTime now
    ) {
        List<PaperRemnant> remnants = remnantRepository.findBySourceProductionOrderId(
                companyId, productionOrderId);
        for (PaperRemnant remnant : remnants) {
            // Baja manual: no pisar.
            if (remnant.getStatus() == PaperRemnantStatus.INACTIVE) {
                continue;
            }
            if (remnant.getStatus() == target) {
                continue;
            }
            remnantRepository.save(remnant.withStatus(target, now));
        }
    }

    private static OutsourcedStage findEnabledCutting(ProductionOrder order) {
        if (order.getOutsourcedStages() == null || order.getOutsourcedStages().isEmpty()) {
            return null;
        }
        return order.getOutsourcedStages().stream()
                .filter(stage -> stage != null
                        && stage.isEnabled()
                        && stage.getStage() == ProductionOrderStage.CUTTING)
                .findFirst()
                .orElse(null);
    }

    private PaperRemnantStatus resolveFromPlantCutting(ProductionOrder order) {
        String companyId = order.getCompanyId();
        String orderId = order.getProductionOrderId();

        List<StationProcessProgress> cuttingProgress = progressRepository
                .findByProductionOrderId(companyId, orderId)
                .stream()
                .filter(PaperRemnantStatusSync::isCuttingProgress)
                .toList();

        List<StationOperationEvent> events = eventRepository.findAllByProductionOrderId(companyId, orderId);
        boolean finFase = events.stream().anyMatch(PaperRemnantStatusSync::isCuttingFinFase);
        boolean entregaTotal = events.stream().anyMatch(PaperRemnantStatusSync::isCuttingEntregaTotal);

        if (finFase || entregaTotal || isCuttingFullyDone(cuttingProgress)) {
            return PaperRemnantStatus.AVAILABLE;
        }
        if (isCuttingInProgress(cuttingProgress) || hasCuttingStarted(events)) {
            return PaperRemnantStatus.IN_PROGRESS_CUTTING;
        }
        return PaperRemnantStatus.PENDING;
    }

    private static boolean isCuttingProgress(StationProcessProgress progress) {
        if (progress == null) {
            return false;
        }
        if (progress.getPhase() != null
                && CORTE_PAPEL.equalsIgnoreCase(progress.getPhase().trim())) {
            return true;
        }
        String key = progress.getProcessKey();
        return key != null && CORTE_PAPEL.equalsIgnoreCase(key.trim());
    }

    private static boolean isCuttingFinFase(StationOperationEvent event) {
        return event != null
                && event.getEventType() == StationEventType.FIN_FASE
                && isCuttingPhase(event.getPhase());
    }

    private static boolean isCuttingEntregaTotal(StationOperationEvent event) {
        return event != null
                && event.getEventType() == StationEventType.ENTREGA_TOTAL
                && isCuttingPhase(event.getPhase());
    }

    private static boolean isCuttingPhase(String phase) {
        return phase != null && CORTE_PAPEL.equalsIgnoreCase(phase.trim());
    }

    private static boolean isCuttingFullyDone(List<StationProcessProgress> cuttingProgress) {
        if (cuttingProgress.isEmpty()) {
            return false;
        }
        return cuttingProgress.stream().allMatch(progress -> {
            if (progress.getStatus() == StationProcessStatus.TERMINADO) {
                return true;
            }
            int total = progress.getTotalUnits();
            return total > 0
                    && (progress.getCompletedUnits() >= total || progress.getDeliveredUnits() >= total);
        });
    }

    private static boolean isCuttingInProgress(List<StationProcessProgress> cuttingProgress) {
        return cuttingProgress.stream().anyMatch(progress ->
                progress.getStatus() == StationProcessStatus.EN_PROCESO
                        || progress.getCompletedUnits() > 0
                        || progress.getDeliveredUnits() > 0);
    }

    private static boolean hasCuttingStarted(List<StationOperationEvent> events) {
        return events.stream().anyMatch(event -> {
            if (event == null || !isCuttingPhase(event.getPhase())) {
                return false;
            }
            StationEventType type = event.getEventType();
            return type == StationEventType.INICIO_FASE
                    || type == StationEventType.AVANCE_UNIDADES
                    || type == StationEventType.REANUDACION
                    || type == StationEventType.PARO;
        });
    }
}
