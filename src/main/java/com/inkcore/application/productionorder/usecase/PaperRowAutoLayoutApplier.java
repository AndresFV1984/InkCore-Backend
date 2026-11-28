package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.companysettings.model.CompanySettings;
import com.inkcore.domain.companysettings.ports.out.CompanySettingsRepositoryPort;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.model.CutRateTable;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.paper.model.Paper;
import com.inkcore.domain.paper.service.SheetLayoutCalculator;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.PaperRowLayoutMode;
import com.inkcore.domain.productionorder.model.Plate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Modo AUTO de Corte: calcula los tamaños por pliego con el formato del papel y el tamaño hoja
 * que Preprensa registró en la plancha, descontando el refile de Configuración, y toma el valor
 * corte de Tarifas de corte. Deja el resultado congelado en la fila (snapshot), igual que el
 * modo MANUAL hace con el despiece.
 */
@Component
public class PaperRowAutoLayoutApplier {

    static final String AUTO_LAYOUT_NAME = "Automático";

    private final CutRateRepositoryPort cutRateRepository;
    private final CompanySettingsRepositoryPort companySettingsRepository;

    public PaperRowAutoLayoutApplier(
            CutRateRepositoryPort cutRateRepository,
            CompanySettingsRepositoryPort companySettingsRepository
    ) {
        this.cutRateRepository = cutRateRepository;
        this.companySettingsRepository = companySettingsRepository;
    }

    public void apply(String companyId, Paper paper, Plate plate, PaperRow row) {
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

        if (!layout.cutRequired()) {
            // El tamaño es el mismo pliego: no hay corte que cobrar.
            row.setCutRateId(null);
            row.setCutValue(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            return;
        }

        Optional<CutRate> rate = CutRateTable.of(cutRateRepository.findAllByCompanyId(companyId))
                .findActiveFor(layout.sizesPerSheet());
        if (rate.isPresent()) {
            row.setCutRateId(rate.get().getCutRateId());
            row.setCutValue(rate.get().getCutValue());
            return;
        }
        if (chargesCut(row)) {
            throw new ProductionOrderBusinessRuleException(
                    "No hay una tarifa de corte activa para " + layout.sizesPerSheet()
                            + " tamaños por pliego. Regístrela en Catálogos › Papel › Tarifas de corte."
            );
        }
        row.setCutRateId(null);
        row.setCutValue(null);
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
