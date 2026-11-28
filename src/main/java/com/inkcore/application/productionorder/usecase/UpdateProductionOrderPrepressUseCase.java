package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.assemblyprice.model.AssemblyPrice;
import com.inkcore.domain.assemblyprice.ports.out.AssemblyPriceRepositoryPort;
import com.inkcore.domain.machine.model.Machine;
import com.inkcore.domain.machine.ports.out.MachineRepositoryPort;
import com.inkcore.domain.platetype.model.PlateType;
import com.inkcore.domain.platetype.ports.out.PlateTypeRepositoryPort;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.ClientPlateType;
import com.inkcore.domain.productionorder.model.DiscountType;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PrepressDetails;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStage;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.domain.productionorder.service.ProductionOrderCalculator;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class UpdateProductionOrderPrepressUseCase {

    private final ProductionOrderSupport support;
    private final ProductionOrderOperatorsApplier operatorsApplier;
    private final OutsourcedStagesApplier outsourcedStagesApplier;
    private final OutsourcedItemUsagesApplier outsourcedItemUsagesApplier;
    private final PlateTypeRepositoryPort plateTypeRepository;
    private final MachineRepositoryPort machineRepository;
    private final AssemblyPriceRepositoryPort assemblyPriceRepository;
    private final ProductionOrderCostingCoordinator costing;
    private final CostBaselineLineRepositoryPort baselineLineRepository;
    private final SyncFrozenPlateBaselines syncFrozenPlateBaselines;
    private final PlateMountingValidator plateMountingValidator;

    public UpdateProductionOrderPrepressUseCase(
            ProductionOrderSupport support,
            ProductionOrderOperatorsApplier operatorsApplier,
            OutsourcedStagesApplier outsourcedStagesApplier,
            OutsourcedItemUsagesApplier outsourcedItemUsagesApplier,
            PlateTypeRepositoryPort plateTypeRepository,
            MachineRepositoryPort machineRepository,
            AssemblyPriceRepositoryPort assemblyPriceRepository,
            ProductionOrderCostingCoordinator costing,
            CostBaselineLineRepositoryPort baselineLineRepository,
            SyncFrozenPlateBaselines syncFrozenPlateBaselines,
            PlateMountingValidator plateMountingValidator
    ) {
        this.support = support;
        this.operatorsApplier = operatorsApplier;
        this.outsourcedStagesApplier = outsourcedStagesApplier;
        this.outsourcedItemUsagesApplier = outsourcedItemUsagesApplier;
        this.plateTypeRepository = plateTypeRepository;
        this.machineRepository = machineRepository;
        this.assemblyPriceRepository = assemblyPriceRepository;
        this.costing = costing;
        this.baselineLineRepository = baselineLineRepository;
        this.syncFrozenPlateBaselines = syncFrozenPlateBaselines;
        this.plateMountingValidator = plateMountingValidator;
    }

    @Transactional
    public ProductionOrder execute(
            String productionOrderId,
            UpdateProductionOrderPrepressCommand command,
            Authentication authentication
    ) {
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        support.assertVersion(order, command.version());

        validateRules(command, companyId, order);

        PrepressDetails prepress = order.getPrepress() == null ? new PrepressDetails() : order.getPrepress();
        prepress.setProductionOrderId(order.getProductionOrderId());
        prepress.setCompanyId(companyId);
        prepress.setNewDesign(command.isNewDesign());
        if (Boolean.TRUE.equals(command.isNewDesign())) {
            prepress.setDesignName(trimToNull(command.designName()));
            prepress.setExistingDesignOrderId(null);
            prepress.setClientPlateType(null);
        } else {
            prepress.setDesignName(null);
            prepress.setExistingDesignOrderId(trimToNull(command.existingDesignOrderId()));
            prepress.setClientPlateType(ClientPlateType.fromValue(command.clientPlateType()));
        }
        prepress.setHasDesignCost(Boolean.TRUE.equals(command.hasDesignCost()));
        prepress.setDesignCost(prepress.isHasDesignCost() ? command.designCost() : null);
        prepress.setClientSuppliesPlates(command.clientSuppliesPlates());
        prepress.setNewPlateCost(command.newPlateCost());
        prepress.setDieCutLine(Boolean.TRUE.equals(command.dieCutLine()));
        prepress.setUvReserve(Boolean.TRUE.equals(command.uvReserve()));
        prepress.setStamping(Boolean.TRUE.equals(command.stamping()));
        prepress.setEmbossing(Boolean.TRUE.equals(command.embossing()));
        prepress.setPrepressDiscountType(DiscountType.fromValue(command.prepressDiscountType()));
        prepress.setPrepressDiscountValue(command.prepressDiscountValue());

        if (command.assemblyPriceId() != null && !command.assemblyPriceId().isBlank()) {
            AssemblyPrice assembly = assemblyPriceRepository.findById(command.assemblyPriceId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "ASSEMBLY_PRICE_NOT_FOUND", "Precio de montaje no encontrado"));
            if (!companyId.equals(assembly.getCompanyId())) {
                throw new ResourceNotFoundException("ASSEMBLY_PRICE_NOT_FOUND", "Precio de montaje no encontrado");
            }
            prepress.setAssemblyPriceId(assembly.getAssemblyPriceId());
            prepress.setAssemblyPriceName(assembly.getName());
            prepress.setAssemblyPriceCost(assembly.getCost());
        } else {
            prepress.setAssemblyPriceId(null);
            prepress.setAssemblyPriceName(null);
            prepress.setAssemblyPriceCost(null);
        }

        List<Plate> plates = buildPlates(order, companyId, command.plates());
        prepress.setTotalPlatesValue(ProductionOrderCalculator.calculateTotalPlatesValue(plates));
        if (Boolean.TRUE.equals(command.completed())) {
            prepress.setPrepressCompletedAt(support.now());
        }

        order.setPrepress(prepress);
        order.setPlates(plates);
        // Al reemplazar planchas se invalidan hijos dependientes (corte/impresión/postprensa).
        order.setPaperRows(List.of());
        order.setPrints(List.of());
        order.setPostpressRecords(List.of());
        operatorsApplier.apply(
                order,
                companyId,
                command.operators(),
                command.operatorUserId(),
                ProductionOrderStage.PREPRESS
        );
        outsourcedStagesApplier.applySingle(
                order,
                withDefaultStage(command.outsourcedPricing(), ProductionOrderStage.PREPRESS)
        );
        order.setUpdatedAt(support.now());
        order.setUpdatedBy(userId);
        ProductionOrder saved = support.repository().save(order);
        outsourcedItemUsagesApplier.applyPhase(
                saved,
                ProductionOrderCostingCoordinator.PHASE_PREPRESS,
                command.outsourcedItemUsages()
        );
        ProductionOrder priced = costing.afterPrepress(saved, command.machineUsages(), command.plannedWastePercentage());
        if (priced.isEstimatesFrozen()) {
            syncFrozenPlateBaselines.ensureMissingPlates(
                    priced,
                    baselineLineRepository.findByProductionOrderId(companyId, priced.getProductionOrderId())
            );
        }
        return priced;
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

    private void validateRules(UpdateProductionOrderPrepressCommand command, String companyId, ProductionOrder order) {
        List<String> errors = new ArrayList<>();
        if (command.isNewDesign() == null) {
            errors.add("isNewDesign: obligatorio");
        } else if (Boolean.FALSE.equals(command.isNewDesign())) {
            if (command.existingDesignOrderId() == null || command.existingDesignOrderId().isBlank()) {
                errors.add("existingDesignOrderId: obligatorio cuando isNewDesign=false");
            } else {
                ProductionOrder existing = support.repository().findSummaryById(command.existingDesignOrderId())
                        .orElse(null);
                if (existing == null || !companyId.equals(existing.getCompanyId())) {
                    errors.add("existingDesignOrderId: orden de diseño no encontrada");
                }
            }
            if (command.clientPlateType() == null || command.clientPlateType().isBlank()) {
                errors.add("clientPlateType: obligatorio cuando isNewDesign=false");
            } else {
                try {
                    ClientPlateType.fromValue(command.clientPlateType());
                } catch (IllegalArgumentException ex) {
                    errors.add("clientPlateType: valor inválido");
                }
            }
        }
        if (Boolean.TRUE.equals(command.hasDesignCost()) && command.designCost() == null) {
            errors.add("designCost: obligatorio cuando hasDesignCost=true");
        }
        if (command.plates() != null) {
            for (int i = 0; i < command.plates().size(); i++) {
                var plate = command.plates().get(i);
                if (plate.colors() == null || plate.colors().isBlank()) {
                    errors.add("plates[" + i + "].colors: obligatorio");
                }
                if (plate.quantity() == null || plate.quantity() <= 0) {
                    errors.add("plates[" + i + "].quantity: debe ser mayor que 0");
                }
                if (plate.sheetWidthCm() != null && plate.sheetWidthCm().compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add("plates[" + i + "].sheetWidthCm: debe ser mayor que 0");
                }
                if (plate.sheetHeightCm() != null && plate.sheetHeightCm().compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add("plates[" + i + "].sheetHeightCm: debe ser mayor que 0");
                }
                if (Boolean.TRUE.equals(plate.plateReplacement())
                        && (plate.replacementQuantity() == null || plate.replacementQuantity() <= 0)) {
                    errors.add("plates[" + i + "].replacementQuantity: obligatorio cuando plateReplacement=true");
                }
            }
            validatePrintMachines(command.plates(), companyId, order, errors);
            plateMountingValidator.validate(command.plates(), companyId, persistedPlatesById(order), errors);
        }
        if (!errors.isEmpty()) {
            throw new ProductionOrderBusinessRuleException("Regla de negocio incumplida", errors);
        }
    }

    /**
     * Máquina de impresión por registro de planchas:
     * obligatoria en registros nuevos (los antiguos sin máquina no se bloquean), debe ser una máquina de
     * impresión de la compañía y el tamaño hoja debe respetar los límites configurados en ella.
     * Una máquina inactiva solo se acepta si es la que el registro ya tenía guardada.
     */
    private static Map<String, Plate> persistedPlatesById(ProductionOrder order) {
        Map<String, Plate> byId = new HashMap<>();
        if (order != null && order.getPlates() != null) {
            for (Plate persisted : order.getPlates()) {
                byId.put(persisted.getPlateId(), persisted);
            }
        }
        return byId;
    }

    private void validatePrintMachines(
            List<UpdateProductionOrderPrepressCommand.PlateInput> plates,
            String companyId,
            ProductionOrder order,
            List<String> errors
    ) {
        Map<String, Plate> persistedById = new HashMap<>();
        if (order != null && order.getPlates() != null) {
            for (Plate persisted : order.getPlates()) {
                persistedById.put(persisted.getPlateId(), persisted);
            }
        }
        Map<String, Machine> machineCache = new HashMap<>();
        for (int i = 0; i < plates.size(); i++) {
            var plate = plates.get(i);
            String field = "plates[" + i + "].printMachineId";
            String machineId = trimToNull(plate.printMachineId());
            String plateId = trimToNull(plate.plateId());
            Plate persisted = plateId == null ? null : persistedById.get(plateId);
            if (machineId == null) {
                // Solo un registro antiguo (ya guardado sin máquina) puede seguir sin ella.
                boolean legacy = persisted != null && persisted.getPrintMachineId() == null;
                if (!legacy) {
                    errors.add(field + ": la máquina de impresión es obligatoria");
                }
                continue;
            }
            Machine machine = machineCache.computeIfAbsent(machineId, id -> machineRepository.findById(id).orElse(null));
            if (machine == null || !companyId.equals(machine.getCompanyId())) {
                errors.add(field + ": máquina de impresión no encontrada");
                continue;
            }
            if (!machine.getMachineType().isPrinting()) {
                errors.add(field + ": debe ser una máquina de impresión");
                continue;
            }
            boolean keepsSavedMachine = persisted != null && machineId.equals(persisted.getPrintMachineId());
            if (!machine.isState() && !keepsSavedMachine) {
                errors.add(field + ": la máquina " + machine.getName() + " está inactiva");
                continue;
            }
            for (String violation : machine.getPrintSheetLimits()
                    .violations(plate.sheetWidthCm(), plate.sheetHeightCm())) {
                errors.add(field + ": " + violation + " (máquina " + machine.getName() + ")");
            }
        }
    }

    private List<Plate> buildPlates(
            ProductionOrder order,
            String companyId,
            List<UpdateProductionOrderPrepressCommand.PlateInput> inputs
    ) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        List<Plate> plates = new ArrayList<>();
        for (UpdateProductionOrderPrepressCommand.PlateInput input : inputs) {
            Plate plate = new Plate();
            if (input.plateId() != null && !input.plateId().isBlank()) {
                plate.setPlateId(input.plateId().trim());
            }
            plate.setCompanyId(companyId);
            plate.setProductionOrderId(order.getProductionOrderId());
            plate.setColors(input.colors().trim());
            plate.setQuantity(input.quantity());
            plate.setCavities(input.cavities());
            plate.setSheetWidthCm(input.sheetWidthCm());
            plate.setSheetHeightCm(input.sheetHeightCm());
            plate.setPrintMachineId(trimToNull(input.printMachineId()));
            plate.setSurplus(input.surplus());
            plate.setPlatesCount(input.platesCount());
            plate.setDetail(trimToNull(input.detail()));
            plate.setObservation(trimToNull(input.observation()));
            plate.setManualEntry(Boolean.TRUE.equals(input.manualEntry()));
            plate.setPlateSupply(trimToNull(input.plateSupply()));
            plate.setPlateReplacement(Boolean.TRUE.equals(input.plateReplacement()));
            plate.setReplacementQuantity(plate.isPlateReplacement() ? input.replacementQuantity() : null);
            plate.setMounting(PlateMountingValidator.toMounting(input.mounting()));

            if (input.plateTypeId() != null && !input.plateTypeId().isBlank()) {
                PlateType type = plateTypeRepository.findById(input.plateTypeId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "PLATE_TYPE_NOT_FOUND", "Tipo de plancha no encontrado"));
                if (!companyId.equals(type.getCompanyId())) {
                    throw new ResourceNotFoundException("PLATE_TYPE_NOT_FOUND", "Tipo de plancha no encontrado");
                }
                plate.setPlateTypeId(type.getPlateTypeId());
                plate.setPlateName(type.getName());
                plate.setPlateSize(formatSize(type.getWidth(), type.getHeight(), type.getUnit()));
                BigDecimal effectivePrice = input.platePrice() != null && input.platePrice().signum() >= 0
                        ? input.platePrice()
                        : type.getValue();
                plate.setPlatePrice(effectivePrice);
            } else {
                plate.setPlateTypeId(null);
                plate.setPlateName(trimToNull(input.plateName()));
                plate.setPlateSize(trimToNull(input.plateSize()));
                plate.setPlatePrice(input.platePrice());
            }

            plate.setGoodSizes(ProductionOrderCalculator.calculateGoodSizes(plate.getQuantity(), plate.getCavities()));
            if ("client-supplies".equalsIgnoreCase(plate.getPlateSupply())) {
                plate.setTotalValue(ProductionOrderCalculator.money(BigDecimal.ZERO));
            } else {
                plate.setTotalValue(ProductionOrderCalculator.calculatePlateTotalValue(
                        plate.getPlatePrice(),
                        Objects.requireNonNullElse(plate.getPlatesCount(), 1)
                ));
            }
            plates.add(plate);
        }
        return plates;
    }

    private static String formatSize(BigDecimal width, BigDecimal height, String unit) {
        if (width == null || height == null) {
            return null;
        }
        String u = unit == null ? "" : unit;
        return width.stripTrailingZeros().toPlainString() + "x"
                + height.stripTrailingZeros().toPlainString() + u;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
