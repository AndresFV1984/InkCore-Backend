package com.inkcore.infrastructure.out.inkpreset;

import com.inkcore.domain.inkpreset.coverage.OneBitTiffCoverageAdapter;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lee TIFF de separación (1-bit o gris) del RIP/CTP.
 * Escala vía {@link OneBitTiffCoverageAdapter} (declarada 0/1 o 0/255 ImageIO).
 * Polaridad: borde de plancha (papel) o PhotometricInterpretation; no histograma global.
 * <p>
 * Planchas CTP a 2400 dpi se leen con subsample para evitar OOM.
 */
public final class OneBitTiffSeparationSource implements PresetSeparationSourcePort {

    /** Lado máximo del raster usado para cobertura por zona (no hace falta resolución CTP). */
    static final int MAX_COVERAGE_EDGE_PX = 2500;

    /** Preferir "(C)", "(M)", "(Y)", "(K)" del RIP frente a tokens sueltos del nombre de montaje. */
    private static final Pattern PAREN_PROCESS = Pattern.compile(
            "\\(\\s*([cmyk])\\s*\\)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PROCESS_TOKEN = Pattern.compile(
            "(?:^|[\\s.\\-_()/\\\\\\[])([cmyk])(?:$|[\\s.\\-_()/\\\\\\]]|\\d)",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public PresetSourceKind kind() {
        return PresetSourceKind.ONE_BIT_TIFF;
    }

    @Override
    public boolean supports(Path file, String contentTypeHint) {
        if (file == null) {
            return false;
        }
        String name = file.getFileName() == null ? "" : file.getFileName().toString().toLowerCase(Locale.ROOT);
        String ct = contentTypeHint == null ? "" : contentTypeHint.toLowerCase(Locale.ROOT);
        return name.endsWith(".tif") || name.endsWith(".tiff")
                || ct.contains("tiff") || ct.contains("image/tif");
    }

    @Override
    public LoadedSeparations load(Path file, LoadOptions options) throws Exception {
        LoadOptions opts = options == null ? LoadOptions.defaults() : options;
        List<SeparationChannelRaster> channels = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        try (ImageInputStream iis = ImageIO.createImageInputStream(Files.newInputStream(file))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException("No ImageIO reader for TIFF: " + file);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, false, false);
                int pages = reader.getNumImages(true);
                for (int i = 0; i < pages; i++) {
                    int nativeW = reader.getWidth(i);
                    int nativeH = reader.getHeight(i);
                    int subsample = coverageSubsample(nativeW, nativeH);
                    if (subsample > 1) {
                        warnings.add(
                                "TIFF CTP downsample "
                                        + nativeW + "x" + nativeH
                                        + " → subsample " + subsample
                                        + " (cobertura por zona; no afecta plancha CTP)."
                        );
                    }
                    ImageReadParam param = reader.getDefaultReadParam();
                    if (subsample > 1) {
                        param.setSourceSubsampling(subsample, subsample, 0, 0);
                    }
                    BufferedImage img = reader.read(i, param);
                    TiffPageMeta meta = readTiffPageMeta(reader, i);
                    String channelLabel = resolveChannelName(file, opts.originalFileName(), meta.inkName(), i);
                    channels.add(fromImage(
                            img,
                            channelLabel,
                            i > 3 || looksLikeSpot(channelLabel),
                            meta.photometricInterpretation()
                    ));
                }
            } finally {
                reader.dispose();
            }
        }
        if (channels.isEmpty()) {
            throw new IllegalArgumentException("TIFF sin páginas de separación: " + file);
        }
        if (channels.size() == 1) {
            warnings.add("TIFF con un solo canal; indique separaciones C/M/Y/K/SPOT del RIP si aplica.");
        }
        return new LoadedSeparations(PresetSourceKind.ONE_BIT_TIFF, channels, warnings, Optional.empty());
    }

    static int coverageSubsample(int width, int height) {
        int maxEdge = Math.max(width, height);
        if (maxEdge <= MAX_COVERAGE_EDGE_PX) {
            return 1;
        }
        int subsample = (int) Math.ceil(maxEdge / (double) MAX_COVERAGE_EDGE_PX);
        return Math.max(1, subsample);
    }

    static SeparationChannelRaster fromImage(BufferedImage img, String channelKey, boolean spotHint) {
        return fromImage(img, channelKey, spotHint, null);
    }

    static SeparationChannelRaster fromImage(
            BufferedImage img,
            String channelKey,
            boolean spotHint,
            Integer photometricInterpretation
    ) {
        int w = img.getWidth();
        int h = img.getHeight();
        Raster raster = img.getRaster();
        boolean inkIsDark = detectInkIsDark(raster, w, h, photometricInterpretation);
        float[] cov = new float[w * h];
        int idx = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                cov[idx] = OneBitTiffCoverageAdapter.sampleToInk01(
                        channelKey, idx + 1, raster.getSampleDouble(x, y, 0), inkIsDark
                );
                idx++;
            }
        }
        boolean spot = spotHint || looksLikeSpot(channelKey);
        String key = normalizeProcessKey(channelKey);
        String display = processDisplayName(key, channelKey);
        return new SeparationChannelRaster(key, display, spot && !isProcess(key), w, h, cov);
    }

    /**
     * Polaridad: prioriza el marco de la plancha (casi siempre papel) para no invertir
     * coberturas altas. Si el marco es ambiguo, usa PhotometricInterpretation.
     */
    static boolean detectInkIsDark(Raster raster, int w, int h, Integer photometricInterpretation) {
        BorderPolarity border = sampleBorderPolarity(raster, w, h);
        if (border.confident) {
            // Marco mayormente claro → papel claro → tinta oscura.
            return border.light >= border.dark;
        }
        if (photometricInterpretation != null) {
            // 0 = WhiteIsZero (0=blanco). ImageIO/TwelveMonkeys suele entregar 0=negro en el raster.
            // Si WhiteIsZero y el marco no ayudó, asumir tinta=oscuro (convención de pantalla).
            // 1 = BlackIsZero → 0=negro=tinta.
            return true;
        }
        return border.light >= border.dark;
    }

    private static BorderPolarity sampleBorderPolarity(Raster raster, int w, int h) {
        long dark = 0;
        long light = 0;
        int border = Math.max(2, Math.min(w, h) / 40);
        int step = Math.max(1, Math.min(w, h) / 128);
        for (int y = 0; y < h; y += step) {
            boolean edgeRow = y < border || y >= h - border;
            for (int x = 0; x < w; x += step) {
                boolean edgeCol = x < border || x >= w - border;
                if (!edgeRow && !edgeCol) {
                    continue;
                }
                double sample = raster.getSampleDouble(x, y, 0);
                double reflectance = sample <= 1.0 ? sample : sample / 255.0;
                if (reflectance < 0.5) {
                    dark++;
                } else {
                    light++;
                }
            }
        }
        long total = dark + light;
        // Confianza: marco con señal y no 45–55 % (empate).
        boolean confident = total >= 16;
        if (confident && total > 0) {
            double lightRatio = light / (double) total;
            confident = lightRatio <= 0.45 || lightRatio >= 0.55;
        }
        return new BorderPolarity(dark, light, confident);
    }

    private record BorderPolarity(long dark, long light, boolean confident) {
    }

    static String resolveChannelName(Path file, String imageDescription, int index) {
        return resolveChannelName(file, null, imageDescription, index);
    }

    static String resolveChannelName(Path file, String originalFileName, String imageDescription, int index) {
        String fromMeta = detectProcessOrSpot(imageDescription);
        if (fromMeta != null) {
            return fromMeta;
        }
        String fromOriginal = detectProcessOrSpot(originalFileName);
        if (fromOriginal != null) {
            return fromOriginal;
        }
        String base = file.getFileName() == null ? "CH" : file.getFileName().toString();
        String fromName = detectProcessOrSpot(base);
        if (fromName != null) {
            return fromName;
        }
        return index == 0 ? "C" : index == 1 ? "M" : index == 2 ? "Y" : index == 3 ? "K" : "SPOT-" + (index + 1);
    }

    /** @deprecated use {@link #resolveChannelName(Path, String, int)} */
    static String channelName(Path file, int index) {
        return resolveChannelName(file, null, index);
    }

    static String detectProcessOrSpot(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("cyan") || lower.contains("cian")) {
            return "C";
        }
        if (lower.contains("magenta")) {
            return "M";
        }
        if (lower.contains("yellow") || lower.contains("amarillo")) {
            return "Y";
        }
        if (lower.contains("black") || lower.contains("key") || lower.contains("negro")) {
            return "K";
        }
        Matcher paren = PAREN_PROCESS.matcher(raw);
        if (paren.find()) {
            return paren.group(1).toUpperCase(Locale.ROOT);
        }
        // Varios tokens (p. ej. "montaje-M__C_00"): el canal del RIP suele ir al final.
        Matcher token = PROCESS_TOKEN.matcher(raw);
        String last = null;
        while (token.find()) {
            last = token.group(1).toUpperCase(Locale.ROOT);
        }
        if (last != null) {
            return last;
        }
        if (lower.contains("pantone") || lower.contains("spot")) {
            return raw.replaceAll("(?i)\\.tiff?", "").trim();
        }
        return null;
    }

    private static TiffPageMeta readTiffPageMeta(ImageReader reader, int imageIndex) {
        String inkName = null;
        Integer photometric = null;
        try {
            IIOMetadata metadata = reader.getImageMetadata(imageIndex);
            if (metadata == null) {
                return new TiffPageMeta(null, null);
            }
            String[] formatNames = metadata.getMetadataFormatNames();
            if (formatNames == null) {
                return new TiffPageMeta(null, null);
            }
            for (String format : formatNames) {
                try {
                    org.w3c.dom.Node root = metadata.getAsTree(format);
                    if (inkName == null || inkName.isBlank()) {
                        inkName = readTiffFieldValue(root, "ImageDescription");
                        if (inkName == null || inkName.isBlank()) {
                            inkName = readTiffFieldValue(root, "PageName");
                        }
                    }
                    if (photometric == null) {
                        String photo = readTiffFieldValue(root, "PhotometricInterpretation");
                        if (photo != null && !photo.isBlank()) {
                            try {
                                photometric = Integer.parseInt(photo.trim());
                            } catch (NumberFormatException ignored) {
                                // ignore
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // Probar siguiente formato de metadatos.
                }
            }
        } catch (Exception ignored) {
            return new TiffPageMeta(null, null);
        }
        return new TiffPageMeta(
                inkName == null || inkName.isBlank() ? null : inkName.trim(),
                photometric
        );
    }

    /**
     * TwelveMonkeys expone {@code TIFFField name=ImageDescription} con el valor en un hijo
     * {@code TIFFAscii value=Cyan}, no en el mismo nodo.
     */
    static String readTiffFieldValue(org.w3c.dom.Node node, String fieldName) {
        if (node == null || fieldName == null) {
            return null;
        }
        if ("TIFFField".equalsIgnoreCase(node.getNodeName()) && node.hasAttributes()) {
            org.w3c.dom.Node nameAttr = node.getAttributes().getNamedItem("name");
            if (nameAttr != null && fieldName.equalsIgnoreCase(nameAttr.getNodeValue())) {
                String nested = findFirstValueAttribute(node);
                if (nested != null && !nested.isBlank()) {
                    return nested.trim();
                }
            }
        }
        // Formato genérico / otros lectores
        if (fieldName.equalsIgnoreCase(node.getNodeName())) {
            String text = node.getTextContent();
            if (text != null && !text.isBlank()) {
                return text.trim();
            }
        }
        if (node.hasAttributes()) {
            org.w3c.dom.NamedNodeMap attrs = node.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                org.w3c.dom.Node attr = attrs.item(i);
                if ("name".equalsIgnoreCase(attr.getNodeName())
                        && fieldName.equalsIgnoreCase(attr.getNodeValue())) {
                    org.w3c.dom.Node value = attrs.getNamedItem("value");
                    if (value != null && value.getNodeValue() != null && !value.getNodeValue().isBlank()) {
                        return value.getNodeValue().trim();
                    }
                }
                if (fieldName.equalsIgnoreCase(attr.getNodeName()) && attr.getNodeValue() != null) {
                    return attr.getNodeValue().trim();
                }
            }
        }
        for (org.w3c.dom.Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            String found = readTiffFieldValue(child, fieldName);
            if (found != null && !found.isBlank()) {
                return found;
            }
        }
        return null;
    }

    private static String findFirstValueAttribute(org.w3c.dom.Node node) {
        if (node == null) {
            return null;
        }
        if (node.hasAttributes()) {
            org.w3c.dom.Node value = node.getAttributes().getNamedItem("value");
            if (value != null && value.getNodeValue() != null && !value.getNodeValue().isBlank()) {
                return value.getNodeValue();
            }
        }
        for (org.w3c.dom.Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            String found = findFirstValueAttribute(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static boolean looksLikeSpot(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains("pantone") || n.contains("spot") || n.startsWith("spot-");
    }

    private static boolean isProcess(String key) {
        return key.equals("C") || key.equals("M") || key.equals("Y") || key.equals("K");
    }

    private static String normalizeProcessKey(String channelKey) {
        String k = channelKey.trim().toUpperCase(Locale.ROOT);
        return switch (k) {
            case "CYAN", "CIAN", "C" -> "C";
            case "MAGENTA", "M" -> "M";
            case "YELLOW", "AMARILLO", "Y" -> "Y";
            case "BLACK", "KEY", "NEGRO", "K" -> "K";
            default -> channelKey.trim();
        };
    }

    private static String processDisplayName(String key, String fallback) {
        return switch (key) {
            case "C" -> "Cyan";
            case "M" -> "Magenta";
            case "Y" -> "Yellow";
            case "K" -> "Black";
            default -> fallback;
        };
    }

    private record TiffPageMeta(String inkName, Integer photometricInterpretation) {
    }
}
