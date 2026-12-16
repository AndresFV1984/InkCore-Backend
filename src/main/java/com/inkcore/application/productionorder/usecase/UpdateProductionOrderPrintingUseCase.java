package com.inkcore.application.productionorder.usecase;

import com.inkcore.application.inkestimateasset.InkEstimateAssetRelocationService;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.DiscountType;
import com.inkcore.domain.productionorder.service.InkEstimationEntriesSupport;
import com.inkcore.domain.productionorder.model.FlipType;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PrintConfig;
import com.inkcore.domain.productionorder.model.PrintEntry;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStage;
import com.inkcore.domain.productionorder.service.ProductionOrderCalculator;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.domain.thousandrate.model.ThousandRate;
import com.inkcore.domain.printingrate.model.PrintingThousandRate;
import com.inkcore.domain.printingrate.ports.out.PrintingThousandRateRepositoryPort;
import com.inkcore.domain.thousandrate.ports.out.ThousandRateRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class UpdateProductionOrderPrintingUseCase {

    private final ProductionOrderSupport support;
    private final ProductionOrderOperatorsApplier operatorsApplier;
    private final OutsourcedStagesApplier outsourcedStagesApplier;
    private final OutsourcedItemUsagesApplier outsourcedItemUsagesApplier;
    private final ThousandRateRepositoryPort thousandRateRepository;
    private final PrintingThousandRateRepositoryPort printingThousandRateRepository;
    private final InkEstimateAssetRelocationService inkEstimateAssetRelocation;
    private final ProductionOrderCostingCoordinator costing;

    public UpdateProductionOrderPrintingUseCase(
            ProductionOrderSupport support,
            ProductionOrderOperatorsApplier operatorsApplier,
            OutsourcedStagesApplier outsourcedStagesApplier,
            OutsourcedItemUsagesApplier outsourcedItemUsagesApplier,
            ThousandRateRepositoryPort thousandRateRepository,
            PrintingThousandRateRepositoryPort printingThousandRateRepository,
            InkEstimateAssetRelocationService inkEstimateAssetRelocation,
            ProductionOrderCostingCoordinator costing
    ) {
        this.support = support;
        this.operatorsApplier = operatorsApplier;
        this.outsourcedStagesApplier = outsourcedStagesApplier;
        this.outsourcedItemUsagesApplier = outsourcedItemUsagesApplier;
        this.thousandRateRepository = thousandRateRepository;
        this.printingThousandRateRepository = printingThousandRateRepository;
        this.inkEstimateAssetRelocation = inkEstimateAssetRelocation;
        this.costing = costing;
    }

    @Transactional
    public ProductionOrder execute(
            String productionOrderId,
            UpdateProductionOrderPrintingCommand command,
            Authentication authentication
    ) {
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        support.assertVersion(order, command.version());

        List<PrintConfig> prints = buildPrints(order, companyId, userId, command.prints());
        order.setPrints(prints);
        operatorsApplier.apply(
                order,
                companyId,
                command.operators(),
                command.operatorUserId(),
                ProductionOrderStage.PRINTING
        );
        outsourcedStagesApplier.applySingle(
                order,
                withDefaultStage(command.outsourcedPricing(), ProductionOrderStage.PRINTING)
        );
        if (Boolean.TRUE.equals(command.completed())) {
            order.setPrintingCompletedAt(support.now());
        }
        order.setUpdatedAt(support.now());
        order.setUpdatedBy(userId);
        ProductionOrder saved = support.repository().save(order);
        outsourcedItemUsagesApplier.applyPhase(
                saved,
                ProductionOrderCostingCoordinator.PHASE_PRINTING,
                command.outsourcedItemUsages()
        );
        return costing.afterPrinting(
                saved,
                command.machineUsages(),
                command.plannedOperationalWastePercentage(),
                command.plannedMakereadyQuantity()
        );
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

    private List<PrintConfig> buildPrints(
            ProductionOrder order,
            String companyId,
            String userId,
            List<UpdateProductionOrderPrintingCommand.PrintInput> inputs
    ) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        List<String> errors = new ArrayList<>();
        Set<String> plateIds = new HashSet<>();
        List<PrintConfig> prints = new ArrayList<>();

        for (int i = 0; i < inputs.size(); i++) {
            var input = inputs.get(i);
            if (input.plateId() == null || order.findPlate(input.plateId()).isEmpty()) {
                errors.add("prints[" + i + "].plateId: plancha no encontrada");
                continue;
            }
            if (!plateIds.add(input.plateId())) {
                errors.add("prints[" + i + "].plateId: solo se permite un registro de impresión por plancha");
            }
            Plate plate = order.findPlate(input.plateId()).orElseThrow();
            PrintConfig print = new PrintConfig();
            if (input.printId() != null && !input.printId().isBlank()) {
                print.setPrintId(input.printId().trim());
            }
            print.setCompanyId(companyId);
            print.setProductionOrderId(order.getProductionOrderId());
            print.setPlateId(plate.getPlateId());
            print.setClientSuppliesSherpa(input.clientSuppliesSherpa());
            print.setSherpaTestPrice(input.sherpaTestPrice());
            print.setMachineOutputValue(input.machineOutputValue());
            print.setInkEstimation(inkEstimateAssetRelocation.finalizeForPrint(
                    companyId,
                    userId,
                    order.getProductionOrderId(),
                    plate.getPlateId(),
                    input.inkEstimation(),
                    persistedInkEstimation(order, plate.getPlateId())
            ));
            print.setPrintingDiscountType(DiscountType.fromValue(input.printingDiscountType()));
            print.setPrintingDiscountValue(input.printingDiscountValue());
            print.setCompleted(Boolean.TRUE.equals(input.completed()));
            List<String> assetErrors = InkEstimationEntriesSupport.validateAssetReferences(
                    print.getInkEstimation(),
                    print.isCompleted()
            );
            for (String assetError : assetErrors) {
                errors.add("prints[" + i + "]." + assetError);
            }
            print.setEntries(buildEntries(companyId, print.getPrintId(), plate, input.entries(), errors, i));
            prints.add(print);
        }

        if (!errors.isEmpty()) {
            throw new ProductionOrderBusinessRuleException("Regla de negocio incumplida", errors);
        }
        return prints;
    }

    private static Map<String, Object> persistedInkEstimation(ProductionOrder order, String plateId) {
        if (order.getPrints() == null || plateId == null) {
            return null;
        }
        for (PrintConfig existing : order.getPrints()) {
            if (plateId.equals(existing.getPlateId())) {
                return existing.getInkEstimation();
            }
        }
        return null;
    }

    private List<PrintEntry> buildEntries(
            String companyId,
            String printId,
            Plate plate,
            List<UpdateProductionOrderPrintingCommand.PrintEntryInput> inputs,
            List<String> errors,
            int printIndex
    ) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        List<PrintEntry> entries = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            var input = inputs.get(i);
            int shots = Objects.requireNonNullElse(input.shotsInkCount(), 0);
            int reverse = Objects.requireNonNullElse(input.reverseInkCount(), 0);
            boolean withFlip = FlipType.fromValue(input.basicFlipType()) != FlipType.NO_FLIP
                    || FlipType.fromValue(input.pantoneFlipType()) != FlipType.NO_FLIP;
            if (!ProductionOrderCalculator.inkCountsMatchColors(shots, reverse, plate.getColors(), withFlip)) {
                errors.add("prints[" + printIndex + "].entries[" + i + "]: " + (withFlip
                        ? "con volteo, tiro y retiro deben llevar cada uno los colores de la plancha"
                        : "sin volteo, la suma de tintas tiro+retiro debe igualar colors de la plancha"));
            }

            FlipType pantoneFlip = FlipType.fromValue(input.pantoneFlipType());
            List<String> shotsInks = input.shotsInks() == null ? List.of() : input.shotsInks();
            List<String> reverseInks = input.reverseInks() == null ? List.of() : input.reverseInks();
            if (pantoneFlip != FlipType.NO_FLIP && !hasPantoneInk(shotsInks) && !hasPantoneInk(reverseInks)) {
                errors.add("prints[" + printIndex + "].entries[" + i
                        + "]: volteo Pantone requiere tintas Pantone en tiro o retiro");
            }

            PrintEntry entry = new PrintEntry();
            if (input.printEntryId() != null && !input.printEntryId().isBlank()) {
                entry.setPrintEntryId(input.printEntryId().trim());
            }
            entry.setCompanyId(companyId);
            entry.setPrintId(printId);
            entry.setShotsInkCount(shots);
            entry.setShotsInks(shotsInks);
            entry.setReverseInkCount(reverse);
            entry.setReverseInks(reverseInks);
            // Con volteo: colores deshabilitados por lado (la cantidad de colores no cambia).
            entry.setShotsDisabledSlots(sanitizeDisabledSlots(input.shotsDisabledSlots(), shots));
            entry.setReverseDisabledSlots(sanitizeDisabledSlots(input.reverseDisabledSlots(), reverse));
            entry.setBasicFlipType(FlipType.fromValue(input.basicFlipType()));
            entry.setPantoneFlipType(pantoneFlip);
            entry.setClientSuppliesPantoneInk(input.clientSuppliesPantoneInk());
            entry.setPantoneInkChargePrice(input.pantoneInkChargePrice());
            entry.setPrintingThousandRateId(resolvePrintingRateId(companyId, input.printingThousandRateId()));
            entry.setPantonePrintingThousandRateId(
                    resolvePrintingRateId(companyId, input.pantonePrintingThousandRateId()));

            applyThousandRate(
                    companyId,
                    entry,
                    true,
                    input.basicThousandRateId(),
                    plate.getGoodSizes(),
                    input.basicRatePrice(),
                    input.basicRateGripperFlipPrice(),
                    input.basicRateSquareFlipPrice(),
                    input.basicCalculatedThousands(),
                    input.basicPrintingPrice()
            );
            applyThousandRate(
                    companyId,
                    entry,
                    false,
                    input.pantoneThousandRateId(),
                    plate.getGoodSizes(),
                    input.pantoneRatePrice(),
                    input.pantoneRateGripperFlipPrice(),
                    input.pantoneRateSquareFlipPrice(),
                    input.pantoneCalculatedThousands(),
                    input.pantonePrintingPrice()
            );
            entries.add(entry);
        }
        return entries;
    }

    /** Posiciones válidas (0..count-1), sin repetir y ordenadas. */
    private static List<Integer> sanitizeDisabledSlots(List<Integer> slots, int count) {
        if (slots == null || slots.isEmpty()) {
            return List.of();
        }
        return slots.stream()
                .filter(Objects::nonNull)
                .filter(slot -> slot >= 0 && slot < count)
                .distinct()
                .sorted()
                .toList();
    }

    private void applyThousandRate(
            String companyId,
            PrintEntry entry,
            boolean basic,
            String rateId,
            Integer goodSizes,
            BigDecimal overridePrice,
            BigDecimal overrideGripperFlipPrice,
            BigDecimal overrideSquareFlipPrice,
            BigDecimal overrideCalculatedThousands,
            BigDecimal overridePrintingPrice
    ) {
        if (rateId == null || rateId.isBlank()) {
            boolean hasManualPrice = isNonNegative(overridePrice)
                    || isNonNegative(overrideGripperFlipPrice)
                    || isNonNegative(overrideSquareFlipPrice)
                    || isNonNegative(overridePrintingPrice);
            if (!hasManualPrice) {
                return;
            }
            BigDecimal thousands = isNonNegative(overrideCalculatedThousands)
                    ? overrideCalculatedThousands.setScale(2, java.math.RoundingMode.HALF_UP)
                    : calculateManualThousands(goodSizes);
            BigDecimal effectivePrice = isNonNegative(overridePrice) ? overridePrice : BigDecimal.ZERO;
            BigDecimal effectiveGripper = isNonNegative(overrideGripperFlipPrice) ? overrideGripperFlipPrice : null;
            BigDecimal effectiveSquare = isNonNegative(overrideSquareFlipPrice) ? overrideSquareFlipPrice : null;
            if (basic) {
                entry.setBasicThousandRateId(null);
                entry.setBasicRateName(null);
                entry.setBasicRatePrice(effectivePrice);
                entry.setBasicRateGripperFlipPrice(effectiveGripper);
                entry.setBasicRateSquareFlipPrice(effectiveSquare);
                entry.setBasicCalculatedThousands(thousands);
                BigDecimal flipPrice = ProductionOrderCalculator.resolveFlipPrice(
                        entry.getBasicFlipType(),
                        effectivePrice,
                        effectiveGripper,
                        effectiveSquare
                );
                BigDecimal printingPrice = isNonNegative(overridePrintingPrice)
                        ? ProductionOrderCalculator.money(overridePrintingPrice)
                        : ProductionOrderCalculator.calculatePrintingPrice(thousands, flipPrice);
                entry.setBasicPrintingPrice(printingPrice);
            } else {
                entry.setPantoneThousandRateId(null);
                entry.setPantoneRateName(null);
                entry.setPantoneRatePrice(effectivePrice);
                entry.setPantoneRateGripperFlipPrice(effectiveGripper);
                entry.setPantoneRateSquareFlipPrice(effectiveSquare);
                entry.setPantoneCalculatedThousands(thousands);
                BigDecimal flipPrice = ProductionOrderCalculator.resolveFlipPrice(
                        entry.getPantoneFlipType(),
                        effectivePrice,
                        effectiveGripper,
                        effectiveSquare
                );
                BigDecimal printingPrice = isNonNegative(overridePrintingPrice)
                        ? ProductionOrderCalculator.money(overridePrintingPrice)
                        : ProductionOrderCalculator.calculatePrintingPrice(thousands, flipPrice);
                entry.setPantonePrintingPrice(printingPrice);
            }
            return;
        }
        ThousandRate rate = thousandRateRepository.findById(rateId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "THOUSAND_RATE_NOT_FOUND", "Tarifa por millar no encontrada"));
        if (!companyId.equals(rate.getCompanyId())) {
            throw new ResourceNotFoundException("THOUSAND_RATE_NOT_FOUND", "Tarifa por millar no encontrada");
        }
        BigDecimal thousands = isNonNegative(overrideCalculatedThousands)
                ? overrideCalculatedThousands.setScale(2, java.math.RoundingMode.HALF_UP)
                : ProductionOrderCalculator.calculateThousands(goodSizes, rate);
        BigDecimal effectivePrice = isNonNegative(overridePrice) ? overridePrice : rate.getPrice();
        BigDecimal effectiveGripper = isNonNegative(overrideGripperFlipPrice)
                ? overrideGripperFlipPrice
                : rate.getGripperFlipPrice();
        BigDecimal effectiveSquare = isNonNegative(overrideSquareFlipPrice)
                ? overrideSquareFlipPrice
                : rate.getSquareFlipPrice();
        if (basic) {
            entry.setBasicThousandRateId(rate.getThousandRateId());
            entry.setBasicRateName(rate.getName());
            entry.setBasicRatePrice(effectivePrice);
            entry.setBasicRateGripperFlipPrice(effectiveGripper);
            entry.setBasicRateSquareFlipPrice(effectiveSquare);
            entry.setBasicCalculatedThousands(thousands);
            BigDecimal flipPrice = ProductionOrderCalculator.resolveFlipPrice(
                    entry.getBasicFlipType(),
                    effectivePrice,
                    effectiveGripper,
                    effectiveSquare
            );
            BigDecimal printingPrice = isNonNegative(overridePrintingPrice)
                    ? ProductionOrderCalculator.money(overridePrintingPrice)
                    : ProductionOrderCalculator.calculatePrintingPrice(thousands, flipPrice);
            entry.setBasicPrintingPrice(printingPrice);
        } else {
            entry.setPantoneThousandRateId(rate.getThousandRateId());
            entry.setPantoneRateName(rate.getName());
            entry.setPantoneRatePrice(effectivePrice);
            entry.setPantoneRateGripperFlipPrice(effectiveGripper);
            entry.setPantoneRateSquareFlipPrice(effectiveSquare);
            entry.setPantoneCalculatedThousands(thousands);
            BigDecimal flipPrice = ProductionOrderCalculator.resolveFlipPrice(
                    entry.getPantoneFlipType(),
                    effectivePrice,
                    effectiveGripper,
                    effectiveSquare
            );
            BigDecimal printingPrice = isNonNegative(overridePrintingPrice)
                    ? ProductionOrderCalculator.money(overridePrintingPrice)
                    : ProductionOrderCalculator.calculatePrintingPrice(thousands, flipPrice);
            entry.setPantonePrintingPrice(printingPrice);
        }
    }

    /** Valida que el tramo de la tarifa de Impresión exista y sea de la empresa. */
    private String resolvePrintingRateId(String companyId, String rateId) {
        if (rateId == null || rateId.isBlank()) {
            return null;
        }
        PrintingThousandRate rate = printingThousandRateRepository.findById(rateId.trim())
                .filter(r -> companyId.equals(r.companyId()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "PRINTING_THOUSAND_RATE_NOT_FOUND", "Tarifa por millar de impresión no encontrada"));
        return rate.printingThousandRateId();
    }

    private static boolean isNonNegative(BigDecimal value) {
        return value != null && value.signum() >= 0;
    }

    private static BigDecimal calculateManualThousands(Integer goodSizes) {
        if (goodSizes == null || goodSizes <= 0) {
            return BigDecimal.ZERO.setScale(2, java.math.RoundingMode.HALF_UP);
        }
        long ceiled = (goodSizes.longValue() + 999L) / 1000L;
        return BigDecimal.valueOf(ceiled).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private static boolean hasPantoneInk(List<String> inks) {
        for (String ink : inks) {
            if (ink != null && ink.toLowerCase(Locale.ROOT).contains("pantone")) {
                return true;
            }
        }
        return false;
    }
}
