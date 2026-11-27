package com.inkcore.domain.inkpreset.model;

/**
 * Origen del arte para preajuste CPC. Prioridad de precisión (mayor → menor):
 * {@link #ONE_BIT_TIFF} → {@link #CIP3_PPF} → {@link #JDF_CIP4} → {@link #PDF_BOX}.
 * <p>
 * Sin Ghostscript: el TIFF/CIP3/JDF vienen del RIP de plancha; PDFBox es fallback
 * sobre el PDF de cliente (CMYK + Separation/Pantone).
 */
public enum PresetSourceKind {
    /** Separaciones 1-bit del RIP/CTP (máxima fidelidad a plancha). */
    ONE_BIT_TIFF(1),
    /** CIP3 Print Production Format (.ppf) con preview / coberturas. */
    CIP3_PPF(2),
    /** JDF / CIP4 con datos de ink zone o preview asociado. */
    JDF_CIP4(3),
    /** PDF compuesto vía PDFBox (reutiliza lógica de spots de estimar tintas). */
    PDF_BOX(4);

    private final int priority;

    PresetSourceKind(int priority) {
        this.priority = priority;
    }

    /** Menor número = mayor prioridad. */
    public int priority() {
        return priority;
    }

    public boolean isRipFaithful() {
        return this == ONE_BIT_TIFF || this == CIP3_PPF || this == JDF_CIP4;
    }
}
