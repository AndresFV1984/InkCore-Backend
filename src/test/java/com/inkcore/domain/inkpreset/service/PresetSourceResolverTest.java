package com.inkcore.domain.inkpreset.service;

import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.infrastructure.out.inkpreset.Cip3PpfSeparationSource;
import com.inkcore.infrastructure.out.inkpreset.JdfCip4SeparationSource;
import com.inkcore.infrastructure.out.inkpreset.OneBitTiffSeparationSource;
import com.inkcore.infrastructure.out.inkpreset.PdfBoxPresetSeparationSource;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PresetSourceResolverTest {

    @Test
    void registeredOrder_prioritizesTiffThenCip3ThenJdfThenPdf() {
        PresetSourceResolver resolver = new PresetSourceResolver(List.of(
                new PdfBoxPresetSeparationSource(),
                new OneBitTiffSeparationSource(),
                new JdfCip4SeparationSource(),
                new Cip3PpfSeparationSource()
        ));
        assertThat(resolver.registeredKinds()).containsExactly(
                PresetSourceKind.ONE_BIT_TIFF,
                PresetSourceKind.CIP3_PPF,
                PresetSourceKind.JDF_CIP4,
                PresetSourceKind.PDF_BOX
        );
    }

    @Test
    void supports_matchesByExtension() {
        assertThat(new OneBitTiffSeparationSource().supports(Path.of("plate.Cyan.tif"), null)).isTrue();
        assertThat(new Cip3PpfSeparationSource().supports(Path.of("job.ppf"), null)).isTrue();
        assertThat(new JdfCip4SeparationSource().supports(Path.of("job.jdf"), null)).isTrue();
        assertThat(new PdfBoxPresetSeparationSource().supports(Path.of("arte.pdf"), "application/pdf")).isTrue();
    }
}
