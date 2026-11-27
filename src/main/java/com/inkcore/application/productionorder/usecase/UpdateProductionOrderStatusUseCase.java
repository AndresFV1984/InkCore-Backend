package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.order.model.CustomerOrder;
import com.inkcore.domain.order.ports.out.CustomerOrderRepositoryPort;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateProductionOrderStatusUseCase {

    private final ProductionOrderSupport support;
    private final CustomerOrderRepositoryPort customerOrderRepository;
    private final PaperRemnantStockSync remnantStockSync;
    private final PaperRemnantStatusSync remnantStatusSync;
    private final FreezeProductionOrderEstimatesUseCase freezeEstimatesUseCase;

    public UpdateProductionOrderStatusUseCase(
            ProductionOrderSupport support,
            CustomerOrderRepositoryPort customerOrderRepository,
            PaperRemnantStockSync remnantStockSync,
            PaperRemnantStatusSync remnantStatusSync,
            FreezeProductionOrderEstimatesUseCase freezeEstimatesUseCase
    ) {
        this.support = support;
        this.customerOrderRepository = customerOrderRepository;
        this.remnantStockSync = remnantStockSync;
        this.remnantStatusSync = remnantStatusSync;
        this.freezeEstimatesUseCase = freezeEstimatesUseCase;
    }

    @Transactional
    public Result execute(
            String productionOrderId,
            UpdateProductionOrderStatusCommand command,
            Authentication authentication
    ) {
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        support.assertVersion(order, command.version());

        String previousStatus = order.getStatus();
        ProductionOrderStatus targetStatus = null;

        if (command.status() != null && !command.status().isBlank()) {
            // Acepta ANULADA y aliases temporales (CANCELLED, etc.); persiste siempre canónico.
            targetStatus = ProductionOrderStatus.fromWire(command.status());
            order.setStatus(targetStatus.getWireValue());
        }
        if (command.state() != null) {
            order.setState(command.state());
        }

        var now = support.now();
        boolean cancelling = targetStatus == ProductionOrderStatus.ANULADA
                && !ProductionOrderStatus.isAnuladaAlias(previousStatus);
        if (cancelling) {
            // Devuelve stock de remanentes y limpia remnantQuantityUsed (evita doble devolución).
            remnantStockSync.releaseUsagesOnCancel(order.getPaperRows(), now);
        }

        order.setUpdatedAt(now);
        order.setUpdatedBy(userId);
        // save() persiste también paper_rows cuando se limpió remnantQuantityUsed.
        ProductionOrder saved = cancelling
                ? support.repository().save(order)
                : support.repository().saveRoot(order);

        if (targetStatus != null) {
            // Remanentes siguen el corte (Estación/Tercerización); ANULADA se aplica ahí.
            remnantStatusSync.syncFromCuttingStage(saved, now);
        }

        ProductionOrder resultOrder = saved;
        CustomerOrder customerOrder;
        if (shouldCreateOrder(previousStatus, targetStatus)) {
            resultOrder = freezeEstimatesUseCase.execute(saved);
            final ProductionOrder frozenOrder = resultOrder;
            customerOrder = customerOrderRepository
                    .findByProductionOrderId(companyId, frozenOrder.getProductionOrderId())
                    .orElseGet(() -> customerOrderRepository.save(CustomerOrder.createNew(
                            companyId,
                            "ODP-" + customerOrderRepository.allocateNextOdpSequence(companyId),
                            frozenOrder.getProductionOrderId(),
                            frozenOrder.getClientId(),
                            userId,
                            support.now()
                    )));
        } else {
            customerOrder = customerOrderRepository
                    .findByProductionOrderId(companyId, resultOrder.getProductionOrderId())
                    .orElse(null);
        }

        return new Result(resultOrder, customerOrder);
    }

    private static boolean shouldCreateOrder(
            String previousStatus,
            ProductionOrderStatus targetStatus
    ) {
        if (targetStatus == null || !targetStatus.isInProgress()) {
            return false;
        }
        return !ProductionOrderStatus.isInProgressWire(previousStatus);
    }

    public record Result(ProductionOrder order, CustomerOrder customerOrder) {
    }
}
