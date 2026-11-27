package com.inkcore.domain.inkpreset.ports.out;

import com.inkcore.domain.inkpreset.calc.InkKeyConverter.InkKeyResult;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;

/**
 * Exportación a consola / CIP3-PPF / CIP4-JDF.
 * Fuera de alcance por ahora: interfaz preparada sin implementación.
 */
public interface PresetExporter {

    enum Format {
        CIP3_PPF,
        JDF_CIP4,
        OPERATOR_SHEET_PDF
    }

    /**
     * @throws UnsupportedOperationException hasta implementar el formato
     */
    byte[] export(Format format, ZoneCoverageResult coverage, InkKeyResult keys, String jobName);
}
