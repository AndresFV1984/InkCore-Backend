package com.inkcore.domain.inkpreset.ports.out;

import com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale;
import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Carga separaciones normalizadas [0..1] desde un origen concreto.
 * El orquestador prueba fuentes en orden de {@link PresetSourceKind#priority()}.
 */
public interface PresetSeparationSourcePort {

    PresetSourceKind kind();

    boolean supports(Path file, String contentTypeHint);

    LoadedSeparations load(Path file, LoadOptions options) throws Exception;

    record LoadOptions(
            int pageOneBased,
            /** DPI de rasterización solo para PDF; TIFF/CIP3 usan native. */
            int targetDpi,
            /**
             * Escala de {@code /HDMZoneCoverageValue} cuando el archivo no declara la suya.
             * Default: porcentaje 0–100 (fixture sintético).
             */
            DeclaredCoverageScale ppfCoverageScale,
            /**
             * Nombre original del upload (p. ej. {@code ...(C)00.TIF}).
             * El temp file se sanitiza y puede perder {@code (C)/(M)/(Y)/(K)}.
             */
            String originalFileName
    ) {
        public LoadOptions {
            if (pageOneBased < 1) {
                throw new IllegalArgumentException("pageOneBased must be >= 1");
            }
            if (targetDpi < 1) {
                throw new IllegalArgumentException("targetDpi must be >= 1");
            }
            if (ppfCoverageScale == null) {
                ppfCoverageScale = DeclaredCoverageScale.PERCENT_0_100;
            }
            if (originalFileName != null && originalFileName.isBlank()) {
                originalFileName = null;
            }
        }

        public LoadOptions(int pageOneBased, int targetDpi, DeclaredCoverageScale ppfCoverageScale) {
            this(pageOneBased, targetDpi, ppfCoverageScale, null);
        }

        public LoadOptions(int pageOneBased, int targetDpi) {
            this(pageOneBased, targetDpi, DeclaredCoverageScale.PERCENT_0_100, null);
        }

        public LoadOptions withOriginalFileName(String name) {
            return new LoadOptions(pageOneBased, targetDpi, ppfCoverageScale, name);
        }

        public static LoadOptions defaults() {
            return new LoadOptions(1, 72, DeclaredCoverageScale.PERCENT_0_100, null);
        }
    }

    /**
     * @param directZoneCoverages coberturas por zona ya normalizadas (p. ej. PPF)
     * @param zone1OnSheetLeft    orientación hoja ({@code /CIP3AdmSheetLay}); true = Left
     */
    record LoadedSeparations(
            PresetSourceKind kind,
            List<SeparationChannelRaster> channels,
            List<String> warnings,
            Optional<byte[]> previewPng,
            Optional<List<ChannelZoneCoverage>> directZoneCoverages,
            boolean zone1OnSheetLeft
    ) {
        public LoadedSeparations {
            channels = channels == null ? List.of() : List.copyOf(channels);
            warnings = warnings == null ? List.of() : List.copyOf(warnings);
            previewPng = previewPng == null ? Optional.empty() : previewPng;
            directZoneCoverages = directZoneCoverages == null ? Optional.empty() : directZoneCoverages;
        }

        public LoadedSeparations(
                PresetSourceKind kind,
                List<SeparationChannelRaster> channels,
                List<String> warnings,
                Optional<byte[]> previewPng
        ) {
            this(kind, channels, warnings, previewPng, Optional.empty(), true);
        }

        public LoadedSeparations(
                PresetSourceKind kind,
                List<SeparationChannelRaster> channels,
                List<String> warnings,
                Optional<byte[]> previewPng,
                Optional<List<ChannelZoneCoverage>> directZoneCoverages
        ) {
            this(kind, channels, warnings, previewPng, directZoneCoverages, true);
        }
    }
}
