package com.inkcore.application.productionorder.usecase;

import com.inkcore.application.paper.usecase.PaperPricingSettings;
import com.inkcore.domain.cutlayout.model.CutLayout;
import com.inkcore.domain.cutlayout.ports.out.CutLayoutRepositoryPort;
import com.inkcore.domain.paper.model.Paper;
import com.inkcore.domain.paper.model.PaperCutLayout;
import com.inkcore.domain.paper.model.PaperRemnant;
import com.inkcore.domain.paper.model.PaperSupplierPrice;
import com.inkcore.domain.paper.model.PriceRule;
import com.inkcore.domain.paper.ports.out.PaperCutLayoutRepositoryPort;
import com.inkcore.domain.paper.ports.out.PaperRemnantRepositoryPort;
import com.inkcore.domain.paper.ports.out.PaperRepositoryPort;
import com.inkcore.domain.paper.ports.out.PaperSupplierPriceRepositoryPort;
import com.inkcore.domain.paper.service.PaperCostCalculator;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.DiscountType;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.PaperRowLayoutMode;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStage;
import com.inkcore.domain.productionorder.service.ProductionOrderCalculator;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.domain.wastesettings.model.CompanyWasteSettings;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class UpdateProductionOrderPaperCuttingUseCase {

    private final ProductionOrderSupport support;
    private final ProductionOrderOperatorsApplier operatorsApplier;
    private final OutsourcedStagesApplier outsourcedStagesApplier;
    private final OutsourcedItemUsagesApplier outsourcedItemUsagesApplier;
    private final PaperRepositoryPort paperRepository;
    private final PaperSupplierPriceRepositoryPort paperPriceRepository;
    private final PaperCutLayoutRepositoryPort paperCutLayoutRepository;
    private final CutLayoutRepositoryPort cutLayoutRepository;
    private final PaperPricingSettings pricingSettings;
    private final ProductionOrderCostingCoordinator costing;
    private final PaperRemnantStockSync remnantStockSync;
    private final PaperRemnantRepositoryPort remnantRepository;
    private final PaperRowAutoLayoutApplier autoLayoutApplier;

    public UpdateProductionOrderPaperCuttingUseCase(
            ProductionOrderSupport support,
            ProductionOrderOperatorsApplier operatorsApplier,
            OutsourcedStagesApplier outsourcedStagesApplier,
            OutsourcedItemUsagesApplier outsourcedItemUsagesApplier,
            PaperRepositoryPort paperRepository,
            PaperSupplierPriceRepositoryPort paperPriceRepository,
            PaperCutLayoutRepositoryPort paperCutLayoutRepository,
            CutLayoutRepositoryPort cutLayoutRepository,
            PaperPricingSettings pricingSettings,
            ProductionOrderCostingCoordinator costing,
            PaperRemnantStockSync remnantStockSync,
            PaperRemnantRepositoryPort remnantRepository,
            PaperRowAutoLayoutApplier autoLayoutApplier
    ) {
        this.support = support;
        this.operatorsApplier = operatorsApplier;
        this.outsourcedStagesApplier = outsourcedStagesApplier;
        this.outsourcedItemUsagesApplier = outsourcedItemUsagesApplier;
        this.paperRepository = paperRepository;
        this.paperPriceRepository = paperPriceRepository;
        this.paperCutLayoutRepository = paperCutLayoutRepository;
        this.cutLayoutRepository = cutLayoutRepository;
        this.pricingSettings = pricingSettings;
        this.costing = costing;
        this.remnantStockSync = remnantStockSync;
        this.remnantRepository = remnantRepository;
        this.autoLayoutApplier = autoLayoutApplier;
    }

    @Transactional
    public ProductionOrder execute(
            String productionOrderId,
            UpdateProductionOrderPaperCuttingCommand command,
            Authentication authentication
    ) {
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        support.assertVersion(order, command.version());

        validate(command, order);

        if (command.clientSuppliesPaperDefault() != null) {
            order.setClientSuppliesPaperDefault(command.clientSuppliesPaperDefault());
        }
        if (command.roundingMargin() != null) {
            order.setRoundingMargin(command.roundingMargin());
        }

        List<PaperRow> previousRows = List.copyOf(order.getPaperRows());
        List<PaperRow> rows = buildRows(order, companyId, command.paperRows());
        applyRemnantUsageSnapshots(rows);
        applyPlantCostSnapshots(companyId, rows);
        var now = support.now();
        // Primero devolver lo previo, luego descontar lo nuevo (mismo remanente = neto correcto).
        remnantStockSync.releaseUsages(previousRows, now);
        remnantStockSync.applyUsages(companyId, rows, now);
        order.setPaperRows(rows);
        order.upsertStageDiscount(
                ProductionOrderStage.CUTTING,
                DiscountType.fromValue(command.discountType()),
                command.discountValue()
        );
        operatorsApplier.apply(
                order,
                companyId,
                command.operators(),
                command.operatorUserId(),
                ProductionOrderStage.CUTTING
        );
        outsourcedStagesApplier.applySingle(
                order,
                withDefaultStage(command.outsourcedPricing(), ProductionOrderStage.CUTTING)
        );
        if (Boolean.TRUE.equals(command.completed())) {
            order.setCuttingCompletedAt(now);
        }
        order.setUpdatedAt(now);
        order.setUpdatedBy(userId);
        ProductionOrder saved = support.repository().save(order);
        outsourcedItemUsagesApplier.applyPhase(
                saved,
                ProductionOrderCostingCoordinator.PHASE_CUTTING,
                command.outsourcedItemUsages()
        );
        return costing.afterCutting(saved, command.machineUsages(), command.plannedMakereadyQuantity());
    }

    private static OutsourcedStageCommand withDefaultStage(
            OutsourcedStageCommand command,
            ProductionOrderStage stage
    ) {
        if (command == null) {
            return null;
        }
        return command.withStageIfMissing(stage.name());
    }

    private static void applyRemnantUsageSnapshots(List<PaperRow> rows) {
        for (PaperRow row : rows) {
            String remnantId = blankToNull(row.getPaperRemnantId());
            if (remnantId == null) {
                row.setPaperRemnantId(null);
                row.setRemnantQuantityUsed(null);
                continue;
            }
            row.setPaperRemnantId(remnantId);
            Integer sheets = row.getCalculatedSheetsCount();
            if (sheets != null && sheets > 0) {
                row.setRemnantQuantityUsed(BigDecimal.valueOf(sheets).setScale(2, RoundingMode.HALF_UP));
            } else if (row.getTotalSheets() != null && row.getTotalSheets().compareTo(BigDecimal.ZERO) > 0) {
                row.setRemnantQuantityUsed(row.getTotalSheets().setScale(2, RoundingMode.HALF_UP));
            } else {
                row.setRemnantQuantityUsed(null);
            }
        }
    }

    /**
     * Dual pricing: {@code sheetValue}/{@code totalPaperValue} = cobro lista;
     * {@code plantSheetCost}/{@code totalPlantPaperValue} = costo planta (remanente o compra).
     */
    private void applyPlantCostSnapshots(String companyId, List<PaperRow> rows) {
        for (PaperRow row : rows) {
            if (row.isClientSuppliesPaper() && !row.isMissingSupply()) {
                row.setPlantSheetCost(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                row.setTotalPlantPaperValue(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                continue;
            }
            String remnantId = blankToNull(row.getPaperRemnantId());
            if (remnantId == null) {
                row.setPlantSheetCost(row.getSheetValue());
                row.setTotalPlantPaperValue(row.getTotalPaperValue());
                continue;
            }
            PaperRemnant remnant = remnantRepository.findById(remnantId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PAPER_REMNANT_NOT_FOUND", "Remanente no encontrado"));
            if (!companyId.equals(remnant.getCompanyId())) {
                throw new ResourceNotFoundException("PAPER_REMNANT_NOT_FOUND", "Remanente no encontrado");
            }
            BigDecimal plantCost = remnant.getUnitCost() == null
                    ? BigDecimal.ZERO
                    : remnant.getUnitCost().setScale(2, RoundingMode.HALF_UP);
            row.setPlantSheetCost(plantCost);
            Integer sheets = row.getCalculatedSheetsCount();
            if (sheets != null && sheets > 0) {
                row.setTotalPlantPaperValue(ProductionOrderCalculator.calculateLineTotal(sheets, plantCost));
            } else {
                row.setTotalPlantPaperValue(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        }
    }

    private void validate(UpdateProductionOrderPaperCuttingCommand command, ProductionOrder order) {
        List<String> errors = new ArrayList<>();
        if (command.paperRows() == null) {
            return;
        }
        for (int i = 0; i < command.paperRows().size(); i++) {
            var row = command.paperRows().get(i);
            if (row.plateId() == null || order.findPlate(row.plateId()).isEmpty()) {
                errors.add("paperRows[" + i + "].plateId: plancha no encontrada en la orden");
            }
            if (row.cutRowKey() == null || row.cutRowKey().isBlank()) {
                errors.add("paperRows[" + i + "].cutRowKey: obligatorio");
            }
            if (row.clientSuppliesPaper() == null) {
                errors.add("paperRows[" + i + "].clientSuppliesPaper: obligatorio");
            }
            if (Boolean.TRUE.equals(row.isMissingSupply())
                    && (row.parentRowId() == null || row.parentRowId().isBlank())) {
                errors.add("paperRows[" + i + "].parentRowId: obligatorio cuando isMissingSupply=true");
            }
        }
        if (!errors.isEmpty()) {
            throw new ProductionOrderBusinessRuleException("Regla de negocio incumplida", errors);
        }
    }

    private List<PaperRow> buildRows(
            ProductionOrder order,
            String companyId,
            List<UpdateProductionOrderPaperCuttingCommand.PaperRowInput> inputs
    ) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        List<PaperRow> rows = new ArrayList<>();
        for (var input : inputs) {
            Plate plate = order.findPlate(input.plateId()).orElseThrow();
            PaperRow row = new PaperRow();
            if (input.paperRowId() != null && !input.paperRowId().isBlank()) {
                row.setPaperRowId(input.paperRowId().trim());
            }
            row.setCompanyId(companyId);
            row.setProductionOrderId(order.getProductionOrderId());
            row.setPlateId(plate.getPlateId());
            row.setParentRowId(blankToNull(input.parentRowId()));
            row.setCutRowKey(input.cutRowKey().trim());
            row.setMissingSupply(Boolean.TRUE.equals(input.isMissingSupply()));
            row.setMissingSheetsQuantity(input.missingSheetsQuantity());
            row.setClientSuppliesPaper(Boolean.TRUE.equals(input.clientSuppliesPaper()));
            row.setPaperCut(input.isPaperCut());
            row.setDeliveredSheetsByClient(input.deliveredSheetsByClient());
            row.setManualGoodSizes(input.manualGoodSizes());
            row.setManualSurplus(input.manualSurplus());
            row.setPaperRemnantId(blankToNull(input.paperRemnantId()));

            boolean companyCuts = !Boolean.TRUE.equals(row.getPaperCut());
            // Merma de OP: company_waste_settings (NO paper_cut_layouts.waste_percentage).
            row.setPlannedWastePercentage(costing.resolveCutPercentage(
                    companyId, input.plannedWastePercentage(), companyCuts));
            applyCatalogAndTotals(order, companyId, row, input);
            rows.add(row);
        }
        return rows;
    }

    private void applyCatalogAndTotals(
            ProductionOrder order,
            String companyId,
            PaperRow row,
            UpdateProductionOrderPaperCuttingCommand.PaperRowInput input
    ) {
        Plate plate = order.findPlate(row.getPlateId()).orElseThrow();
        boolean clientPaper = row.isClientSuppliesPaper();
        Integer goodSizes = resolveGoodSizes(plate, row);

        AutoCut autoCut = snapshotPaperAndCut(companyId, plate, row, input, goodSizes);
        if (autoCut != null && autoCut.cutRequired() && (row.getPackageUnit() == null || row.getPackageUnit() <= 0)) {
            // Papel sin precio de proveedor activo: usar el empaque y el tipo guardados en el registro.
            order.getPaperRows().stream()
                    .filter(saved -> saved.getPaperRowId() != null && saved.getPaperRowId().equals(row.getPaperRowId()))
                    .findFirst()
                    .ifPresent(saved -> {
                        row.setPackageUnit(saved.getPackageUnit());
                        if (autoCut.paperTypeId() == null && saved.getCutPaperTypeId() != null) {
                            row.setCutPaperTypeId(saved.getCutPaperTypeId());
                        }
                    });
        }
        String autoPaperTypeId = autoCut == null ? null
                : autoCut.paperTypeId() != null ? autoCut.paperTypeId() : row.getCutPaperTypeId();

        if (clientPaper && Boolean.TRUE.equals(row.getPaperCut()) && !row.isMissingSupply()) {
            Integer sheets = row.getDeliveredSheetsByClient();
            row.setCalculatedSheetsCount(sheets);
            row.setTotalPaperValue(BigDecimal.ZERO);
            row.setTotalCutValue(BigDecimal.ZERO);
            row.setCutBreakdown(null);
            return;
        }
        boolean tieredCut = autoCut != null && autoCut.cutRequired();

        if (row.getPaperId() == null
                || row.getPiecesPerSheet() == null
                || row.getPiecesPerSheet() <= 0
                || goodSizes == null
                || goodSizes <= 0) {
            applyLegacySheetTotals(order, row, goodSizes, clientPaper);
            return;
        }

        CompanyWasteSettings wasteSettings = costing.settingsFor(companyId);
        boolean chargePaper = !(clientPaper && !row.isMissingSupply());
        BigDecimal effectiveCutValue = tieredCut
                ? BigDecimal.ZERO
                : resolveCutValuePerSheet(row.getCutValue(), row.getPackageUnit());

        PaperCostCalculator.CostBreakdown breakdown = PaperCostCalculator.calculate(
                goodSizes,
                row.getPiecesPerSheet(),
                chargePaper ? row.getSheetValue() : BigDecimal.ZERO,
                chargePaper ? row.getFreightPerSheetSnapshot() : BigDecimal.ZERO,
                true,
                effectiveCutValue,
                wasteSettings,
                row.getPlannedWastePercentage(),
                pricingSettings.ivaRate(),
                pricingSettings.ivaDeductible()
        );

        if (row.isMissingSupply() && row.getMissingSheetsQuantity() != null) {
            BigDecimal missing = BigDecimal.valueOf(row.getMissingSheetsQuantity());
            row.setNetSheets(missing);
            row.setWasteSheets(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            row.setTotalSheets(missing.setScale(2, RoundingMode.HALF_UP));
            row.setCalculatedSheetsCount(row.getMissingSheetsQuantity());
            row.setTotalPaperValue(ProductionOrderCalculator.calculateLineTotal(
                    row.getMissingSheetsQuantity(), row.getSheetValue()));
            row.setTotalCutValue(tieredCut
                    ? autoLayoutApplier.charge(companyId, row, autoPaperTypeId, row.getMissingSheetsQuantity(),
                            input.selectedCutRateId())
                    : calculateCutLineTotal(row.getMissingSheetsQuantity(), effectiveCutValue));
            if (goodSizes > 0) {
                row.setCostPerPiece(money(row.getTotalPaperValue().add(row.getTotalCutValue())
                        .divide(BigDecimal.valueOf(goodSizes), 8, RoundingMode.HALF_UP)));
            }
            return;
        }

        row.setNetSheets(BigDecimal.valueOf(breakdown.netSheets()));
        row.setWasteSheets(breakdown.wasteSheets());
        row.setTotalSheets(breakdown.totalSheets());
        row.setPiecesPerSheetSnapshot(row.getPiecesPerSheet());
        row.setCostPerPiece(breakdown.costPerPiece());

        Integer sheets = breakdown.totalSheets().setScale(0, RoundingMode.CEILING).intValue();
        row.setCalculatedSheetsCount(sheets);

        BigDecimal cutTotal = tieredCut
                ? autoLayoutApplier.charge(companyId, row, autoPaperTypeId, sheets, input.selectedCutRateId())
                : calculateCutLineTotal(sheets, effectiveCutValue);
        if (tieredCut && sheets > 0 && cutTotal.signum() > 0) {
            // Costo por pieza con el corte por tramos (valor por pliego efectivo).
            BigDecimal perSheet = cutTotal.divide(BigDecimal.valueOf(sheets), 6, RoundingMode.HALF_UP);
            row.setCostPerPiece(PaperCostCalculator.calculate(
                    goodSizes,
                    row.getPiecesPerSheet(),
                    chargePaper ? row.getSheetValue() : BigDecimal.ZERO,
                    chargePaper ? row.getFreightPerSheetSnapshot() : BigDecimal.ZERO,
                    true,
                    perSheet,
                    wasteSettings,
                    row.getPlannedWastePercentage(),
                    pricingSettings.ivaRate(),
                    pricingSettings.ivaDeductible()
            ).costPerPiece());
        }
        if (!chargePaper) {
            row.setTotalPaperValue(BigDecimal.ZERO);
        } else {
            row.setTotalPaperValue(ProductionOrderCalculator.calculateLineTotal(sheets, row.getSheetValue()));
        }
        row.setTotalCutValue(cutTotal);
    }

    private void applyLegacySheetTotals(
            ProductionOrder order,
            PaperRow row,
            Integer goodSizes,
            boolean clientPaper
    ) {
        Integer sheets = ProductionOrderCalculator.calculateSheets(
                goodSizes,
                row.getPiecesPerSheet(),
                order.effectiveRoundingMargin()
        );
        if (row.isMissingSupply() && row.getMissingSheetsQuantity() != null) {
            sheets = row.getMissingSheetsQuantity();
        }
        BigDecimal effectiveCutValue = resolveCutValuePerSheet(row.getCutValue(), row.getPackageUnit());
        row.setCalculatedSheetsCount(sheets);
        if (clientPaper && !row.isMissingSupply()) {
            row.setTotalPaperValue(BigDecimal.ZERO);
            row.setTotalCutValue(calculateCutLineTotal(sheets, effectiveCutValue));
        } else {
            row.setTotalPaperValue(ProductionOrderCalculator.calculateLineTotal(sheets, row.getSheetValue()));
            row.setTotalCutValue(calculateCutLineTotal(sheets, effectiveCutValue));
        }
    }

    /**
     * Valor de corte por pliego = valor de corte del despiece ÷ unidad de empaque del papel.
     * Si no hay unidad de empaque válida (&gt; 0), se conserva el valor de corte del despiece.
     */
    private static BigDecimal resolveCutValuePerSheet(BigDecimal cutValue, Integer packageUnit) {
        if (cutValue == null || cutValue.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        if (packageUnit == null || packageUnit <= 0) {
            return cutValue;
        }
        return cutValue.divide(BigDecimal.valueOf(packageUnit), 6, RoundingMode.HALF_UP);
    }

    private static BigDecimal calculateCutLineTotal(Integer sheets, BigDecimal cutValuePerSheet) {
        if (sheets == null || sheets <= 0 || cutValuePerSheet == null || cutValuePerSheet.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return money(BigDecimal.valueOf(sheets).multiply(cutValuePerSheet));
    }

    /**
     * Cobro del corte por tramos de Tarifas de corte (despiece automático o manual del catálogo):
     * si hay que cobrar corte y con qué tipo de papel se elige la tarifa.
     */
    private record AutoCut(boolean cutRequired, String paperTypeId) {
    }

    private AutoCut snapshotPaperAndCut(
            String companyId,
            Plate plate,
            PaperRow row,
            UpdateProductionOrderPaperCuttingCommand.PaperRowInput input,
            Integer goodSizes
    ) {
        String paperId = blankToNull(input.paperId());
        if (paperId == null) {
            return null;
        }

        Paper paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new ResourceNotFoundException("PAPER_NOT_FOUND", "Papel no encontrado"));
        if (!companyId.equals(paper.getCompanyId())) {
            throw new ResourceNotFoundException("PAPER_NOT_FOUND", "Papel no encontrado");
        }

        row.setPaperId(paper.getPaperId());
        row.setPaperName(paper.getName());
        row.setPaperSize(formatSize(paper.getWidth(), paper.getHeight(), paper.getUnit()));
        row.setCoated(paper.isCoated());
        row.setCoatedSnapshot(paper.isCoated());

        AutoCut autoCut = null;
        if (PaperRowLayoutMode.fromApiValue(input.layoutMode()) == PaperRowLayoutMode.AUTO) {
            boolean cutRequired = autoLayoutApplier.apply(companyId, paper, plate, row);
            autoCut = new AutoCut(cutRequired, paper.getPaperTypeId());
        } else {
            row.setLayoutMode(PaperRowLayoutMode.MANUAL);
            applyCutLayoutSnapshot(companyId, paper.getPaperId(), row, input);
            // Despiece manual del catálogo: el corte también se cobra con Tarifas de corte (no con el
            // valor de corte del despiece). Un despiece de 1 tamaño por pliego no lleva corte.
            Integer pieces = row.getPiecesPerSheet();
            autoCut = new AutoCut(pieces != null && pieces > 1, paper.getPaperTypeId());
            if (!autoCut.cutRequired()) {
                row.setCutRateId(null);
                row.setCutValue(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                row.setCutBreakdown(null);
            }
        }

        List<PaperSupplierPrice> prices = paperPriceRepository.findByPaperId(companyId, paper.getPaperId());
        applyPriceSnapshot(companyId, row, input, prices, goodSizes);
        return autoCut;
    }

    private void applyCutLayoutSnapshot(
            String companyId,
            String paperId,
            PaperRow row,
            UpdateProductionOrderPaperCuttingCommand.PaperRowInput input
    ) {
        String paperCutLayoutId = blankToNull(input.paperCutLayoutId());
        String cutLayoutId = blankToNull(input.cutLayoutId());
        if (paperCutLayoutId == null && cutLayoutId == null) {
            return;
        }

        PaperCutLayout paperCut = null;
        if (paperCutLayoutId != null) {
            paperCut = paperCutLayoutRepository.findById(paperCutLayoutId)
                    .filter(l -> companyId.equals(l.getCompanyId()) && paperId.equals(l.getPaperId()))
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PAPER_CUT_LAYOUT_NOT_FOUND", "Despiece del papel no encontrado"));
            cutLayoutId = paperCut.getCutLayoutId();
        } else {
            String finalCutLayoutId = cutLayoutId;
            paperCut = paperCutLayoutRepository.findByPaperId(companyId, paperId).stream()
                    .filter(l -> finalCutLayoutId.equals(l.getCutLayoutId()))
                    .findFirst()
                    .orElse(null);
        }

        CutLayout cut = cutLayoutRepository.findById(cutLayoutId)
                .orElseThrow(() -> new ResourceNotFoundException("CUT_LAYOUT_NOT_FOUND", "Despiece no encontrado"));
        if (!companyId.equals(cut.getCompanyId())) {
            throw new ResourceNotFoundException("CUT_LAYOUT_NOT_FOUND", "Despiece no encontrado");
        }
        row.setCutLayoutId(cut.getCutLayoutId());
        row.setCutLayoutName(cut.getName());
        row.setCutLayoutSize(formatSize(cut.getWidth(), cut.getHeight(), cut.getUnit()));
        // pieces_per_sheet y cut_value siempre del catálogo cut_layouts.
        row.setPiecesPerSheet(cut.getPiecesPerSheet());
        row.setPiecesPerSheetSnapshot(cut.getPiecesPerSheet());
        row.setCutValue(cut.getCutValue());
    }

    private void applyPriceSnapshot(
            String companyId,
            PaperRow row,
            UpdateProductionOrderPaperCuttingCommand.PaperRowInput input,
            List<PaperSupplierPrice> prices,
            Integer goodSizes
    ) {
        if (prices == null || prices.isEmpty()) {
            row.setSupplierId(null);
            return;
        }

        String priceRuleRaw = blankToNull(input.priceRule());
        if (priceRuleRaw != null
                && goodSizes != null
                && goodSizes > 0
                && row.getPiecesPerSheet() != null
                && row.getPiecesPerSheet() > 0) {
            PriceRule rule = PriceRule.fromApiValue(priceRuleRaw);
            CompanyWasteSettings wasteSettings = costing.settingsFor(companyId);
            List<PaperCostCalculator.PriceCandidate> candidates = toCandidates(prices);
            PaperSupplierPrice refPrice = resolvePrice(prices, input.supplierId());
            BigDecimal quoteCutValue = resolveCutValuePerSheet(
                    row.getCutValue(),
                    refPrice != null ? refPrice.getPackageUnit() : null
            );
            List<PaperCostCalculator.QuoteOption> options = PaperCostCalculator.selectAndQuote(
                    candidates,
                    rule,
                    goodSizes,
                    row.getPiecesPerSheet(),
                    quoteCutValue,
                    wasteSettings,
                    row.getPlannedWastePercentage(),
                    null,
                    pricingSettings.ivaRate(),
                    pricingSettings.ivaDeductible()
            );
            PaperCostCalculator.QuoteOption best = options.stream()
                    .filter(PaperCostCalculator.QuoteOption::accepted)
                    .findFirst()
                    .orElse(options.isEmpty() ? null : options.get(0));
            if (best != null) {
                PaperSupplierPrice selected = prices.stream()
                        .filter(p -> p.getSupplierId().equals(best.price().supplierId()))
                        .findFirst()
                        .orElse(null);
                applySelectedPrice(row, selected, rule);
                return;
            }
        }

        PaperSupplierPrice selected = resolvePrice(prices, input.supplierId());
        PriceRule inferred = selected != null && selected.isPreferred()
                ? PriceRule.PREFERRED
                : PriceRule.REPLACEMENT;
        applySelectedPrice(row, selected, priceRuleRaw == null ? inferred : PriceRule.fromApiValue(priceRuleRaw));
    }

    private List<PaperCostCalculator.PriceCandidate> toCandidates(List<PaperSupplierPrice> prices) {
        LocalDate today = LocalDate.now(support.clock());
        List<PaperCostCalculator.PriceCandidate> candidates = new ArrayList<>();
        for (PaperSupplierPrice price : prices) {
            if (!price.isState()) {
                continue;
            }
            int daysSince = (int) ChronoUnit.DAYS.between(price.getPriceDate(), today);
            boolean stale = daysSince > pricingSettings.priceStaleDays();
            BigDecimal landed = price.getLandedCostPerSheet() != null
                    ? price.getLandedCostPerSheet()
                    : price.getSheetValue().add(price.getFreightPerSheet());
            candidates.add(new PaperCostCalculator.PriceCandidate(
                    price.getSupplierId(),
                    price.getSupplierId(),
                    price.getSheetValue(),
                    price.getFreightPerSheet(),
                    landed,
                    true,
                    price.getMinPurchaseSheets(),
                    price.getDeliveryDays(),
                    price.isPreferred(),
                    stale,
                    daysSince
            ));
        }
        return candidates;
    }

    private static void applySelectedPrice(PaperRow row, PaperSupplierPrice selected, PriceRule rule) {
        row.setPriceRule(rule);
        if (selected == null) {
            row.setSupplierId(null);
            return;
        }
        row.setSupplierId(selected.getSupplierId());
        row.setSheetValue(selected.getSheetValue());
        row.setPackageUnit(selected.getPackageUnit());
        row.setFreightPerSheetSnapshot(selected.getFreightPerSheet());
        row.setPriceDateSnapshot(selected.getPriceDate());
    }

    private static PaperSupplierPrice resolvePrice(List<PaperSupplierPrice> prices, String supplierId) {
        List<PaperSupplierPrice> active = prices.stream().filter(PaperSupplierPrice::isState).toList();
        if (active.isEmpty()) {
            return null;
        }
        String trimmedId = blankToNull(supplierId);
        if (trimmedId != null) {
            return active.stream()
                    .filter(p -> trimmedId.equals(p.getSupplierId()))
                    .findFirst()
                    .orElseGet(() -> preferredOrCheapest(active));
        }
        return preferredOrCheapest(active);
    }

    private static PaperSupplierPrice preferredOrCheapest(List<PaperSupplierPrice> prices) {
        return prices.stream()
                .filter(PaperSupplierPrice::isPreferred)
                .findFirst()
                .orElseGet(() -> prices.stream()
                        .min(Comparator.comparing(PaperSupplierPrice::getSheetValue)
                                .thenComparing(PaperSupplierPrice::getSupplierId))
                        .orElse(prices.get(0)));
    }

    private static Integer resolveGoodSizes(Plate plate, PaperRow row) {
        if (row.getManualGoodSizes() != null) {
            return row.getManualGoodSizes();
        }
        return plate.getGoodSizes();
    }

    private static String formatSize(BigDecimal width, BigDecimal height, String unit) {
        if (width == null || height == null) {
            return null;
        }
        String u = unit == null ? "" : unit;
        return width.stripTrailingZeros().toPlainString() + "x"
                + height.stripTrailingZeros().toPlainString() + u;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static BigDecimal money(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
