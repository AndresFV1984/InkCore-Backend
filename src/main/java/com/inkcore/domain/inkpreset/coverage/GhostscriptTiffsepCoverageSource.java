package com.inkcore.domain.inkpreset.coverage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Adaptador de separaciones 8-bit como las que produce Ghostscript {@code tiffsep}.
 * Escala declarada: {@link DeclaredCoverageScale#UINT8_0_255} (dividir entre 255).
 * <p>
 * No invoca Ghostscript aquí: consume TIFF/PNG 8-bit ya separados (salida de tiffsep
 * o fixtures sintéticos). Polaridad: tinta = píxeles oscuros (fondo claro).
 */
public final class GhostscriptTiffsepCoverageSource implements CoverageSource {

    private final int zones;

    public GhostscriptTiffsepCoverageSource(int zones) {
        if (zones < 1) {
            throw new IllegalArgumentException("zones must be >= 1");
        }
        this.zones = zones;
    }

    @Override
    public String id() {
        return "ghostscript-tiffsep-8bit";
    }

    @Override
    public DeclaredCoverageScale declaredScale() {
        return DeclaredCoverageScale.UINT8_0_255;
    }

    @Override
    public boolean supports(Path file, String contentTypeHint) {
        if (file == null) {
            return false;
        }
        if (Files.isDirectory(file)) {
            return true;
        }
        String name = file.getFileName() == null ? "" : file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".tif") || name.endsWith(".tiff") || name.endsWith(".png");
    }

    @Override
    public CoverageSheet load(Path file) throws Exception {
        List<Path> images = listSeparationImages(file);
        if (images.isEmpty()) {
            throw new IllegalArgumentException(
                    "tiffsep: no hay imágenes 8-bit de separación en " + file
            );
        }
        List<String> warnings = new ArrayList<>();
        warnings.add(
                "Adaptador tiffsep 8-bit (escala /255, polaridad tinta=oscuro). "
                        + "Pendiente de validar polaridad con salida real de Ghostscript en taller."
        );
        List<SeparationCoverage> separations = new ArrayList<>();
        int index = 0;
        for (Path imgPath : images) {
            BufferedImage img = ImageIO.read(imgPath.toFile());
            if (img == null) {
                throw new IllegalArgumentException("No se pudo leer separación: " + imgPath);
            }
            String label = imgPath.getFileName().toString();
            String channelKey = channelKeyFromName(label, index);
            boolean spot = !isProcess(channelKey);
            Raster raster = img.getRaster();
            float[] pixels = EightBitRasterCoverageAdapter.rasterToCoverage01(
                    channelKey, raster, img.getWidth(), img.getHeight(), true
            );
            double[] zoneMeans = averageZones(pixels, img.getWidth(), img.getHeight(), zones);
            separations.add(SeparationCoverage.of(
                    channelKey,
                    displayName(channelKey, label),
                    spot,
                    zoneMeans
            ));
            index++;
        }
        return new CoverageSheet(separations, warnings);
    }

    private static List<Path> listSeparationImages(Path file) throws Exception {
        if (Files.isDirectory(file)) {
            try (Stream<Path> stream = Files.list(file)) {
                return stream
                        .filter(Files::isRegularFile)
                        .filter(p -> {
                            String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                            return n.endsWith(".tif") || n.endsWith(".tiff") || n.endsWith(".png");
                        })
                        .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                        .toList();
            }
        }
        return List.of(file);
    }

    private static double[] averageZones(float[] pixels, int width, int height, int zones) {
        double[] sums = new double[zones];
        long[] counts = new long[zones];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int zone = (int) ((long) x * zones / width);
                if (zone >= zones) {
                    zone = zones - 1;
                }
                sums[zone] += pixels[y * width + x];
                counts[zone]++;
            }
        }
        double[] means = new double[zones];
        for (int z = 0; z < zones; z++) {
            means[z] = counts[z] == 0 ? 0 : sums[z] / counts[z];
        }
        return means;
    }

    private static String channelKeyFromName(String fileName, int index) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.contains("cyan") || lower.matches(".*[.\\-_]c([.\\-_]|$).*")) return "C";
        if (lower.contains("magenta") || lower.matches(".*[.\\-_]m([.\\-_]|$).*")) return "M";
        if (lower.contains("yellow") || lower.matches(".*[.\\-_]y([.\\-_]|$).*")) return "Y";
        if (lower.contains("black") || lower.contains("key") || lower.matches(".*[.\\-_]k([.\\-_]|$).*")) {
            return "K";
        }
        if (lower.contains("pantone")) {
            return fileName.replaceAll("(?i)\\.(tif|tiff|png)$", "").trim();
        }
        return switch (index) {
            case 0 -> "C";
            case 1 -> "M";
            case 2 -> "Y";
            case 3 -> "K";
            default -> fileName.replaceAll("(?i)\\.(tif|tiff|png)$", "");
        };
    }

    private static boolean isProcess(String key) {
        return key.equals("C") || key.equals("M") || key.equals("Y") || key.equals("K");
    }

    private static String displayName(String channelKey, String fileName) {
        return switch (channelKey) {
            case "C" -> "Cyan";
            case "M" -> "Magenta";
            case "Y" -> "Yellow";
            case "K" -> "Black";
            default -> fileName.replaceAll("(?i)\\.(tif|tiff|png)$", "");
        };
    }
}
