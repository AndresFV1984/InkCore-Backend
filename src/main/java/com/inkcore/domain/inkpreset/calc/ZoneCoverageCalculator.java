package com.inkcore.domain.inkpreset.calc;

import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.PressGeometry;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Calcula cobertura media por zona a partir de rasters normalizados [0..1].
 * Clase pura (sin Spring): fácil de probar con matrices sintéticas.
 * <p>
 * Convención: tras rotación, el eje X de la imagen es el eje de zonas
 * (ancho de pliego / dirección de los tornillos). El eje Y es longitudinal
 * (dirección de pinza / avance).
 * <p>
 * Márgenes:
 * <ul>
 *   <li>{@code sideMarginMm}: laterales simétricos sobre el ancho de zonas.</li>
 *   <li>{@code gripperMarginMm}: franja de pinza desde Y=0 (borde de pinza tras rotación).
 *       Se convierte a píxeles asumiendo que el TIFF cubre el pliego completo
 *       ({@code sheetWidthMm = usableWidth + 2·side}).</li>
 * </ul>
 * Marcas de registro / tiras en esos márgenes quedan fuera del promedio de zona.
 */
public final class ZoneCoverageCalculator {

    private ZoneCoverageCalculator() {
    }

    public static ZoneCoverageResult calculate(
            PresetSourceKind sourceKind,
            PressGeometry geometry,
            List<SeparationChannelRaster> channels,
            List<String> extraWarnings
    ) {
        if (channels == null || channels.isEmpty()) {
            throw new IllegalArgumentException("at least one separation channel is required");
        }
        SeparationChannelRaster first = channels.get(0);
        int width = first.widthPx();
        int height = first.heightPx();
        for (SeparationChannelRaster ch : channels) {
            if (ch.widthPx() != width || ch.heightPx() != height) {
                throw new IllegalArgumentException(
                        "all channels must share the same pixel size; "
                                + ch.channelKey() + " is " + ch.widthPx() + "x" + ch.heightPx()
                                + " vs " + width + "x" + height
                );
            }
        }

        RotatedView view = rotate(width, height, geometry.rotationDegrees());
        UsableRect rect = usableRect(view.widthPx, view.heightPx, geometry);

        List<String> warnings = new ArrayList<>();
        if (extraWarnings != null) {
            warnings.addAll(extraWarnings);
        }
        if (rect.x0 > 0 || rect.x1 < view.widthPx || rect.y0 > 0 || rect.y1 < view.heightPx) {
            warnings.add(
                    "Área útil CPC: X[" + rect.x0 + ".." + rect.x1 + "] Y[" + rect.y0 + ".." + rect.y1
                            + "] px (márgenes laterales/pinza excluidos del promedio)."
            );
        }
        if (!sourceKind.isRipFaithful()) {
            warnings.add(
                    "Fuente PDF (PDFBox): aproximación sobre el arte de cliente; "
                            + "prioridad recomendada: 1-bit TIFF / CIP3 / JDF del RIP."
            );
        }

        List<ChannelZoneCoverage> out = new ArrayList<>(channels.size());
        for (SeparationChannelRaster ch : channels) {
            out.add(coverageForChannel(ch, view, rect, geometry));
        }

        boolean zone1Left = !geometry.reverseZoneOrder();
        return new ZoneCoverageResult(
                sourceKind,
                view.widthPx,
                view.heightPx,
                geometry.zones(),
                zone1Left,
                out,
                warnings
        );
    }

    private static ChannelZoneCoverage coverageForChannel(
            SeparationChannelRaster ch,
            RotatedView view,
            UsableRect rect,
            PressGeometry geometry
    ) {
        int zones = geometry.zones();
        double[] means = new double[zones];
        long[] counts = new long[zones];
        UsableBand band = new UsableBand(rect.x0, rect.x1);

        for (int y = rect.y0; y < rect.y1; y++) {
            for (int x = rect.x0; x < rect.x1; x++) {
                int src = mapToSource(x, y, view);
                float cov = ch.coverage01()[src];
                int zone = zoneIndex(x, band, zones, geometry.reverseZoneOrder());
                means[zone] += cov;
                counts[zone]++;
            }
        }

        double sum = 0;
        double min = 1;
        double max = 0;
        boolean any = false;
        for (int z = 0; z < zones; z++) {
            if (counts[z] == 0) {
                means[z] = 0;
                continue;
            }
            means[z] = clamp01(means[z] / counts[z]);
            sum += means[z];
            min = Math.min(min, means[z]);
            max = Math.max(max, means[z]);
            any = true;
        }
        double global = any ? sum / zones : 0;
        if (!any) {
            min = 0;
            max = 0;
        }
        return new ChannelZoneCoverage(
                ch.channelKey(),
                ch.displayName(),
                ch.spot(),
                means,
                global,
                min,
                max
        );
    }

    static int zoneIndex(int x, UsableBand band, int zones, boolean reverse) {
        int usable = band.x1 - band.x0;
        if (usable <= 0) {
            return 0;
        }
        int rel = x - band.x0;
        int z = (int) ((long) rel * zones / usable);
        if (z >= zones) {
            z = zones - 1;
        }
        if (z < 0) {
            z = 0;
        }
        return reverse ? (zones - 1 - z) : z;
    }

    /**
     * Rectángulo útil tras rotación: márgenes laterales (X) + pinza (Y desde 0).
     */
    static UsableRect usableRect(int widthPx, int heightPx, PressGeometry geometry) {
        UsableBand xBand = usableBand(widthPx, geometry);
        int y0 = 0;
        int y1 = heightPx;
        double gripper = geometry.gripperMarginMm();
        if (gripper > 0 && widthPx > 0 && heightPx > 1) {
            double sheetWidthMm = geometry.usableWidthMm() + 2.0 * geometry.sideMarginMm();
            if (sheetWidthMm > 0) {
                double sheetHeightMm = sheetWidthMm * (heightPx / (double) widthPx);
                if (sheetHeightMm > 0) {
                    // Cap ~45 % para no vaciar la plancha si el valor está mal cargado.
                    double gripperFrac = Math.min(0.45, gripper / sheetHeightMm);
                    y0 = (int) Math.floor(gripperFrac * heightPx);
                    if (y0 >= y1 - 1) {
                        y0 = 0;
                    }
                }
            }
        }
        return new UsableRect(xBand.x0, xBand.x1, y0, y1);
    }

    static UsableBand usableBand(int widthPx, PressGeometry geometry) {
        if (widthPx < 1) {
            throw new IllegalArgumentException("widthPx invalid");
        }
        double usableMm = geometry.usableWidthMm();
        double side = geometry.sideMarginMm();
        // Márgenes laterales simétricos en mm → fracción del ancho de pliego (usable + 2·side).
        double totalMm = usableMm + 2.0 * side;
        if (!(totalMm > 0)) {
            return new UsableBand(0, widthPx);
        }
        double leftFrac = side / totalMm;
        double rightFrac = side / totalMm;
        int x0 = (int) Math.floor(leftFrac * widthPx);
        int x1 = widthPx - (int) Math.floor(rightFrac * widthPx);
        if (x1 <= x0) {
            x0 = 0;
            x1 = widthPx;
        }
        return new UsableBand(x0, x1);
    }

    static RotatedView rotate(int width, int height, int degrees) {
        return switch (degrees) {
            case 90, 270 -> new RotatedView(height, width, degrees, width, height);
            default -> new RotatedView(width, height, degrees, width, height);
        };
    }

    /**
     * Coordenadas imagen con Y hacia abajo. 90° CW: {@code (sx,sy) → (H-1-sy, sx)}.
     */
    static int mapToSource(int x, int y, RotatedView view) {
        int srcW = view.sourceWidthPx;
        int srcH = view.sourceHeightPx;
        return switch (view.degrees) {
            case 90 -> {
                // dest W=srcH, H=srcW; dest(x,y) ← src(y, srcH-1-x)
                int sx = y;
                int sy = srcH - 1 - x;
                yield sy * srcW + sx;
            }
            case 180 -> {
                int sx = srcW - 1 - x;
                int sy = srcH - 1 - y;
                yield sy * srcW + sx;
            }
            case 270 -> {
                // dest W=srcH, H=srcW; dest(x,y) ← src(srcW-1-y, x)
                int sx = srcW - 1 - y;
                int sy = x;
                yield sy * srcW + sx;
            }
            default -> y * srcW + x;
        };
    }

    static double clamp01(double v) {
        if (v < 0) {
            return 0;
        }
        if (v > 1) {
            return 1;
        }
        return v;
    }

    record RotatedView(int widthPx, int heightPx, int degrees, int sourceWidthPx, int sourceHeightPx) {
    }

    record UsableBand(int x0, int x1) {
    }

    record UsableRect(int x0, int x1, int y0, int y1) {
    }
}
