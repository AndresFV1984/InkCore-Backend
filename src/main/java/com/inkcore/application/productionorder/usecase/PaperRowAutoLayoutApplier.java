package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.companysettings.model.CompanySettings;
import com.inkcore.domain.companysettings.ports.out.CompanySettingsRepositoryPort;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.service.CutChargeCalculator;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import com.inkcore.domain.paper.model.Paper;
import com.inkcore.domain.paper.service.SheetLayoutCalculator;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.PaperRowLayoutMode;
import com.inkcore.domain.productionorder.model.Plate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Modo AUTO de Corte: calcula los tamaños por pliego con el formato del papel y el tamaño hoja
 * que Preprensa registró en la plancha, descontando el refile de Configuración. El corte se cobra
 * por tramos acumulados de Tarifas de corte ({@link #charge}), con el tipo de papel, la unidad de
 * empaque del proveedor y los pliegos del registro. Deja el resultado congelado en la fila (snapshot).
 */
@Component
public class PaperRowAutoLayoutApplier {

    static final String AUTO_LAYOUT_NAME = "Automático";

    /** Mensaje cuando no hay tipo ni empaque para calcular (papel fuera del catálogo activo). */
    static final String PAPER_UNAVAILABLE =
            "Este papel ya no está en el catálogo de papeles activos. Elige otro papel para calcular el corte.";

    private final CutRateRepositoryPort cutRateRepository;
    private final CompanySettingsRepositoryPort companySettingsRepository;
    private final PaperTypeRepositoryPort paperTypeRepository;

    @Autowired
    public PaperRowAutoLayoutApplier(
            CutRateRepositoryPort cutRateRepository,
            CompanySettingsRepositoryPort companySettingsRepository,
            PaperTypeRepositoryPort paperTypeRepository
    ) {
        this.cutRateRepository = cutRateRepository;
        this.companySettingsRepository = companySettingsRepository;
        this.paperTypeRepository = paperTypeRepository;
    }

    /** Compatibilidad (pruebas): sin nombres de tipo de papel en los mensajes. */
    public PaperRowAutoLayoutApplier(
            CutRateRepositoryPort cutRateRepository,
            CompanySettingsRepositoryPort companySettingsRepository
    ) {
        this(cutRateRepository, companySettingsRepository, null);
    }

    /**
     * Calcula los tamaños por pliego del modo AUTO.
     *
     * @return true si hay que cobrar corte (el tamaño hoja no es el pliego completo)
     */
    public boolean apply(String companyId, Paper paper, Plate plate, PaperRow row) {
        BigDecimal sheetWidth = plate.getSheetWidthCm();
        BigDecimal sheetHeight = plate.getSheetHeightCm();
        if (!isPositive(sheetWidth) || !isPositive(sheetHeight)) {
            throw new ProductionOrderBusinessRuleException(
                    "La plancha no tiene tamaño hoja en Preprensa. Registre el ancho y el alto del tamaño hoja "
                            + "o elija un despiece manual."
            );
        }

        // Configuración guarda el refile en mm; el cálculo de pliego trabaja en cm.
        BigDecimal trimMm = companySettingsRepository.findByCompanyId(companyId)
                .orElseGet(() -> CompanySettings.defaults(companyId))
                .getCutTrimMm();
        BigDecimal trimCm = trimMm == null ? null : trimMm.movePointLeft(1);

        SheetLayoutCalculator.Result layout = SheetLayoutCalculator.calculate(
                paper.getWidth(), paper.getHeight(), paper.getUnit(), sheetWidth, sheetHeight, trimCm);
        if (!layout.fits()) {
            throw new ProductionOrderBusinessRuleException(
                    "El tamaño hoja " + formatCm(sheetWidth) + " × " + formatCm(sheetHeight) + " cm no cabe en el pliego "
                            + paper.getName() + " " + formatSize(paper.getWidth(), paper.getHeight(), paper.getUnit())
                            + describeTrim(trimCm) + "."
            );
        }

        row.setLayoutMode(PaperRowLayoutMode.AUTO);
        row.setCutLayoutId(null);
        row.setCutLayoutName(AUTO_LAYOUT_NAME);
        row.setCutLayoutSize(formatSize(sheetWidth, sheetHeight, "cm"));
        row.setPiecesPerSheet(layout.sizesPerSheet());
        row.setPiecesPerSheetSnapshot(layout.sizesPerSheet());
        row.setTrimMmSnapshot(trimMm);

        row.setCutBreakdown(null);
        row.setCutPaperTypeId(null);
        if (!layout.cutRequired()) {
            // El tamaño es el mismo pliego: no hay corte que cobrar.
            row.setCutRateId(null);
            row.setCutValue(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            return false;
        }
        // La tarifa se elige en charge(), cuando ya se conocen el empaque del proveedor y los pliegos.
        row.setCutRateId(null);
        row.setCutValue(null);
        return true;
    }

    /**
     * Cobra el corte por tramos acumulados y lo deja en la fila (tarifa usada, valor por empaque del
     * primer tramo, tipo de papel y desglose). No cobra si el cliente entrega el papel ya cortado.
     *
     * @param paperTypeId tipo del papel del registro (null = papel sin tipo → "Todos los tipos")
     * @param sheets      pliegos del registro
     * @return valor del corte
     */
    public BigDecimal charge(String companyId, PaperRow row, String paperTypeId, Integer sheets) {
        return charge(companyId, row, paperTypeId, sheets, null);
    }

    /**
     * @param selectedCutRateId tarifa elegida a mano (un tramo de su grupo); null = la automática. Debe
     *                          estar activa, tener el mismo empaque y cubrir el despiece por pliego.
     */
    public BigDecimal charge(String companyId, PaperRow row, String paperTypeId, Integer sheets, String selectedCutRateId) {
        if (!chargesCut(row)) {
            row.setCutRateId(null);
            row.setCutValue(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            row.setCutBreakdown(null);
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        Integer packageUnit = row.getPackageUnit();
        if (packageUnit == null || packageUnit <= 0) {
            throw new ProductionOrderBusinessRuleException(PAPER_UNAVAILABLE);
        }
        String typeLabel = paperTypeId == null || paperTypeRepository == null
                ? null
                : paperTypeRepository.findById(paperTypeId).map(PaperType::getName).orElse(null);
        int pieces = row.getPiecesPerSheet() == null ? 0 : row.getPiecesPerSheet();
        BigDecimal sheetCount = BigDecimal.valueOf(sheets == null ? 0 : Math.max(0, sheets));
        List<CutRate> rates = cutRateRepository.findAllByCompanyId(companyId);
        String selectedId = selectedCutRateId == null || selectedCutRateId.isBlank() ? null : selectedCutRateId.trim();
        CutChargeCalculator.CutCharge charge;
        String chargeTypeLabel = typeLabel;
        try {
            if (selectedId == null) {
                charge = CutChargeCalculator.calculate(rates, paperTypeId, typeLabel, packageUnit, pieces, sheetCount);
            } else {
                // Tarifa elegida a mano: activa, mismo empaque del proveedor y que cubra el despiece.
                CutRate selected = rates.stream()
                        .filter(r -> selectedId.equals(r.getCutRateId()))
                        .findFirst()
                        .filter(CutRate::isState)
                        .filter(r -> r.getPackageUnit() != null && r.getPackageUnit().equals(packageUnit))
                        .filter(r -> r.covers(pieces))
                        .orElseThrow(() -> new ProductionOrderBusinessRuleException(SELECTED_RATE_INVALID));
                List<CutRate> group = rates.stream()
                        .filter(CutRate::isState)
                        .filter(r -> java.util.Objects.equals(r.getPaperTypeId(), selected.getPaperTypeId()))
                        .filter(r -> r.getPackageUnit() != null && r.getPackageUnit().equals(packageUnit))
                        .filter(r -> r.getMinSizesPerSheet() == selected.getMinSizesPerSheet()
                                && r.getMaxSizesPerSheet() == selected.getMaxSizesPerSheet())
                        .toList();
                chargeTypeLabel = selected.getPaperTypeId() == null || paperTypeRepository == null
                        ? null
                        : paperTypeRepository.findById(selected.getPaperTypeId()).map(PaperType::getName).orElse(null);
                charge = CutChargeCalculator.calculateGroup(group, chargeTypeLabel, packageUnit, pieces, sheetCount);
            }
        } catch (CutChargeCalculator.MissingCutRateException ex) {
            throw new ProductionOrderBusinessRuleException(ex.getMessage());
        }
        CutChargeCalculator.TierCharge first = charge.firstTier();
        row.setCutRateId(first == null ? null : first.cutRateId());
        row.setCutValue(first == null ? null : first.valuePerPackage());
        row.setCutPaperTypeId(paperTypeId);
        Map<String, Object> breakdown = toBreakdown(charge, chargeTypeLabel);
        breakdown.put("manualSelection", selectedId != null);
        row.setCutBreakdown(breakdown);
        return charge.total();
    }

    static final String SELECTED_RATE_INVALID = "La tarifa de corte elegida ya no aplica a este registro (está "
            + "inactiva, tiene otro empaque o no cubre el despiece por pliego). Elige otra o vuelve a la automática.";

    static Map<String, Object> toBreakdown(CutChargeCalculator.CutCharge charge, String typeLabel) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("allTypes", charge.allTypes());
        map.put("paperTypeId", charge.paperTypeId());
        map.put("paperTypeName", charge.allTypes() ? null : typeLabel);
        map.put("packageUnit", charge.packageUnit());
        map.put("sizesPerSheet", charge.sizesPerSheet());
        map.put("sheets", charge.sheets());
        map.put("packages", charge.packages());
        map.put("total", charge.total());
        map.put("minimumApplied", charge.minimumApplied());
        map.put("warnings", charge.warnings());
        List<Map<String, Object>> tiers = new ArrayList<>();
        for (CutChargeCalculator.TierCharge tier : charge.tiers()) {
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("cutRateId", tier.cutRateId());
            t.put("name", tier.name());
            t.put("sheetsFrom", tier.sheetsFrom());
            t.put("sheetsTo", tier.sheetsTo());
            t.put("packages", tier.packages());
            t.put("valuePerPackage", tier.valuePerPackage());
            t.put("subtotal", tier.subtotal());
            tiers.add(t);
        }
        map.put("tiers", tiers);
        return map;
    }

    /** Se cobra corte salvo cuando el cliente entrega el papel ya cortado (y no es faltante). */
    static boolean chargesCut(PaperRow row) {
        return !(row.isClientSuppliesPaper() && Boolean.TRUE.equals(row.getPaperCut()) && !row.isMissingSupply());
    }

    private static String describeTrim(BigDecimal trimCm) {
        return trimCm != null && trimCm.signum() > 0
                ? " (refile " + formatCm(trimCm.movePointRight(1)) + " mm por borde)" : "";
    }

    private static boolean isPositive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private static String formatCm(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static String formatSize(BigDecimal width, BigDecimal height, String unit) {
        return width.stripTrailingZeros().toPlainString() + "x"
                + height.stripTrailingZeros().toPlainString() + (unit == null ? "" : unit);
    }
}
