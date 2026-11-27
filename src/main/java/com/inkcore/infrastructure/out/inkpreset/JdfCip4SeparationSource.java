package com.inkcore.infrastructure.out.inkpreset;

import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * JDF/CIP4: busca atributos/elementos de cobertura por zona (InkZone / Coverage).
 */
public final class JdfCip4SeparationSource implements PresetSeparationSourcePort {

    @Override
    public PresetSourceKind kind() {
        return PresetSourceKind.JDF_CIP4;
    }

    @Override
    public boolean supports(Path file, String contentTypeHint) {
        if (file == null) {
            return false;
        }
        String name = file.getFileName() == null ? "" : file.getFileName().toString().toLowerCase(Locale.ROOT);
        String ct = contentTypeHint == null ? "" : contentTypeHint.toLowerCase(Locale.ROOT);
        return name.endsWith(".jdf") || name.endsWith(".jmf")
                || ct.contains("jdf") || ct.contains("cip4");
    }

    @Override
    public LoadedSeparations load(Path file, LoadOptions options) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = dbf.newDocumentBuilder().parse(file.toFile());
        List<String> warnings = new ArrayList<>();
        warnings.add("JDF/CIP4: extracción best-effort de coberturas por zona.");

        List<SeparationChannelRaster> channels = new ArrayList<>();
        NodeList all = doc.getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) {
            Node n = all.item(i);
            if (n.getAttributes() == null) continue;
            String local = n.getLocalName() == null ? n.getNodeName() : n.getLocalName();
            if (!local.toLowerCase(Locale.ROOT).contains("inkzone")
                    && !local.toLowerCase(Locale.ROOT).contains("zonecoverage")) {
                continue;
            }
            Node cov = n.getAttributes().getNamedItem("Coverage");
            if (cov == null) {
                cov = n.getAttributes().getNamedItem("ZoneCoverage");
            }
            Node ink = n.getAttributes().getNamedItem("InkName");
            if (ink == null) {
                ink = n.getAttributes().getNamedItem("Name");
            }
            if (cov == null) continue;
            double[] zones = parseList(cov.getNodeValue());
            if (zones.length == 0) continue;
            String key = ink != null ? ink.getNodeValue().trim() : "CH-" + (channels.size() + 1);
            boolean spot = !(key.equalsIgnoreCase("Cyan") || key.equalsIgnoreCase("C")
                    || key.equalsIgnoreCase("Magenta") || key.equalsIgnoreCase("M")
                    || key.equalsIgnoreCase("Yellow") || key.equalsIgnoreCase("Y")
                    || key.equalsIgnoreCase("Black") || key.equalsIgnoreCase("K"));
            // Escala declarada: Coverage como porcentaje 0–100 → /100.
            // Pendiente de validar con un PPF/JDF real del taller de CTP.
            channels.add(Cip3PpfSeparationSource.percentZonesToRaster(
                    normalize(key), normalize(key), spot, zones));
        }
        if (channels.isEmpty()) {
            throw new IllegalArgumentException(
                    "JDF sin datos de ink zone/coverage reconocibles. Use TIFF 1-bit o CIP3/PPF."
            );
        }
        return new LoadedSeparations(PresetSourceKind.JDF_CIP4, channels, warnings, Optional.empty());
    }

    private static String normalize(String key) {
        return switch (key.trim().toUpperCase(Locale.ROOT)) {
            case "CYAN", "C" -> "C";
            case "MAGENTA", "M" -> "M";
            case "YELLOW", "Y" -> "Y";
            case "BLACK", "K" -> "K";
            default -> key.trim();
        };
    }

    private static double[] parseList(String raw) {
        String[] parts = raw.trim().split("[,;\\s]+");
        List<Double> vals = new ArrayList<>();
        for (String p : parts) {
            if (p.isBlank()) continue;
            try {
                vals.add(Double.parseDouble(p));
            } catch (NumberFormatException ignored) {
            }
        }
        return vals.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
