package com.inkcore.domain.companysettings.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompanySettingsTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 28, 7, 0);
    private static final BigDecimal THREE = new BigDecimal("3");

    @Test
    void porDefectoElRefileEsCeroYElSangradoTres() {
        CompanySettings defaults = CompanySettings.defaults("company-1");
        assertEquals(0, BigDecimal.ZERO.compareTo(defaults.getCutTrimMm()));
        assertEquals(new BigDecimal("3.00"), defaults.getPrepressBleedMm());
    }

    @Test
    void actualizaYValidaElRefile() {
        CompanySettings settings = CompanySettings.defaults("company-1");
        // Refile en mm (máximo 100 mm = 10 cm por borde).
        assertEquals(new BigDecimal("5.00"), settings.update(new BigDecimal("5"), THREE, NOW).getCutTrimMm());
        assertEquals(new BigDecimal("100.00"), settings.update(new BigDecimal("100"), THREE, NOW).getCutTrimMm());
        assertThrows(IllegalArgumentException.class, () -> settings.update(null, THREE, NOW));
        assertThrows(IllegalArgumentException.class, () -> settings.update(new BigDecimal("-0.1"), THREE, NOW));
        assertThrows(IllegalArgumentException.class, () -> settings.update(new BigDecimal("100.01"), THREE, NOW));
    }

    @Test
    void sangradoAdmiteDecimalesCeroYElMaximo() {
        CompanySettings settings = CompanySettings.defaults("company-1");
        assertEquals(new BigDecimal("2.50"), settings.update(BigDecimal.ZERO, new BigDecimal("2.5"), NOW).getPrepressBleedMm());
        assertEquals(new BigDecimal("0.00"), settings.update(BigDecimal.ZERO, BigDecimal.ZERO, NOW).getPrepressBleedMm());
        assertEquals(new BigDecimal("20.00"), settings.update(BigDecimal.ZERO, new BigDecimal("20"), NOW).getPrepressBleedMm());
    }

    @Test
    void sangradoEsObligatorioNoNegativoYMaximo20() {
        CompanySettings settings = CompanySettings.defaults("company-1");
        IllegalArgumentException missing = assertThrows(IllegalArgumentException.class,
                () -> settings.update(BigDecimal.ZERO, null, NOW));
        assertTrue(missing.getMessage().contains("obligatorio"));
        assertThrows(IllegalArgumentException.class, () -> settings.update(BigDecimal.ZERO, new BigDecimal("-0.01"), NOW));
        IllegalArgumentException tooBig = assertThrows(IllegalArgumentException.class,
                () -> settings.update(BigDecimal.ZERO, new BigDecimal("20.01"), NOW));
        assertTrue(tooBig.getMessage().contains("20 mm"));
    }

    @Test
    void reconstituirSinSangradoUsaElValorInicial() {
        CompanySettings legacy = CompanySettings.reconstitute("company-1", BigDecimal.ZERO, null, NOW);
        assertEquals(new BigDecimal("3.00"), legacy.getPrepressBleedMm());
        CompanySettings configured = CompanySettings.reconstitute("company-1", BigDecimal.ZERO, new BigDecimal("1.50"), NOW);
        assertEquals(new BigDecimal("1.50"), configured.getPrepressBleedMm(), "un valor configurado no se reemplaza");
    }
}
