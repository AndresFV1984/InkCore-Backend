package com.inkcore.infrastructure.out.inkpreset;

import com.inkcore.domain.inkpreset.coverage.CoverageNormalization;
import com.inkcore.domain.inkpreset.coverage.CoverageSheet;
import com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale;
import com.inkcore.domain.inkpreset.coverage.SeparationCoverage;
import com.inkcore.domain.inkpreset.coverage.SyntheticHdmPpfCoverageSource;
import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CIP3/PPF vía {@link SyntheticHdmPpfCoverageSource}.
 * Escala configurable; orientación SheetLay; Spot solo por CIP3InkType.
 * El re-binning a N tornillos de máquina ocurre en el servicio de aplicación.
 */
public final class Cip3PpfSeparationSource implements PresetSeparationSourcePort {

    static final double SYNTHETIC_HDM_ZONE_COVERAGE_PERCENT_FULL_SCALE =
            DeclaredCoverageScale.PERCENT_0_100.fullScale();
    static final double COVERAGE01_ROUNDING_TOLERANCE = CoverageNormalization.ROUNDING_TOLERANCE;

    private final SyntheticHdmPpfCoverageSource coverageSource = new SyntheticHdmPpfCoverageSource();

    @Override
    public PresetSourceKind kind() {
        return PresetSourceKind.CIP3_PPF;
    }

    @Override
    public boolean supports(Path file, String contentTypeHint) {
        return coverageSource.supports(file, contentTypeHint);
    }

    @Override
    public LoadedSeparations load(Path file, LoadOptions options) throws Exception {
        LoadOptions opts = options == null ? LoadOptions.defaults() : options;
        CoverageSheet sheet = coverageSource.load(file, opts.ppfCoverageScale());
        List<SeparationChannelRaster> rasters = new ArrayList<>();
        List<ChannelZoneCoverage> directZones = new ArrayList<>();
        List<String> warnings = new ArrayList<>(sheet.warnings());

        for (SeparationCoverage sep : sheet.separations()) {
            if (sep.missingCoverage() || sep.coverage01().length == 0) {
                warnings.add("Sin datos de cobertura para esta tinta: '" + sep.displayName() + "'.");
                continue;
            }
            double[] cov = sep.coverage01();
            double sum = 0;
            double min = 1;
            double max = 0;
            for (double v : cov) {
                sum += v;
                min = Math.min(min, v);
                max = Math.max(max, v);
            }
            double global = cov.length == 0 ? 0 : sum / cov.length;
            directZones.add(new ChannelZoneCoverage(
                    sep.channelKey(),
                    sep.displayName(),
                    sep.spot(),
                    cov,
                    global,
                    cov.length == 0 ? 0 : min,
                    cov.length == 0 ? 0 : max
            ));
            rasters.add(fractionZonesToRaster(sep.channelKey(), sep.displayName(), sep.spot(), cov));
        }

        if (directZones.isEmpty()) {
            throw new IllegalArgumentException(
                    "PPF sin coberturas de zona utilizables. "
                            + "Pendiente de validar con un PPF real del taller de CTP."
            );
        }

        return new LoadedSeparations(
                PresetSourceKind.CIP3_PPF,
                rasters,
                warnings,
                Optional.empty(),
                Optional.of(List.copyOf(directZones)),
                sheet.zone1OnSheetLeft()
        );
    }

    static SeparationChannelRaster fractionZonesToRaster(
            String key,
            String displayName,
            boolean spot,
            double[] coverage01
    ) {
        int w = coverage01.length;
        int h = 8;
        float[] data = new float[w * h];
        for (int x = 0; x < w; x++) {
            float v = (float) coverage01[x];
            for (int y = 0; y < h; y++) {
                data[y * w + x] = v;
            }
        }
        return new SeparationChannelRaster(key, displayName, spot, w, h, data);
    }

    static SeparationChannelRaster percentZonesToRaster(
            String key,
            String displayName,
            boolean spot,
            double[] zonesPercent
    ) {
        if (zonesPercent == null || zonesPercent.length == 0) {
            throw new IllegalArgumentException(
                    "Sin datos de cobertura para la separación '" + key + "'."
            );
        }
        double[] coverage01 = new double[zonesPercent.length];
        for (int i = 0; i < zonesPercent.length; i++) {
            coverage01[i] = CoverageNormalization.toCoverage01(
                    key, i + 1, zonesPercent[i], DeclaredCoverageScale.PERCENT_0_100
            );
        }
        return fractionZonesToRaster(key, displayName, spot, coverage01);
    }

    static SeparationChannelRaster zoneArrayToRaster(String key, boolean spot, double[] zones) {
        return percentZonesToRaster(key, key, spot, zones);
    }

    static float toCoverage01DeclaredPercent(String separation, int zoneOneBased, double rawPercent) {
        return (float) CoverageNormalization.toCoverage01(
                separation, zoneOneBased, rawPercent, DeclaredCoverageScale.PERCENT_0_100
        );
    }
}
