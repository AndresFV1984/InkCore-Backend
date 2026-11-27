package com.inkcore.application.inkpreset;

import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadedSeparations;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InkPresetMergeSeparationsTest {

    @Test
    void merge_combinesSingleChannelTiffs() {
        LoadedSeparations c = single("C", 4, 2);
        LoadedSeparations m = single("M", 4, 2);
        LoadedSeparations y = single("Y", 4, 2);
        LoadedSeparations k = single("K", 4, 2);

        LoadedSeparations merged = InkPresetApplicationService.mergeLoadedSeparations(List.of(c, m, y, k));

        assertThat(merged.kind()).isEqualTo(PresetSourceKind.ONE_BIT_TIFF);
        assertThat(merged.channels()).extracting(SeparationChannelRaster::channelKey)
                .containsExactly("C", "M", "Y", "K");
    }

    @Test
    void merge_rejectsDuplicateChannels() {
        LoadedSeparations a = single("C", 4, 2);
        LoadedSeparations b = single("C", 4, 2);
        assertThatThrownBy(() -> InkPresetApplicationService.mergeLoadedSeparations(List.of(a, b)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicado");
    }

    @Test
    void merge_rejectsMismatchedSizes() {
        LoadedSeparations a = single("C", 4, 2);
        LoadedSeparations b = single("M", 8, 2);
        assertThatThrownBy(() -> InkPresetApplicationService.mergeLoadedSeparations(List.of(a, b)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tamaño");
    }

    private static LoadedSeparations single(String key, int w, int h) {
        float[] cov = new float[w * h];
        SeparationChannelRaster raster = new SeparationChannelRaster(key, key, false, w, h, cov);
        return new LoadedSeparations(
                PresetSourceKind.ONE_BIT_TIFF,
                List.of(raster),
                List.of(),
                Optional.empty()
        );
    }
}
