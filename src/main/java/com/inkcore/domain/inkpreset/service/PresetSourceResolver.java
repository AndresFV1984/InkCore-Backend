package com.inkcore.domain.inkpreset.service;

import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadOptions;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadedSeparations;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Elige el origen más preciso disponible para un archivo.
 * Orden: 1-bit TIFF → CIP3 → JDF/CIP4 → PDFBox.
 */
public final class PresetSourceResolver {

    private final List<PresetSeparationSourcePort> sources;

    public PresetSourceResolver(List<PresetSeparationSourcePort> sources) {
        Objects.requireNonNull(sources, "sources");
        this.sources = sources.stream()
                .sorted(Comparator.comparingInt(s -> s.kind().priority()))
                .toList();
    }

    public LoadedSeparations resolveAndLoad(Path file, String contentTypeHint, LoadOptions options)
            throws Exception {
        LoadOptions opts = options == null ? LoadOptions.defaults() : options;
        for (PresetSeparationSourcePort source : sources) {
            if (source.supports(file, contentTypeHint)) {
                return source.load(file, opts);
            }
        }
        throw new IllegalArgumentException(
                "No hay lector de preajuste para el archivo (se esperaba 1-bit TIFF, CIP3/PPF, JDF/CIP4 o PDF). "
                        + "kindHint=" + contentTypeHint
        );
    }

    public List<PresetSourceKind> registeredKinds() {
        return sources.stream().map(PresetSeparationSourcePort::kind).toList();
    }
}
