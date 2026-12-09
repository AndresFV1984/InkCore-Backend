package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.companysettings.ports.out.CompanySettingsRepositoryPort;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.PaperRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Cobro del corte con la tarifa elegida a mano en Corte. */
class PaperRowAutoLayoutApplierChargeTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 5);

    private CutRateRepositoryPort rates;
    private PaperRowAutoLayoutApplier applier;

    private static CutRate rate(String id, String type, int pkg, int from, Integer to, String value) {
        return CutRate.reconstitute(id, "c1", id, 1, 10, new BigDecimal(value), true, DAY, type, pkg, from, to);
    }

    @BeforeEach
    void setUp() {
        rates = mock(CutRateRepositoryPort.class);
        applier = new PaperRowAutoLayoutApplier(rates, mock(CompanySettingsRepositoryPort.class));
        when(rates.findAllByCompanyId("c1")).thenReturn(List.of(
                rate("bond-1", "bond", 500, 1, 500, "14000"),
                rate("bond-2", "bond", 500, 501, null, "8000"),
                rate("gen-1", null, 500, 1, null, "7000"),
                rate("gen-250", null, 250, 1, null, "5000")));
    }

    private static PaperRow row() {
        PaperRow row = new PaperRow();
        row.setPackageUnit(500);
        row.setPiecesPerSheet(4);
        return row;
    }

    @Test
    void sinEleccion_usaLaAutomatica_delTipo() {
        PaperRow row = row();
        assertEquals(0, new BigDecimal("15600").compareTo(applier.charge("c1", row, "bond", 600, null)));
        assertEquals("bond-1", row.getCutRateId());
        assertEquals(false, row.getCutBreakdown().get("manualSelection"));
    }

    @Test
    void conEleccion_cobraConLosTramosDeEsaTarifa() {
        PaperRow row = row();
        // General elegida a mano para un papel BOND: 600 ÷ 500 = 1,2 × 7.000.
        assertEquals(0, new BigDecimal("8400").compareTo(applier.charge("c1", row, "bond", 600, "gen-1")));
        assertEquals("gen-1", row.getCutRateId());
        assertEquals(true, row.getCutBreakdown().get("manualSelection"));
        // Elegir cualquier tramo del grupo selecciona todo el grupo.
        assertEquals(0, new BigDecimal("15600").compareTo(applier.charge("c1", row(), "bond", 600, "bond-2")));
    }

    @Test
    void eleccionQueNoAplica_seRechaza() {
        // Otro empaque (250) que el del proveedor (500).
        assertThrows(ProductionOrderBusinessRuleException.class,
                () -> applier.charge("c1", row(), "bond", 600, "gen-250"));
        assertThrows(ProductionOrderBusinessRuleException.class,
                () -> applier.charge("c1", row(), "bond", 600, "no-existe"));
    }
}
