package com.inkcore.domain.inkpreset.ports.out;

import com.inkcore.domain.inkpreset.calc.InkKeyConverter.InkKeyResult;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;

/**
 * Stub: CIP3/JDF export fuera de alcance (fase posterior).
 */
public final class UnsupportedPresetExporter implements PresetExporter {

    @Override
    public byte[] export(Format format, ZoneCoverageResult coverage, InkKeyResult keys, String jobName) {
        throw new UnsupportedOperationException(
                "Exportación " + format + " aún no implementada (PresetExporter preparado)."
        );
    }
}
