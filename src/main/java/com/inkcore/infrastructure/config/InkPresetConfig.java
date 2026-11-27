package com.inkcore.infrastructure.config;

import com.inkcore.domain.inkpreset.ports.out.PresetExporter;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort;
import com.inkcore.domain.inkpreset.ports.out.UnsupportedPresetExporter;
import com.inkcore.domain.inkpreset.service.PresetSourceResolver;
import com.inkcore.infrastructure.out.inkpreset.Cip3PpfSeparationSource;
import com.inkcore.infrastructure.out.inkpreset.JdfCip4SeparationSource;
import com.inkcore.infrastructure.out.inkpreset.OneBitTiffSeparationSource;
import com.inkcore.infrastructure.out.inkpreset.PdfBoxPresetSeparationSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class InkPresetConfig {

    @Bean
    PresetSeparationSourcePort oneBitTiffSeparationSource() {
        return new OneBitTiffSeparationSource();
    }

    @Bean
    PresetSeparationSourcePort cip3PpfSeparationSource() {
        return new Cip3PpfSeparationSource();
    }

    @Bean
    PresetSeparationSourcePort jdfCip4SeparationSource() {
        return new JdfCip4SeparationSource();
    }

    @Bean
    PresetSeparationSourcePort pdfBoxPresetSeparationSource() {
        return new PdfBoxPresetSeparationSource();
    }

    @Bean
    PresetSourceResolver presetSourceResolver(List<PresetSeparationSourcePort> sources) {
        return new PresetSourceResolver(sources);
    }

    @Bean
    PresetExporter presetExporter() {
        return new UnsupportedPresetExporter();
    }
}
