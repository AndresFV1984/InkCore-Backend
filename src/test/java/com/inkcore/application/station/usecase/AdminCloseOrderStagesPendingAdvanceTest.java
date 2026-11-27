package com.inkcore.application.station.usecase;

import com.inkcore.domain.station.model.StationEventType;
import com.inkcore.domain.station.model.StationOperationEvent;
import com.inkcore.domain.station.service.StationProcessKeyResolver;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminCloseOrderStagesPendingAdvanceTest {

    @Test
    void pendingAdvanceUnits_matchesLiveEventsNotStaleSnapshot() {
        StationProcessKeyResolver.ResolvedProcessKey resolved =
                new StationProcessKeyResolver.ResolvedProcessKey(
                        "impresion",
                        "impresion",
                        null,
                        null,
                        null,
                        1000
                );

        StationOperationEvent prior = new StationOperationEvent();
        prior.setProcessKey("impresion");
        prior.setEventType(StationEventType.AVANCE_UNIDADES);
        prior.setUnits(1000);

        // Si se usara un snapshot viejo (completed=0), pediría 1000 y la validación rechazaría.
        assertEquals(0, AdminCloseOrderStagesUseCase.pendingAdvanceUnits(resolved, List.of(prior)));
        assertEquals(400, AdminCloseOrderStagesUseCase.pendingAdvanceUnits(
                resolved,
                List.of(event("impresion", 600))
        ));
        assertEquals(1000, AdminCloseOrderStagesUseCase.pendingAdvanceUnits(resolved, List.of()));
    }

    private static StationOperationEvent event(String processKey, int units) {
        StationOperationEvent event = new StationOperationEvent();
        event.setProcessKey(processKey);
        event.setEventType(StationEventType.AVANCE_UNIDADES);
        event.setUnits(units);
        return event;
    }
}
