package com.inkcore.domain.inkpreset.coverage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lector de {@code /HDMZoneCoverageValue} por bloque de separación.
 * <p>
 * Escala: configurable ({@link DeclaredCoverageScale}); por defecto porcentaje 0–100
 * (fixture sintético). Un PPF real puede requerir {@code UINT8_0_255} o {@code FRACTION_0_1}.
 * No se infiere la escala por el máximo de la lista.
 * <p>
 * Spot: solo {@code /CIP3InkType /Spot} (no por formato del nombre Pantone/PMS).
 * Orientación: {@code /CIP3AdmSheetLay /Left|/Right}.
 * Pendiente de validar con un PPF real del taller de CTP.
 */
public final class SyntheticHdmPpfCoverageSource implements CoverageSource {

    private static final Pattern SEPARATION_BLOCK = Pattern.compile(
            "CIP3BeginSeparation(.*?)CIP3EndSeparation",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );
    private static final Pattern INK_NAME = Pattern.compile(
            "/CIP3InkName\\s*\\(([^)]*)\\)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern INK_TYPE = Pattern.compile(
            "/CIP3InkType\\s*/(\\w+)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern HDM_ZONE = Pattern.compile(
            "/HDMZoneCoverageValue\\s*\\[([^\\]]+)\\]",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern ADM_NAMES = Pattern.compile(
            "/CIP3AdmSeparationNames\\s*\\[([^\\]]+)\\]",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SHEET_LAY = Pattern.compile(
            "/CIP3AdmSheetLay\\s*/(\\w+)",
            Pattern.CASE_INSENSITIVE
    );
    /** Opcional en el propio PPF: percent | uint8 | fraction */
    private static final Pattern FILE_SCALE = Pattern.compile(
            "/(?:InkCoreCoverageScale|CIP3CoverageScale)\\s*\\(([^)]+)\\)",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public String id() {
        return "hdm-ppf-zone-coverage";
    }

    @Override
    public DeclaredCoverageScale declaredScale() {
        return DeclaredCoverageScale.PERCENT_0_100;
    }

    @Override
    public boolean supports(Path file, String contentTypeHint) {
        if (file == null) {
            return false;
        }
        String name = file.getFileName() == null ? "" : file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".ppf") || name.endsWith(".cip3");
    }

    @Override
    public CoverageSheet load(Path file) throws Exception {
        return load(file, DeclaredCoverageScale.PERCENT_0_100);
    }

    public CoverageSheet load(Path file, DeclaredCoverageScale configuredScale) throws Exception {
        String text = Files.readString(file, StandardCharsets.ISO_8859_1);
        List<String> warnings = new ArrayList<>();

        DeclaredCoverageScale scale = resolveScale(text, configuredScale, warnings);
        boolean zone1OnSheetLeft = resolveSheetLayLeft(text, warnings);

        warnings.add(
                "PPF /HDMZoneCoverageValue · escala=" + scale.name()
                        + " (fullScale=" + scale.fullScale() + ") · SheetLay="
                        + (zone1OnSheetLeft ? "Left" : "Right")
                        + ". Pendiente de validar con un PPF real del taller de CTP."
        );

        List<String> admNames = parseAdmNames(text);
        List<SeparationCoverage> separations = new ArrayList<>();
        Matcher blocks = SEPARATION_BLOCK.matcher(text);
        int index = 0;
        while (blocks.find()) {
            String body = blocks.group(1);
            String inkName = firstGroup(INK_NAME, body);
            String inkType = firstGroup(INK_TYPE, body);
            if (inkName == null || inkName.isBlank()) {
                inkName = index < admNames.size() ? admNames.get(index) : null;
            }
            if (inkName == null || inkName.isBlank()) {
                inkName = "SPOT-" + (index + 1);
                warnings.add(
                        "Separación " + (index + 1)
                                + ": sin /CIP3InkName; se usa respaldo '" + inkName + "'."
                );
            }
            // Spot SOLO por CIP3InkType — no por "PANTONE"/"PMS" en el nombre.
            boolean spot;
            if (inkType == null || inkType.isBlank()) {
                spot = false;
                warnings.add(
                        "Separación '" + inkName.trim()
                                + "': sin /CIP3InkType; se asume Process."
                );
            } else {
                spot = inkType.equalsIgnoreCase("Spot");
            }
            String channelKey = toChannelKey(inkName, index);

            Matcher hdm = HDM_ZONE.matcher(body);
            if (!hdm.find()) {
                warnings.add(
                        "Sin datos de cobertura para esta tinta: '" + inkName
                                + "' (falta /HDMZoneCoverageValue)."
                );
                separations.add(SeparationCoverage.missing(channelKey, inkName.trim(), spot));
                index++;
                continue;
            }
            double[] raw = parseDoubles(hdm.group(1));
            if (raw.length == 0) {
                warnings.add("Sin datos de cobertura para esta tinta: '" + inkName + "' (lista vacía).");
                separations.add(SeparationCoverage.missing(channelKey, inkName.trim(), spot));
                index++;
                continue;
            }
            double[] coverage01 = new double[raw.length];
            for (int z = 0; z < raw.length; z++) {
                coverage01[z] = CoverageNormalization.toCoverage01(
                        inkName.trim(),
                        z + 1,
                        raw[z],
                        scale
                );
            }
            separations.add(SeparationCoverage.of(channelKey, inkName.trim(), spot, coverage01));
            index++;
        }

        if (separations.isEmpty()) {
            throw new IllegalArgumentException(
                    "PPF sin bloques CIP3BeginSeparation /HDMZoneCoverageValue. "
                            + "Pendiente de validar con un PPF real del taller de CTP."
            );
        }
        return new CoverageSheet(separations, warnings, scale, zone1OnSheetLeft);
    }

    static DeclaredCoverageScale resolveScale(
            String text,
            DeclaredCoverageScale configured,
            List<String> warnings
    ) {
        DeclaredCoverageScale fromFile = parseFileScale(text);
        if (fromFile != null) {
            if (configured != null && configured != fromFile) {
                warnings.add(
                        "Escala en archivo (" + fromFile.name()
                                + ") prevalece sobre la configurada (" + configured.name() + ")."
                );
            }
            return fromFile;
        }
        return configured == null ? DeclaredCoverageScale.PERCENT_0_100 : configured;
    }

    static DeclaredCoverageScale parseFileScale(String text) {
        Matcher m = FILE_SCALE.matcher(text);
        if (!m.find()) {
            return null;
        }
        String token = m.group(1).trim().toLowerCase(Locale.ROOT);
        return switch (token) {
            case "percent", "percentage", "0-100", "100", "pct" -> DeclaredCoverageScale.PERCENT_0_100;
            case "uint8", "8bit", "0-255", "255" -> DeclaredCoverageScale.UINT8_0_255;
            case "fraction", "unit", "0-1", "1" -> DeclaredCoverageScale.FRACTION_0_1;
            default -> null;
        };
    }

    static boolean resolveSheetLayLeft(String text, List<String> warnings) {
        Matcher m = SHEET_LAY.matcher(text);
        if (!m.find()) {
            warnings.add("Sin /CIP3AdmSheetLay; se asume /Left (zona 1 a la izquierda de la hoja).");
            return true;
        }
        String lay = m.group(1).trim();
        if (lay.equalsIgnoreCase("Left")) {
            return true;
        }
        if (lay.equalsIgnoreCase("Right")) {
            return false;
        }
        warnings.add("CIP3AdmSheetLay '/" + lay + "' no reconocido; se asume /Left.");
        return true;
    }

    private static List<String> parseAdmNames(String text) {
        Matcher m = ADM_NAMES.matcher(text);
        if (!m.find()) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        Matcher paren = Pattern.compile("\\(([^)]*)\\)").matcher(m.group(1));
        while (paren.find()) {
            names.add(paren.group(1).trim());
        }
        return names;
    }

    private static String firstGroup(Pattern p, String body) {
        Matcher m = p.matcher(body);
        return m.find() ? m.group(1).trim() : null;
    }

    private static String toChannelKey(String inkName, int index) {
        String n = inkName.trim().toLowerCase(Locale.ROOT);
        if (n.equals("c") || n.equals("cyan")) return "C";
        if (n.equals("m") || n.equals("magenta")) return "M";
        if (n.equals("y") || n.equals("yellow")) return "Y";
        if (n.equals("k") || n.equals("black") || n.equals("key")) return "K";
        // Proceso CMYK por posición si el nombre no es canónico.
        if (index == 0) return "C";
        if (index == 1) return "M";
        if (index == 2) return "Y";
        if (index == 3) return "K";
        return inkName.trim();
    }

    private static double[] parseDoubles(String body) {
        String[] parts = body.trim().split("[\\s]+");
        List<Double> vals = new ArrayList<>();
        for (String p : parts) {
            if (p.isBlank()) continue;
            try {
                vals.add(Double.parseDouble(p));
            } catch (NumberFormatException ignored) {
                // skip
            }
        }
        return vals.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
