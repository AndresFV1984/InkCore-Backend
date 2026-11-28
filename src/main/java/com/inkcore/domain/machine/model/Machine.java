package com.inkcore.domain.machine.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Catálogo de máquinas. {@code cost_per_hour} lo calcula la base (columna
 * generada); el dominio solo valida los insumos.
 * <p>
 * Solo una máquina {@code preferred} por compañía y {@link MachineType};
 * esa es la que se precarga al crear una Orden de Producción.
 * <p>
 * Para {@link MachineType#IMPRESION_PREAJUSTE}, {@code inkZones} y
 * {@code usableWidthMm} son obligatorios (geometría CPC del tintero).
 */
public final class Machine {

    private final String machineId;
    private final String companyId;
    private final String name;
    private final MachineType machineType;
    private final String manufacturer;
    private final String model;
    private final BigDecimal purchaseCost;
    private final BigDecimal usefulLifeYears;
    private final BigDecimal annualMaintenanceCost;
    private final BigDecimal monthlyOperatorCost;
    private final BigDecimal energyCostPerHour;
    private final BigDecimal productiveHoursPerYear;
    private final BigDecimal costPerHour;
    private final int setupMinutes;
    private final Integer inkZones;
    private final BigDecimal usableWidthMm;
    private final PrintSheetLimits printSheetLimits;
    private final boolean preferred;
    private final boolean state;
    private final LocalDate creationDate;
    private final LocalDateTime updatedAt;

    private Machine(
            String machineId,
            String companyId,
            String name,
            MachineType machineType,
            String manufacturer,
            String model,
            BigDecimal purchaseCost,
            BigDecimal usefulLifeYears,
            BigDecimal annualMaintenanceCost,
            BigDecimal monthlyOperatorCost,
            BigDecimal energyCostPerHour,
            BigDecimal productiveHoursPerYear,
            BigDecimal costPerHour,
            int setupMinutes,
            Integer inkZones,
            BigDecimal usableWidthMm,
            PrintSheetLimits printSheetLimits,
            boolean preferred,
            boolean state,
            LocalDate creationDate,
            LocalDateTime updatedAt
    ) {
        this.machineId = machineId;
        this.companyId = companyId;
        this.name = name;
        this.machineType = machineType;
        this.manufacturer = manufacturer;
        this.model = model;
        this.purchaseCost = purchaseCost;
        this.usefulLifeYears = usefulLifeYears;
        this.annualMaintenanceCost = annualMaintenanceCost;
        this.monthlyOperatorCost = monthlyOperatorCost;
        this.energyCostPerHour = energyCostPerHour;
        this.productiveHoursPerYear = productiveHoursPerYear;
        this.costPerHour = costPerHour;
        this.setupMinutes = setupMinutes;
        this.inkZones = inkZones;
        this.usableWidthMm = usableWidthMm;
        this.printSheetLimits = printSheetLimits == null ? PrintSheetLimits.NONE : printSheetLimits;
        this.preferred = preferred;
        this.state = state;
        this.creationDate = creationDate;
        this.updatedAt = updatedAt;
    }

    public static Machine createNew(
            String companyId,
            String name,
            MachineType machineType,
            String manufacturer,
            String model,
            BigDecimal purchaseCost,
            BigDecimal usefulLifeYears,
            BigDecimal annualMaintenanceCost,
            BigDecimal monthlyOperatorCost,
            BigDecimal energyCostPerHour,
            BigDecimal productiveHoursPerYear,
            Integer setupMinutes,
            Integer inkZones,
            BigDecimal usableWidthMm,
            PrintSheetLimits printSheetLimits,
            boolean preferred,
            boolean state,
            LocalDate creationDate,
            LocalDateTime updatedAt
    ) {
        requireNotBlank(companyId, "La empresa es obligatoria");
        requireNotBlank(name, "El nombre es obligatorio");
        if (machineType == null) {
            throw new IllegalArgumentException("El tipo de máquina es obligatorio");
        }
        CpcGeometry geometry = normalizeCpcGeometry(machineType, inkZones, usableWidthMm);
        PrintSheetLimits sheetLimits = normalizePrintSheetLimits(machineType, printSheetLimits);
        return new Machine(
                UUID.randomUUID().toString(),
                companyId.trim(),
                name.trim(),
                machineType,
                blankToNull(manufacturer),
                blankToNull(model),
                nonNegativeMoney(purchaseCost, "El costo de adquisición es obligatorio y no puede ser negativo"),
                positive(usefulLifeYears, "La vida útil debe ser mayor que 0"),
                nonNegativeMoney(zeroIfNull(annualMaintenanceCost), "El mantenimiento anual no puede ser negativo"),
                nonNegativeMoney(zeroIfNull(monthlyOperatorCost), "El costo mensual del operario no puede ser negativo"),
                nonNegativeMoney(zeroIfNull(energyCostPerHour), "El costo de energía por hora no puede ser negativo"),
                positive(productiveHoursPerYear, "Las horas productivas al año deben ser mayores que 0"),
                null,
                nonNegativeMinutes(setupMinutes),
                geometry.inkZones(),
                geometry.usableWidthMm(),
                sheetLimits,
                preferred,
                state,
                creationDate,
                updatedAt
        );
    }

    public Machine update(
            String name,
            MachineType machineType,
            String manufacturer,
            String model,
            BigDecimal purchaseCost,
            BigDecimal usefulLifeYears,
            BigDecimal annualMaintenanceCost,
            BigDecimal monthlyOperatorCost,
            BigDecimal energyCostPerHour,
            BigDecimal productiveHoursPerYear,
            Integer setupMinutes,
            Integer inkZones,
            BigDecimal usableWidthMm,
            PrintSheetLimits printSheetLimits,
            boolean preferred,
            boolean state,
            LocalDateTime updatedAt
    ) {
        requireNotBlank(name, "El nombre es obligatorio");
        if (machineType == null) {
            throw new IllegalArgumentException("El tipo de máquina es obligatorio");
        }
        CpcGeometry geometry = normalizeCpcGeometry(machineType, inkZones, usableWidthMm);
        PrintSheetLimits sheetLimits = normalizePrintSheetLimits(machineType, printSheetLimits);
        return new Machine(
                this.machineId,
                this.companyId,
                name.trim(),
                machineType,
                blankToNull(manufacturer),
                blankToNull(model),
                nonNegativeMoney(purchaseCost, "El costo de adquisición es obligatorio y no puede ser negativo"),
                positive(usefulLifeYears, "La vida útil debe ser mayor que 0"),
                nonNegativeMoney(zeroIfNull(annualMaintenanceCost), "El mantenimiento anual no puede ser negativo"),
                nonNegativeMoney(zeroIfNull(monthlyOperatorCost), "El costo mensual del operario no puede ser negativo"),
                nonNegativeMoney(zeroIfNull(energyCostPerHour), "El costo de energía por hora no puede ser negativo"),
                positive(productiveHoursPerYear, "Las horas productivas al año deben ser mayores que 0"),
                this.costPerHour,
                nonNegativeMinutes(setupMinutes),
                geometry.inkZones(),
                geometry.usableWidthMm(),
                sheetLimits,
                preferred,
                state,
                this.creationDate,
                updatedAt
        );
    }

    public static Machine reconstitute(
            String machineId,
            String companyId,
            String name,
            MachineType machineType,
            String manufacturer,
            String model,
            BigDecimal purchaseCost,
            BigDecimal usefulLifeYears,
            BigDecimal annualMaintenanceCost,
            BigDecimal monthlyOperatorCost,
            BigDecimal energyCostPerHour,
            BigDecimal productiveHoursPerYear,
            BigDecimal costPerHour,
            int setupMinutes,
            Integer inkZones,
            BigDecimal usableWidthMm,
            PrintSheetLimits printSheetLimits,
            boolean preferred,
            boolean state,
            LocalDate creationDate,
            LocalDateTime updatedAt
    ) {
        return new Machine(
                machineId,
                companyId,
                name,
                machineType,
                manufacturer,
                model,
                purchaseCost,
                usefulLifeYears,
                annualMaintenanceCost,
                monthlyOperatorCost,
                energyCostPerHour,
                productiveHoursPerYear,
                costPerHour,
                setupMinutes,
                inkZones,
                usableWidthMm,
                printSheetLimits,
                preferred,
                state,
                creationDate,
                updatedAt
        );
    }

    /** Los límites de hoja y los márgenes solo aplican a máquinas de impresión; en otros tipos se descartan. */
    private static PrintSheetLimits normalizePrintSheetLimits(MachineType type, PrintSheetLimits limits) {
        if (!type.isPrinting() || limits == null) {
            return PrintSheetLimits.NONE;
        }
        return PrintSheetLimits.of(
                limits.maxWidthMm(), limits.maxHeightMm(), limits.minWidthMm(), limits.minHeightMm(),
                limits.gripperMarginMm(), limits.sideMarginMm(), limits.tailMarginMm());
    }

    private static CpcGeometry normalizeCpcGeometry(
            MachineType type,
            Integer inkZones,
            BigDecimal usableWidthMm
    ) {
        if (type == MachineType.IMPRESION_PREAJUSTE) {
            if (inkZones == null || inkZones < 1) {
                throw new IllegalArgumentException(
                        "Las zonas de tintero CPC son obligatorias y deben ser al menos 1"
                );
            }
            if (usableWidthMm == null || usableWidthMm.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("El ancho útil CPC debe ser mayor que 0");
            }
            return new CpcGeometry(
                    inkZones,
                    usableWidthMm.setScale(3, RoundingMode.HALF_UP)
            );
        }
        return new CpcGeometry(null, null);
    }

    private record CpcGeometry(Integer inkZones, BigDecimal usableWidthMm) {
    }

    private static int nonNegativeMinutes(Integer minutes) {
        int value = minutes == null ? 0 : minutes;
        if (value < 0) {
            throw new IllegalArgumentException("Los minutos de arranque no pueden ser negativos");
        }
        return value;
    }

    private static BigDecimal nonNegativeMoney(BigDecimal value, String message) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(message);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal positive(BigDecimal value, String message) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(message);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public String getMachineId() {
        return machineId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public MachineType getMachineType() {
        return machineType;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public String getModel() {
        return model;
    }

    public BigDecimal getPurchaseCost() {
        return purchaseCost;
    }

    public BigDecimal getUsefulLifeYears() {
        return usefulLifeYears;
    }

    public BigDecimal getAnnualMaintenanceCost() {
        return annualMaintenanceCost;
    }

    public BigDecimal getMonthlyOperatorCost() {
        return monthlyOperatorCost;
    }

    public BigDecimal getEnergyCostPerHour() {
        return energyCostPerHour;
    }

    public BigDecimal getProductiveHoursPerYear() {
        return productiveHoursPerYear;
    }

    public BigDecimal getCostPerHour() {
        return costPerHour;
    }

    public int getSetupMinutes() {
        return setupMinutes;
    }

    public Integer getInkZones() {
        return inkZones;
    }

    public BigDecimal getUsableWidthMm() {
        return usableWidthMm;
    }

    public PrintSheetLimits getPrintSheetLimits() {
        return printSheetLimits;
    }

    public boolean isPreferred() {
        return preferred;
    }

    public boolean isState() {
        return state;
    }

    public LocalDate getCreationDate() {
        return creationDate;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Machine that)) {
            return false;
        }
        return Objects.equals(machineId, that.machineId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(machineId);
    }
}
