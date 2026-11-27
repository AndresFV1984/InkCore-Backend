package com.inkcore.domain.inkpreset.calc;

import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Convierte cobertura por zona → apertura sugerida de tornillo.
 * {@code apertura = LUT(cobertura) + base}, acotada a [0..100] % y a la escala del panel CPC.
 * <p>
 * Perfil sin calibrar: LUT lineal (cobertura→apertura%) + base; {@code calibrated=false}.
 */
public final class InkKeyConverter {

    private InkKeyConverter() {
    }

    public record LutPoint(double coverage01, double openingPercent) {
        public LutPoint {
            if (coverage01 < 0 || coverage01 > 1) {
                throw new IllegalArgumentException("coverage01 out of range");
            }
        }
    }

    public record ChannelCurve(
            String channelKey,
            List<LutPoint> points,
            double basePercent
    ) {
        public ChannelCurve {
            Objects.requireNonNull(channelKey, "channelKey");
            points = points == null ? List.of() : List.copyOf(points);
        }
    }

    public record ConverterConfig(
            List<ChannelCurve> curves,
            double panelScaleMin,
            double panelScaleMax,
            double highCoverageWarnThreshold01,
            boolean calibrated
    ) {
        public ConverterConfig {
            curves = curves == null ? List.of() : List.copyOf(curves);
            if (!(panelScaleMax > panelScaleMin)) {
                throw new IllegalArgumentException("panelScaleMax must be > panelScaleMin");
            }
        }

        /** Lineal 0→0% … 1→100%, base 0, panel 2..16, umbral alto 0.85. */
        public static ConverterConfig uncalibratedLinear(Iterable<String> channelKeys) {
            List<ChannelCurve> curves = new ArrayList<>();
            for (String key : channelKeys) {
                curves.add(new ChannelCurve(
                        key,
                        List.of(new LutPoint(0, 0), new LutPoint(1, 100)),
                        0
                ));
            }
            return new ConverterConfig(curves, 2, 16, 0.85, false);
        }
    }

    public record ZoneOpening(
            double coverage01,
            double openingPercent,
            double panelBars,
            boolean emptyZone,
            boolean highCoverage
    ) {
    }

    public record ChannelOpenings(
            String channelKey,
            String displayName,
            boolean spot,
            ZoneOpening[] zones
    ) {
        public ChannelOpenings {
            zones = zones == null ? new ZoneOpening[0] : Arrays.copyOf(zones, zones.length);
        }
    }

    public record InkKeyResult(
            boolean calibrated,
            double panelScaleMin,
            double panelScaleMax,
            List<ChannelOpenings> channels,
            List<String> warnings
    ) {
        public InkKeyResult {
            channels = channels == null ? List.of() : List.copyOf(channels);
            warnings = warnings == null ? List.of() : List.copyOf(warnings);
        }
    }

    public static InkKeyResult convert(ZoneCoverageResult coverage, ConverterConfig config) {
        Objects.requireNonNull(coverage, "coverage");
        Objects.requireNonNull(config, "config");
        List<String> warnings = new ArrayList<>(coverage.warnings());
        if (!config.calibrated()) {
            warnings.add("NO CALIBRADO: aperturas lineales de partida; medir y ajustar en máquina.");
        }

        List<ChannelOpenings> out = new ArrayList<>();
        for (ChannelZoneCoverage ch : coverage.channels()) {
            ChannelCurve curve = findCurve(config.curves(), ch.channelKey());
            ZoneOpening[] zones = new ZoneOpening[ch.zones()];
            for (int z = 0; z < ch.zones(); z++) {
                double cov = ch.zoneCoverage01()[z];
                boolean empty = cov <= 1e-9;
                boolean high = cov >= config.highCoverageWarnThreshold01();
                double opening = empty
                        ? 0
                        : clamp(
                        lut(curve, cov) + curve.basePercent(),
                        0,
                        100
                );
                double bars = mapToPanel(opening, config.panelScaleMin(), config.panelScaleMax());
                zones[z] = new ZoneOpening(cov, opening, bars, empty, high);
            }
            out.add(new ChannelOpenings(ch.channelKey(), ch.displayName(), ch.spot(), zones));
        }
        return new InkKeyResult(
                config.calibrated(),
                config.panelScaleMin(),
                config.panelScaleMax(),
                out,
                warnings
        );
    }

    static double lut(ChannelCurve curve, double coverage01) {
        List<LutPoint> pts = curve.points();
        if (pts.isEmpty()) {
            return coverage01 * 100.0;
        }
        if (pts.size() == 1) {
            return pts.get(0).openingPercent();
        }
        if (coverage01 <= pts.get(0).coverage01()) {
            return pts.get(0).openingPercent();
        }
        LutPoint last = pts.get(pts.size() - 1);
        if (coverage01 >= last.coverage01()) {
            return last.openingPercent();
        }
        for (int i = 0; i < pts.size() - 1; i++) {
            LutPoint a = pts.get(i);
            LutPoint b = pts.get(i + 1);
            if (coverage01 >= a.coverage01() && coverage01 <= b.coverage01()) {
                double span = b.coverage01() - a.coverage01();
                if (span <= 1e-12) {
                    return b.openingPercent();
                }
                double t = (coverage01 - a.coverage01()) / span;
                return a.openingPercent() + t * (b.openingPercent() - a.openingPercent());
            }
        }
        return last.openingPercent();
    }

    static double mapToPanel(double openingPercent, double minBars, double maxBars) {
        double t = openingPercent / 100.0;
        return minBars + t * (maxBars - minBars);
    }

    private static ChannelCurve findCurve(List<ChannelCurve> curves, String key) {
        for (ChannelCurve c : curves) {
            if (c.channelKey().equalsIgnoreCase(key)) {
                return c;
            }
        }
        return new ChannelCurve(key, List.of(new LutPoint(0, 0), new LutPoint(1, 100)), 0);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
