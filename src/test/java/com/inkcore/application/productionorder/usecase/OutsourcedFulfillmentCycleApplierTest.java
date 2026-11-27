package com.inkcore.application.productionorder.usecase;

import com.inkcore.application.station.StationOrderProgressService;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.OutsourcedFulfillmentStatus;
import com.inkcore.domain.productionorder.model.OutsourcedStage;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutsourcedFulfillmentCycleApplierTest {

    @Mock
    private StationOrderProgressService orderProgressService;
    @Mock
    private PaperRemnantStatusSync remnantStatusSync;

    private OutsourcedStagesApplier applier;
    private ProductionOrder order;

    @BeforeEach
    void setUp() {
        applier = new OutsourcedStagesApplier(orderProgressService, remnantStatusSync);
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
        order.upsertOutsourcedStage(OutsourcedStage.of(
                "company-1",
                order.getProductionOrderId(),
                ProductionOrderStage.FINISHED_PRODUCTS,
                true,
                new BigDecimal("200000"),
                new BigDecimal("50"),
                new BigDecimal("300000"),
                "supplier-1",
                "Acabados XYZ",
                LocalDate.of(2026, 11, 1),
                1000,
                "user-1",
                "Ana",
                null,
                null,
                null,
                null,
                null,
                null,
                OutsourcedFulfillmentStatus.PENDING
        ));
    }

    @Test
    void patchesOnlyFulfillmentCycleAndKeepsPricing() {
        applier.applyFulfillmentCycles(order, List.of(
                new OutsourcedFulfillmentCycleCommand(
                        "FINISHED_PRODUCTS",
                        LocalDate.of(2026, 11, 6),
                        "Pliegos listos",
                        LocalDate.of(2026, 11, 10),
                        null,
                        null,
                        "DISPATCHED"
                )
        ));

        OutsourcedStage stage = order.getOutsourcedStages().get(0);
        assertEquals(OutsourcedFulfillmentStatus.DISPATCHED, stage.getFulfillmentStatus());
        assertEquals(LocalDate.of(2026, 11, 6), stage.getSentAt());
        assertEquals("Pliegos listos", stage.getSentDescription());
        assertEquals(LocalDate.of(2026, 11, 10), stage.getExpectedReturnAt());
        assertEquals(new BigDecimal("200000.00"), stage.getVendorCost());
        assertEquals(new BigDecimal("50.00"), stage.getMarkupPercent());
        assertEquals("supplier-1", stage.getSupplierId());
        verify(orderProgressService).recalculateFromPersistedEvents(any(), any());
        verify(remnantStatusSync, never()).syncFromCuttingStage(any(), any());
    }

    @Test
    void rejectsMissingStage() {
        assertThrows(ProductionOrderBusinessRuleException.class, () ->
                applier.applyFulfillmentCycles(order, List.of(
                        new OutsourcedFulfillmentCycleCommand(
                                "PRINTING",
                                LocalDate.of(2026, 11, 6),
                                null,
                                null,
                                null,
                                null,
                                "DISPATCHED"
                        )
                ))
        );
    }

    @Test
    void rejectsDisabledStage() {
        order.getOutsourcedStages().get(0).setEnabled(false);
        assertThrows(ProductionOrderBusinessRuleException.class, () ->
                applier.applyFulfillmentCycles(order, List.of(
                        new OutsourcedFulfillmentCycleCommand(
                                "FINISHED_PRODUCTS",
                                LocalDate.of(2026, 11, 6),
                                null,
                                null,
                                null,
                                null,
                                "DISPATCHED"
                        )
                ))
        );
    }
}
