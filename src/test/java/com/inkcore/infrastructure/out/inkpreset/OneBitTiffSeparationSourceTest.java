package com.inkcore.infrastructure.out.inkpreset;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class OneBitTiffSeparationSourceTest {

    @Test
    void coverageSubsample_keepsSmallImagesAtOne() {
        assertThat(OneBitTiffSeparationSource.coverageSubsample(1200, 800)).isEqualTo(1);
        assertThat(OneBitTiffSeparationSource.coverageSubsample(2500, 2500)).isEqualTo(1);
    }

    @Test
    void coverageSubsample_downscalesCtpPlates() {
        // 37796 ≈ lado típico CTP @ 2400 dpi
        assertThat(OneBitTiffSeparationSource.coverageSubsample(37796, 49134))
                .isGreaterThanOrEqualTo(16);
        int ss = OneBitTiffSeparationSource.coverageSubsample(37796, 49134);
        assertThat(49134 / ss).isLessThanOrEqualTo(OneBitTiffSeparationSource.MAX_COVERAGE_EDGE_PX);
    }

    @Test
    void resolveChannelName_parsesParenthesesTokens() {
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("1. montaje entrega de resultados-M (C)00.TIF"), null, 0
        )).isEqualTo("C");
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("1. montaje entrega de resultados-M (M)00.TIF"), null, 0
        )).isEqualTo("M");
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("1. montaje entrega de resultados-M (Y)00.TIF"), null, 0
        )).isEqualTo("Y");
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("1. montaje entrega de resultados-M (K)00.TIF"), null, 0
        )).isEqualTo("K");
    }

    @Test
    void resolveChannelName_prefersImageDescription() {
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("plate-00.tif"), "Cyan", 0
        )).isEqualTo("C");
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("plate-00.tif"), "Magenta", 0
        )).isEqualTo("M");
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("plate-00.tif"), "Yellow", 0
        )).isEqualTo("Y");
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("plate-00.tif"), "Black", 0
        )).isEqualTo("K");
    }

    @Test
    void detectProcessOrSpot_supportsLegacyDashSuffix() {
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot("cover-C.tif")).isEqualTo("C");
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot("cover_M.tiff")).isEqualTo("M");
    }

    @Test
    void detectProcessOrSpot_prefersChannelNearEndAfterSanitize() {
        // createJob sanitiza "(C)" → "_C_"; el "-M" del montaje no debe ganar.
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot(
                "1._montaje_entrega_de_resultados-M__C_00.TIF"
        )).isEqualTo("C");
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot(
                "1._montaje_entrega_de_resultados-M__Y_00.TIF"
        )).isEqualTo("Y");
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot(
                "1._montaje_entrega_de_resultados-M__K_00.TIF"
        )).isEqualTo("K");
    }

    @Test
    void detectProcessOrSpot_supportsSpanishInkNames() {
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot("placa-cian.tif")).isEqualTo("C");
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot("placa-amarillo.tif")).isEqualTo("Y");
        assertThat(OneBitTiffSeparationSource.detectProcessOrSpot("placa-negro.tif")).isEqualTo("K");
    }

    @Test
    void resolveChannelName_prefersOriginalFileNameOverSanitizedTemp() {
        assertThat(OneBitTiffSeparationSource.resolveChannelName(
                Path.of("inkpreset-1._montaje_entrega_de_resultados-M__C_00.TIF"),
                "1. montaje entrega de resultados-M (C)00.TIF",
                null,
                0
        )).isEqualTo("C");
    }
}
