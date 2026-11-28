package com.inkcore.domain.productionorder.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Raíz del agregado Orden de Producción ({@code indicolors.production_orders}).
 * <p>
 * Concentra las especificaciones y las colecciones de cada paso del wizard. Los
 * totales calculados en servidor se asignan desde
 * {@code ProductionOrderCalculator} en los casos de uso.
 */
public final class ProductionOrder {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_ANULADA = "ANULADA";
    public static final int DEFAULT_ROUNDING_MARGIN = 2;

    private String productionOrderId;
    private String companyId;
    private String orderNumber;
    private Long version;

    private String clientId;
    private String workName;
    private String sellerId;
    private LocalDate orderDate;
    private int requestedQuantity;
    private Integer proposalQuantity1;
    private Integer proposalQuantity2;
    /** Medida final de la pieza (mm), sin sangrado. Null en órdenes antiguas. */
    private java.math.BigDecimal finalWidthMm;
    private java.math.BigDecimal finalHeightMm;
    private LocalDateTime specificationsCompletedAt;

    private LocalDateTime cuttingCompletedAt;
    private LocalDateTime printingCompletedAt;
    private LocalDateTime finishedProductsCompletedAt;
    private LocalDateTime finishingProcessesCompletedAt;

    private Boolean clientSuppliesPaperDefault;
    private Integer roundingMargin;

    /** Posición de trabajo de la orden completa. 1 es la siguiente en todas las etapas. */
    private int priorityRank;

    private String status;
    private boolean state;
    private LocalDateTime estimatesFrozenAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;

    private PrepressDetails prepress;
    private BillingDetails billing;
    private List<OperatorAssignment> operators = new ArrayList<>();
    private List<StageDiscount> stageDiscounts = new ArrayList<>();
    private List<OutsourcedStage> outsourcedStages = new ArrayList<>();
    private List<Plate> plates = new ArrayList<>();
    private List<PaperRow> paperRows = new ArrayList<>();
    private List<PrintConfig> prints = new ArrayList<>();
    private List<PostpressRecord> postpressRecords = new ArrayList<>();
    private List<MachineUsage> machineUsages = new ArrayList<>();
    private List<OutsourcedItemUsage> outsourcedItemUsages = new ArrayList<>();
    private List<WasteRecord> wasteRecords = new ArrayList<>();
    private BigDecimal plannedOperationalWastePercentage;
    private BigDecimal plannedCutMakereadyQuantity;
    private BigDecimal plannedOperationalMakereadyQuantity;
    private BigDecimal phaseEstimatedMachineCost;
    private BigDecimal phaseEstimatedWasteCost;
    /** Suma vigente de adicionales negociados. No se persiste en production_orders; se hidrata al leer. */
    private BigDecimal negotiatedAdditionsTotal;

    private ProductionOrder() {
    }

    public static ProductionOrder createNew(
            String companyId,
            String orderNumber,
            String clientId,
            String workName,
            String sellerId,
            LocalDate orderDate,
            Integer requestedQuantity,
            Integer proposalQuantity1,
            Integer proposalQuantity2,
            String createdBy,
            LocalDateTime now
    ) {
        requireNotBlank(companyId, "La empresa es obligatoria");
        requireNotBlank(orderNumber, "El número de orden es obligatorio");
        requireNotBlank(clientId, "El cliente es obligatorio");
        requireNotBlank(workName, "El nombre del trabajo es obligatorio");
        if (requestedQuantity == null || requestedQuantity <= 0) {
            throw new IllegalArgumentException("La cantidad solicitada debe ser mayor que 0");
        }
        requireNonNegative(proposalQuantity1, "La cantidad de la propuesta 1 no puede ser negativa");
        requireNonNegative(proposalQuantity2, "La cantidad de la propuesta 2 no puede ser negativa");

        ProductionOrder order = new ProductionOrder();
        order.productionOrderId = UUID.randomUUID().toString();
        order.companyId = companyId.trim();
        order.orderNumber = orderNumber.trim();
        order.version = null;
        order.clientId = clientId.trim();
        order.workName = workName.trim();
        order.sellerId = blankToNull(sellerId);
        order.orderDate = orderDate == null ? now.toLocalDate() : orderDate;
        order.requestedQuantity = requestedQuantity;
        order.proposalQuantity1 = proposalQuantity1;
        order.proposalQuantity2 = proposalQuantity2;
        order.specificationsCompletedAt = now;
        order.roundingMargin = DEFAULT_ROUNDING_MARGIN;
        order.status = STATUS_PENDING;
        order.state = true;
        order.createdAt = now;
        order.updatedAt = now;
        order.createdBy = blankToNull(createdBy);
        order.updatedBy = blankToNull(createdBy);
        return order;
    }

    public static ProductionOrder reconstitute() {
        return new ProductionOrder();
    }

    /**
     * Reemplaza las especificaciones sin tocar los pasos posteriores.
     */
    public void updateSpecifications(
            String clientId,
            String workName,
            String sellerId,
            LocalDate orderDate,
            Integer requestedQuantity,
            Integer proposalQuantity1,
            Integer proposalQuantity2,
            LocalDateTime now
    ) {
        requireNotBlank(clientId, "El cliente es obligatorio");
        requireNotBlank(workName, "El nombre del trabajo es obligatorio");
        if (requestedQuantity == null || requestedQuantity <= 0) {
            throw new IllegalArgumentException("La cantidad solicitada debe ser mayor que 0");
        }
        requireNonNegative(proposalQuantity1, "La cantidad de la propuesta 1 no puede ser negativa");
        requireNonNegative(proposalQuantity2, "La cantidad de la propuesta 2 no puede ser negativa");

        this.clientId = clientId.trim();
        this.workName = workName.trim();
        this.sellerId = blankToNull(sellerId);
        if (orderDate != null) {
            this.orderDate = orderDate;
        }
        this.requestedQuantity = requestedQuantity;
        this.proposalQuantity1 = proposalQuantity1;
        this.proposalQuantity2 = proposalQuantity2;
        this.specificationsCompletedAt = now;
        this.updatedAt = now;
    }

    /**
     * Fija la posición de trabajo de la orden completa. 1 es la primera.
     */
    public void assignPriorityRank(int rank) {
        if (rank < 1) {
            throw new IllegalArgumentException("La prioridad debe ser mayor que 0");
        }
        this.priorityRank = rank;
    }

    /**
     * Deja un único operador por etapa (UNIQUE order_id, stage).
     * Si {@code userId} es null/blank, elimina el responsable de esa etapa.
     */
    public void upsertOperator(ProductionOrderStage stage, String userId) {
        upsertOperator(stage, userId, null);
    }

    public void upsertOperator(ProductionOrderStage stage, String userId, String roleCode) {
        if (stage == null) {
            return;
        }
        operators.removeIf(operator -> operator.getStage() == stage);
        if (userId == null || userId.isBlank()) {
            return;
        }
        operators.add(OperatorAssignment.of(
                companyId, productionOrderId, stage, userId.trim(), roleCode));
    }

    /**
     * Reemplazo total del set de responsables de la OP (replace-all).
     */
    public void replaceOperators(List<OperatorAssignment> next) {
        this.operators = next == null ? new ArrayList<>() : new ArrayList<>(next);
    }

    /**
     * Deja un único descuento por etapa (UNIQUE order_id, stage).
     */
    public void upsertStageDiscount(ProductionOrderStage stage, DiscountType type, BigDecimal value) {
        if (stage == null) {
            return;
        }
        stageDiscounts.removeIf(discount -> discount.getStage() == stage);
        if (type == null && value == null) {
            return;
        }
        stageDiscounts.add(StageDiscount.of(companyId, productionOrderId, stage, type, value));
    }

    /**
     * Deja una única configuración de tercerización por etapa (UNIQUE order_id, stage).
     */
    public void upsertOutsourcedStage(OutsourcedStage stageRow) {
        if (stageRow == null || stageRow.getStage() == null || stageRow.getStage() == ProductionOrderStage.BILLING) {
            return;
        }
        ProductionOrderStage stage = stageRow.getStage();
        outsourcedStages.removeIf(row -> row.getStage() == stage);
        stageRow.setCompanyId(companyId);
        stageRow.setProductionOrderId(productionOrderId);
        outsourcedStages.add(stageRow);
    }

    public void replaceOutsourcedStages(List<OutsourcedStage> next) {
        this.outsourcedStages = next == null ? new ArrayList<>() : new ArrayList<>(next);
    }

    public Optional<Plate> findPlate(String plateId) {
        if (plateId == null) {
            return Optional.empty();
        }
        return plates.stream().filter(plate -> plateId.equals(plate.getPlateId())).findFirst();
    }

    public boolean hasOperators() {
        return !operators.isEmpty();
    }

    public boolean isBilled() {
        return billing != null && billing.getBillingCompletedAt() != null;
    }

    public int effectiveRoundingMargin() {
        return roundingMargin == null ? DEFAULT_ROUNDING_MARGIN : roundingMargin;
    }

    private static void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private static void requireNonNegative(Integer value, String message) {
        if (value != null && value < 0) {
            throw new IllegalArgumentException(message);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public String getProductionOrderId() {
        return productionOrderId;
    }

    public void setProductionOrderId(String productionOrderId) {
        this.productionOrderId = productionOrderId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getWorkName() {
        return workName;
    }

    public void setWorkName(String workName) {
        this.workName = workName;
    }

    public String getSellerId() {
        return sellerId;
    }

    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(LocalDate orderDate) {
        this.orderDate = orderDate;
    }

    /**
     * Aplica la medida final de la pieza con las reglas de {@link PieceFinalSize}.
     *
     * @param newOrder true al crear la orden (la medida es obligatoria)
     */
    public void applyFinalPieceSize(java.math.BigDecimal widthMm, java.math.BigDecimal heightMm, boolean newOrder) {
        PieceFinalSize size = PieceFinalSize.resolve(
                widthMm, heightMm, newOrder, PieceFinalSize.ofNullable(finalWidthMm, finalHeightMm));
        this.finalWidthMm = size == null ? null : size.widthMm();
        this.finalHeightMm = size == null ? null : size.heightMm();
    }

    public java.math.BigDecimal getFinalWidthMm() {
        return finalWidthMm;
    }

    public void setFinalWidthMm(java.math.BigDecimal finalWidthMm) {
        this.finalWidthMm = finalWidthMm;
    }

    public java.math.BigDecimal getFinalHeightMm() {
        return finalHeightMm;
    }

    public void setFinalHeightMm(java.math.BigDecimal finalHeightMm) {
        this.finalHeightMm = finalHeightMm;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }

    public void setRequestedQuantity(int requestedQuantity) {
        this.requestedQuantity = requestedQuantity;
    }

    public Integer getProposalQuantity1() {
        return proposalQuantity1;
    }

    public void setProposalQuantity1(Integer proposalQuantity1) {
        this.proposalQuantity1 = proposalQuantity1;
    }

    public Integer getProposalQuantity2() {
        return proposalQuantity2;
    }

    public void setProposalQuantity2(Integer proposalQuantity2) {
        this.proposalQuantity2 = proposalQuantity2;
    }

    public LocalDateTime getSpecificationsCompletedAt() {
        return specificationsCompletedAt;
    }

    public void setSpecificationsCompletedAt(LocalDateTime specificationsCompletedAt) {
        this.specificationsCompletedAt = specificationsCompletedAt;
    }

    public LocalDateTime getCuttingCompletedAt() {
        return cuttingCompletedAt;
    }

    public void setCuttingCompletedAt(LocalDateTime cuttingCompletedAt) {
        this.cuttingCompletedAt = cuttingCompletedAt;
    }

    public LocalDateTime getPrintingCompletedAt() {
        return printingCompletedAt;
    }

    public void setPrintingCompletedAt(LocalDateTime printingCompletedAt) {
        this.printingCompletedAt = printingCompletedAt;
    }

    public LocalDateTime getFinishedProductsCompletedAt() {
        return finishedProductsCompletedAt;
    }

    public void setFinishedProductsCompletedAt(LocalDateTime finishedProductsCompletedAt) {
        this.finishedProductsCompletedAt = finishedProductsCompletedAt;
    }

    public LocalDateTime getFinishingProcessesCompletedAt() {
        return finishingProcessesCompletedAt;
    }

    public void setFinishingProcessesCompletedAt(LocalDateTime finishingProcessesCompletedAt) {
        this.finishingProcessesCompletedAt = finishingProcessesCompletedAt;
    }

    public Boolean getClientSuppliesPaperDefault() {
        return clientSuppliesPaperDefault;
    }

    public void setClientSuppliesPaperDefault(Boolean clientSuppliesPaperDefault) {
        this.clientSuppliesPaperDefault = clientSuppliesPaperDefault;
    }

    public Integer getRoundingMargin() {
        return roundingMargin;
    }

    public void setRoundingMargin(Integer roundingMargin) {
        this.roundingMargin = roundingMargin;
    }

    public int getPriorityRank() {
        return priorityRank;
    }

    public void setPriorityRank(int priorityRank) {
        this.priorityRank = priorityRank;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isState() {
        return state;
    }

    public void setState(boolean state) {
        this.state = state;
    }

    public LocalDateTime getEstimatesFrozenAt() {
        return estimatesFrozenAt;
    }

    public void setEstimatesFrozenAt(LocalDateTime estimatesFrozenAt) {
        this.estimatesFrozenAt = estimatesFrozenAt;
    }

    public boolean isEstimatesFrozen() {
        return estimatesFrozenAt != null;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public PrepressDetails getPrepress() {
        return prepress;
    }

    public void setPrepress(PrepressDetails prepress) {
        this.prepress = prepress;
    }

    public BillingDetails getBilling() {
        return billing;
    }

    public void setBilling(BillingDetails billing) {
        this.billing = billing;
    }

    public List<OperatorAssignment> getOperators() {
        return operators;
    }

    public void setOperators(List<OperatorAssignment> operators) {
        this.operators = operators == null ? new ArrayList<>() : new ArrayList<>(operators);
    }

    public List<StageDiscount> getStageDiscounts() {
        return stageDiscounts;
    }

    public void setStageDiscounts(List<StageDiscount> stageDiscounts) {
        this.stageDiscounts = stageDiscounts == null ? new ArrayList<>() : new ArrayList<>(stageDiscounts);
    }

    public List<OutsourcedStage> getOutsourcedStages() {
        return outsourcedStages;
    }

    public void setOutsourcedStages(List<OutsourcedStage> outsourcedStages) {
        this.outsourcedStages = outsourcedStages == null ? new ArrayList<>() : new ArrayList<>(outsourcedStages);
    }

    public List<Plate> getPlates() {
        return plates;
    }

    public void setPlates(List<Plate> plates) {
        this.plates = plates == null ? new ArrayList<>() : new ArrayList<>(plates);
    }

    public List<PaperRow> getPaperRows() {
        return paperRows;
    }

    public void setPaperRows(List<PaperRow> paperRows) {
        this.paperRows = paperRows == null ? new ArrayList<>() : new ArrayList<>(paperRows);
    }

    public List<PrintConfig> getPrints() {
        return prints;
    }

    public void setPrints(List<PrintConfig> prints) {
        this.prints = prints == null ? new ArrayList<>() : new ArrayList<>(prints);
    }

    public List<PostpressRecord> getPostpressRecords() {
        return postpressRecords;
    }

    public void setPostpressRecords(List<PostpressRecord> postpressRecords) {
        this.postpressRecords = postpressRecords == null ? new ArrayList<>() : new ArrayList<>(postpressRecords);
    }

    public List<MachineUsage> getMachineUsages() {
        return machineUsages;
    }

    public void setMachineUsages(List<MachineUsage> machineUsages) {
        this.machineUsages = machineUsages == null ? new ArrayList<>() : new ArrayList<>(machineUsages);
    }

    public List<OutsourcedItemUsage> getOutsourcedItemUsages() {
        return outsourcedItemUsages;
    }

    public void setOutsourcedItemUsages(List<OutsourcedItemUsage> outsourcedItemUsages) {
        this.outsourcedItemUsages = outsourcedItemUsages == null
                ? new ArrayList<>()
                : new ArrayList<>(outsourcedItemUsages);
    }

    public List<WasteRecord> getWasteRecords() {
        return wasteRecords;
    }

    public void setWasteRecords(List<WasteRecord> wasteRecords) {
        this.wasteRecords = wasteRecords == null ? new ArrayList<>() : new ArrayList<>(wasteRecords);
    }

    public BigDecimal getPlannedOperationalWastePercentage() {
        return plannedOperationalWastePercentage;
    }

    public void setPlannedOperationalWastePercentage(BigDecimal plannedOperationalWastePercentage) {
        this.plannedOperationalWastePercentage = plannedOperationalWastePercentage;
    }

    public BigDecimal getPlannedCutMakereadyQuantity() {
        return plannedCutMakereadyQuantity;
    }

    public void setPlannedCutMakereadyQuantity(BigDecimal plannedCutMakereadyQuantity) {
        this.plannedCutMakereadyQuantity = plannedCutMakereadyQuantity;
    }

    public BigDecimal getPlannedOperationalMakereadyQuantity() {
        return plannedOperationalMakereadyQuantity;
    }

    public void setPlannedOperationalMakereadyQuantity(BigDecimal plannedOperationalMakereadyQuantity) {
        this.plannedOperationalMakereadyQuantity = plannedOperationalMakereadyQuantity;
    }

    public BigDecimal getPhaseEstimatedMachineCost() {
        return phaseEstimatedMachineCost;
    }

    public void setPhaseEstimatedMachineCost(BigDecimal phaseEstimatedMachineCost) {
        this.phaseEstimatedMachineCost = phaseEstimatedMachineCost;
    }

    public BigDecimal getPhaseEstimatedWasteCost() {
        return phaseEstimatedWasteCost;
    }

    public void setPhaseEstimatedWasteCost(BigDecimal phaseEstimatedWasteCost) {
        this.phaseEstimatedWasteCost = phaseEstimatedWasteCost;
    }

    public BigDecimal getNegotiatedAdditionsTotal() {
        return negotiatedAdditionsTotal == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : negotiatedAdditionsTotal;
    }

    public void setNegotiatedAdditionsTotal(BigDecimal negotiatedAdditionsTotal) {
        this.negotiatedAdditionsTotal = negotiatedAdditionsTotal;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProductionOrder that)) {
            return false;
        }
        return Objects.equals(productionOrderId, that.productionOrderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productionOrderId);
    }
}
