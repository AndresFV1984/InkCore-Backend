package com.inkcore.domain.paper.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaperRemnantTest {

    @Test
    void createNewDefaultsPendingAndUnitCost() {
        PaperRemnant remnant = PaperRemnant.createNew(
                "company-1",
                "paper-1",
                new BigDecimal("35"),
                new BigDecimal("50"),
                "cm",
                new BigDecimal("12"),
                null,
                null,
                null,
                null,
                LocalDate.of(2026, 10, 6),
                "  sobrante  ",
                null,
                LocalDateTime.of(2026, 10, 6, 12, 0)
        );

        assertEquals(new BigDecimal("12.00"), remnant.getQuantityInitial());
        assertEquals(new BigDecimal("12.00"), remnant.getQuantityAvailable());
        assertEquals(new BigDecimal("0.00"), remnant.getUnitCost());
        assertEquals("sobrante", remnant.getNote());
        assertEquals(PaperRemnantStatus.PENDING, remnant.getStatus());
        assertFalse(remnant.isState());
        assertEquals("cm", remnant.getUnit());
    }

    @Test
    void rejectsAvailableGreaterThanInitial() {
        assertThrows(IllegalArgumentException.class, () -> PaperRemnant.createNew(
                "company-1",
                "paper-1",
                new BigDecimal("35"),
                new BigDecimal("50"),
                "cm",
                new BigDecimal("5"),
                new BigDecimal("6"),
                BigDecimal.ZERO,
                null,
                null,
                LocalDate.of(2026, 10, 6),
                null,
                PaperRemnantStatus.AVAILABLE,
                LocalDateTime.of(2026, 10, 6, 12, 0)
        ));
    }

    @Test
    void fromProductionOrderCompletedMapsToAvailable() {
        assertEquals(
                PaperRemnantStatus.AVAILABLE,
                PaperRemnantStatus.fromProductionOrderStatus(
                        com.inkcore.domain.productionorder.model.ProductionOrderStatus.COMPLETED));
        assertEquals(
                PaperRemnantStatus.IN_PROGRESS_CUTTING,
                PaperRemnantStatus.fromProductionOrderStatus(
                        com.inkcore.domain.productionorder.model.ProductionOrderStatus.IN_PROGRESS_CUTTING));
    }

    @Test
    void fromOutsourcedCuttingMapsSentToInProgressAndCompletedToAvailable() {
        assertEquals(
                PaperRemnantStatus.PENDING,
                PaperRemnantStatus.fromOutsourcedCuttingFulfillment(
                        com.inkcore.domain.productionorder.model.OutsourcedFulfillmentStatus.PENDING));
        assertEquals(
                PaperRemnantStatus.IN_PROGRESS,
                PaperRemnantStatus.fromOutsourcedCuttingFulfillment(
                        com.inkcore.domain.productionorder.model.OutsourcedFulfillmentStatus.DISPATCHED));
        assertEquals(
                PaperRemnantStatus.IN_PROGRESS,
                PaperRemnantStatus.fromOutsourcedCuttingFulfillment(
                        com.inkcore.domain.productionorder.model.OutsourcedFulfillmentStatus.IN_PROGRESS));
        assertEquals(
                PaperRemnantStatus.AVAILABLE,
                PaperRemnantStatus.fromOutsourcedCuttingFulfillment(
                        com.inkcore.domain.productionorder.model.OutsourcedFulfillmentStatus.COMPLETED));
    }

    @Test
    void fromStationCuttingMapsKanbanColumns() {
        assertEquals(
                PaperRemnantStatus.PENDING,
                PaperRemnantStatus.fromStationCuttingStatus(
                        com.inkcore.domain.station.model.StationProcessStatus.PENDIENTE));
        assertEquals(
                PaperRemnantStatus.IN_PROGRESS_CUTTING,
                PaperRemnantStatus.fromStationCuttingStatus(
                        com.inkcore.domain.station.model.StationProcessStatus.EN_PROCESO));
        assertEquals(
                PaperRemnantStatus.AVAILABLE,
                PaperRemnantStatus.fromStationCuttingStatus(
                        com.inkcore.domain.station.model.StationProcessStatus.TERMINADO));
    }
}
