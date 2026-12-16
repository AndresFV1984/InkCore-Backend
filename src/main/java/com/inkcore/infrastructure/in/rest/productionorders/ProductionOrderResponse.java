package com.inkcore.infrastructure.in.rest.productionorders;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkcore.domain.productionorder.model.BillingDetails;
import com.inkcore.domain.productionorder.model.ClientCostingMode;
import com.inkcore.domain.productionorder.model.ClientPlateType;
import com.inkcore.domain.productionorder.model.DiscountType;
import com.inkcore.domain.productionorder.model.FlipType;
import com.inkcore.domain.productionorder.model.MachineUsage;
import com.inkcore.domain.productionorder.model.OperatorAssignment;
import com.inkcore.domain.productionorder.model.OutsourcedItemUsage;
import com.inkcore.domain.productionorder.model.OutsourcedStage;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PlateMounting;
import com.inkcore.domain.productionorder.model.PostpressLine;
import com.inkcore.domain.productionorder.model.PostpressRecord;
import com.inkcore.domain.productionorder.model.PrepressDetails;
import com.inkcore.domain.productionorder.model.PrintConfig;
import com.inkcore.domain.productionorder.model.PrintEntry;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStatus;
import com.inkcore.domain.productionorder.model.StageDiscount;
import com.inkcore.domain.productionorder.model.WasteRecord;
import com.inkcore.domain.productionorder.service.ProductionOrderCalculator;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Schema(
        name = "ProductionOrderResponse",
        description = "Orden de Producción (planta). "
                + "GET detalle: agregado completo; totalToCharge se calcula en memoria (no persiste "
                + "quoted_price). GET list: cabecera + outsourcedStages + preprensa ligera; "
                + "totalToCharge = cost_summary.quoted_price (null si aún no se cotizó); "
                + "placas/corte/impresión/postprensa/cobro omitidos (NON_NULL). "
                + "negotiatedAdditionsTotal (ADN vigentes) y amountToCollect (cobro + adicionales). "
                + "customerOrderId/odpNumber son del pedido comercial (customer_orders); "
                + "abonosNumber (ABN-{n}) nace con el pedido. null mientras no haya IN_PROGRESS*."
)
public record ProductionOrderResponse(
        @Schema(example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        String productionOrderId,
        @Schema(example = "company-seed-001")
        String companyId,
        @Schema(
                example = "OP-42",
                maxLength = 20,
                pattern = "^OP-[0-9]+$",
                description = "Consecutivo corto único por empresa, generado por el backend (OP-1, OP-2, …). "
                        + "No se envía en el alta; el front lo usa para mostrar y buscar. Distinto de odpNumber (pedido)."
        )
        String orderNumber,
        @Schema(
                description = "UUID del pedido comercial (customer_orders.customer_order_id). "
                        + "Se crea al pasar la OP a IN_PROGRESS*; null si aún está PENDING/PAUSED/UNDER_REVIEW/etc. "
                        + "No confundir con productionOrderId ni con orderDeliveryId.",
                example = "c0a80163-7b2e-4f1a-9c3d-2e5f6a7b8c9d",
                nullable = true
        )
        String customerOrderId,
        @Schema(
                description = "Número visible del pedido comercial (customer_orders.odp_number = ODP-{n}). "
                        + "Secuencia distinta de order_deliveries.deliveryNumber (ENT-{n}) y de cxcNumber (CXC). "
                        + "null si el pedido aún no existe.",
                example = "ODP-7",
                pattern = "^ODP-[0-9]+$",
                nullable = true
        )
        String odpNumber,
        @Schema(
                description = "Id del agregado de Abonos (accounts_receivable.abonos_number = ABN-{n}). "
                        + "Se crea junto con el pedido al pasar a IN_PROGRESS*. Distinto de paymentNumber (LIQ-{n}).",
                example = "ABN-7",
                pattern = "^ABN-[0-9]+$",
                nullable = true
        )
        String abonosNumber,
        @Schema(description = "Versión optimista", example = "0")
        Long version,
        String clientId,
        String workName,
        String sellerId,
        LocalDate orderDate,
        Integer requestedQuantity,
        @Schema(description = "Ancho final de la pieza (mm), sin sangrado; null en órdenes antiguas", example = "215.50")
        BigDecimal finalWidthMm,
        @Schema(description = "Alto final de la pieza (mm), sin sangrado; null en órdenes antiguas", example = "280.00")
        BigDecimal finalHeightMm,
        @Schema(
                description = "Total del panel Cobro: suma de etapas menos descuentos. "
                        + "No incluye adicionales negociados. En GET detalle se calcula en memoria "
                        + "del agregado (sin sincronizar quoted_price); en GET listado = quoted_price "
                        + "del cost summary. null si aún no se cotizó.",
                example = "1500000.00",
                nullable = true
        )
        BigDecimal totalToCharge,
        @Schema(
                description = "Suma vigente de adicionales negociados (ADN). 0.00 si no hay.",
                example = "180000.00"
        )
        BigDecimal negotiatedAdditionsTotal,
        @Schema(
                description = "Lo que el cliente paga: totalToCharge + negotiatedAdditionsTotal. "
                        + "null solo si no hay costeo ni adicionales. Es la base de Abonos.",
                example = "1680000.00",
                nullable = true
        )
        BigDecimal amountToCollect,
        @Schema(
                description = "Unidades liberadas por planta (station_order_progress.cantidad_disponible); "
                        + "base para disponibilidad comercial. GET list y GET detalle leen el valor "
                        + "persistido (sin recálculo desde eventos). 0 si no hay fila de progreso.",
                example = "1500"
        )
        Integer cantidadDisponible,
        Integer proposalQuantity1,
        Integer proposalQuantity2,
        LocalDateTime specificationsCompletedAt,
        LocalDateTime cuttingCompletedAt,
        LocalDateTime printingCompletedAt,
        LocalDateTime finishedProductsCompletedAt,
        LocalDateTime finishingProcessesCompletedAt,
        Boolean clientSuppliesPaperDefault,
        Integer roundingMargin,
        @Schema(
                description = "Estado de planta. ANULADA reemplaza CANCELLED (alias temporal solo de entrada; "
                        + "en respuestas nunca se expone CANCELLED).",
                example = "ANULADA",
                allowableValues = {
                        "PENDING", "PAUSED", "UNDER_REVIEW", "IN_PROGRESS",
                        "IN_PROGRESS_PREPRESS", "IN_PROGRESS_CUTTING", "IN_PROGRESS_PRINTING",
                        "IN_PROGRESS_FINISHED_PRODUCTS", "IN_PROGRESS_FINISHING",
                        "COMPLETED", "ANULADA"
                }
        )
        String status,
        @Schema(
                description = "Posición de trabajo de la orden completa. 1 es la siguiente en todas las etapas. "
                        + "La define el administrador; el operador la consulta al iniciar.",
                example = "1"
        )
        int priorityRank,
        Boolean state,
        @Schema(
                description = "Momento del freeze de baseline/precio al primer IN_PROGRESS*. "
                        + "null si la cotización aún es editable para comparación estimada.",
                nullable = true,
                example = "2026-09-20T09:15:00"
        )
        LocalDateTime estimatesFrozenAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String createdBy,
        String updatedBy,
        PrepressResponse prepress,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        BillingResponse billing,
        List<OperatorResponse> operators,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<StageDiscountResponse> stageDiscounts,
        @Schema(description = "Etapas tercerizadas (brokered). Si enabled, totalToCharge usa sellPrice de esa etapa.")
        List<OutsourcedStageResponse> outsourcedStages,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Solo en GET detalle / PUT. Ausente en listado (no se hidratan etapas de planta).")
        List<PlateResponse> plates,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Solo en GET detalle / PUT. Ausente en listado.")
        List<PaperRowResponse> paperRows,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Solo en GET detalle / PUT. Ausente en listado.")
        List<PrintResponse> prints,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Solo en GET detalle / PUT. Ausente en listado.")
        List<PostpressRecordResponse> postpressRecords,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Porcentaje de merma operativa aplicado en impresión. null si aún no se cotizó.")
        BigDecimal plannedOperationalWastePercentage,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Pliegos fijos de arranque usados en Corte de papel. 0 si no se cotizó arranque.")
        BigDecimal plannedCutMakereadyQuantity,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Pliegos fijos de arranque usados en Impresión. 0 si no se cotizó arranque.")
        BigDecimal plannedOperationalMakereadyQuantity,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Uso de máquina por fase, con snapshot de costo/hora. Ausente en listado.")
        List<MachineUsageResponse> machineUsages,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Tercerización por plancha (__plate__) o plancha×ítem. Ausente en listado.")
        List<OutsourcedItemUsageResponse> outsourcedItemUsages,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Mermas planificadas y desperdicio real valorizado. Ausente en listado.")
        List<WasteRecordResponse> wasteRecords,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Suma de estimated_machine_cost de la fase recién guardada (preprensa, terminados o acabados). Ausente en GET, corte e impresión.")
        BigDecimal estimatedMachineCost,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Suma de planned_cost de la merma de la fase recién guardada (preprensa, terminados o acabados). Ausente en GET, corte e impresión.")
        BigDecimal estimatedWasteCost
) {
    public static ProductionOrderResponse from(ProductionOrder order) {
        return from(order, 0, null, null, null);
    }

    public static ProductionOrderResponse from(ProductionOrder order, int cantidadDisponible) {
        return from(order, cantidadDisponible, null, null, null);
    }

    public static ProductionOrderResponse from(
            ProductionOrder order,
            int cantidadDisponible,
            String customerOrderId,
            String odpNumber
    ) {
        return from(order, cantidadDisponible, customerOrderId, odpNumber, null);
    }

    public static ProductionOrderResponse from(
            ProductionOrder order,
            int cantidadDisponible,
            String customerOrderId,
            String odpNumber,
            String abonosNumber
    ) {
        return from(order, cantidadDisponible, customerOrderId, odpNumber, abonosNumber, null);
    }

    /**
     * @param totalToChargeOverride si no es null (p. ej. {@code quoted_price} del listado),
     *                              evita recalcular el agregado completo.
     */
    public static ProductionOrderResponse from(
            ProductionOrder order,
            int cantidadDisponible,
            String customerOrderId,
            String odpNumber,
            String abonosNumber,
            BigDecimal totalToChargeOverride
    ) {
        BigDecimal totalToCharge = totalToChargeOverride != null
                ? totalToChargeOverride
                : ProductionOrderCalculator.calculateTotalToCharge(order);
        BigDecimal amountToCollect = totalToChargeOverride != null
                ? amountToCollectFromParts(totalToCharge, order.getNegotiatedAdditionsTotal())
                : ProductionOrderCalculator.calculateAmountToCollect(order);
        return new ProductionOrderResponse(
                order.getProductionOrderId(),
                order.getCompanyId(),
                order.getOrderNumber(),
                customerOrderId,
                odpNumber,
                abonosNumber,
                order.getVersion(),
                order.getClientId(),
                order.getWorkName(),
                order.getSellerId(),
                order.getOrderDate(),
                order.getRequestedQuantity(),
                order.getFinalWidthMm(),
                order.getFinalHeightMm(),
                totalToCharge,
                order.getNegotiatedAdditionsTotal(),
                amountToCollect,
                cantidadDisponible,
                order.getProposalQuantity1(),
                order.getProposalQuantity2(),
                order.getSpecificationsCompletedAt(),
                order.getCuttingCompletedAt(),
                order.getPrintingCompletedAt(),
                order.getFinishedProductsCompletedAt(),
                order.getFinishingProcessesCompletedAt(),
                order.getClientSuppliesPaperDefault(),
                order.getRoundingMargin(),
                ProductionOrderStatus.toWire(order.getStatus()),
                order.getPriorityRank(),
                order.isState(),
                order.getEstimatesFrozenAt(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getCreatedBy(),
                order.getUpdatedBy(),
                PrepressResponse.from(order.getPrepress()),
                BillingResponse.from(order.getBilling()),
                order.getOperators().stream().map(OperatorResponse::from).toList(),
                order.getStageDiscounts().stream().map(StageDiscountResponse::from).toList(),
                order.getOutsourcedStages().stream().map(OutsourcedStageResponse::from).toList(),
                order.getPlates().stream().map(PlateResponse::from).toList(),
                order.getPaperRows().stream().map(PaperRowResponse::from).toList(),
                order.getPrints().stream().map(PrintResponse::from).toList(),
                order.getPostpressRecords().stream().map(PostpressRecordResponse::from).toList(),
                order.getPlannedOperationalWastePercentage(),
                order.getPlannedCutMakereadyQuantity(),
                order.getPlannedOperationalMakereadyQuantity(),
                order.getMachineUsages().stream().map(MachineUsageResponse::from).toList(),
                order.getOutsourcedItemUsages().stream().map(OutsourcedItemUsageResponse::from).toList(),
                order.getWasteRecords().stream().map(WasteRecordResponse::from).toList(),
                order.getPhaseEstimatedMachineCost(),
                order.getPhaseEstimatedWasteCost()
        );
    }

    /**
     * Ítem de GET /list: cabecera de tabla + operadores + tercerización + preprensa ligera.
     * No serializa placas, corte, impresión, postprensa, cobro ni mermas de planta
     * (esas colecciones solo van en GET /get/{id} al abrir la OP).
     */
    public static ProductionOrderResponse fromListItem(
            ProductionOrder order,
            int cantidadDisponible,
            String customerOrderId,
            String odpNumber,
            String abonosNumber,
            BigDecimal quotedPrice
    ) {
        BigDecimal totalToCharge = quotedPrice;
        BigDecimal amountToCollect = amountToCollectFromParts(totalToCharge, order.getNegotiatedAdditionsTotal());
        return new ProductionOrderResponse(
                order.getProductionOrderId(),
                order.getCompanyId(),
                order.getOrderNumber(),
                customerOrderId,
                odpNumber,
                abonosNumber,
                order.getVersion(),
                order.getClientId(),
                order.getWorkName(),
                order.getSellerId(),
                order.getOrderDate(),
                order.getRequestedQuantity(),
                order.getFinalWidthMm(),
                order.getFinalHeightMm(),
                totalToCharge,
                order.getNegotiatedAdditionsTotal(),
                amountToCollect,
                cantidadDisponible,
                order.getProposalQuantity1(),
                order.getProposalQuantity2(),
                order.getSpecificationsCompletedAt(),
                order.getCuttingCompletedAt(),
                order.getPrintingCompletedAt(),
                order.getFinishedProductsCompletedAt(),
                order.getFinishingProcessesCompletedAt(),
                order.getClientSuppliesPaperDefault(),
                order.getRoundingMargin(),
                ProductionOrderStatus.toWire(order.getStatus()),
                order.getPriorityRank(),
                order.isState(),
                order.getEstimatesFrozenAt(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getCreatedBy(),
                order.getUpdatedBy(),
                PrepressResponse.forList(order.getPrepress()),
                null,
                order.getOperators().stream().map(OperatorResponse::from).toList(),
                null,
                order.getOutsourcedStages().stream().map(OutsourcedStageResponse::from).toList(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    private static BigDecimal amountToCollectFromParts(BigDecimal totalToCharge, BigDecimal negotiatedAdditionsTotal) {
        BigDecimal additions = negotiatedAdditionsTotal == null ? BigDecimal.ZERO : negotiatedAdditionsTotal;
        if (totalToCharge == null && additions.signum() == 0) {
            return null;
        }
        BigDecimal production = totalToCharge == null ? BigDecimal.ZERO : totalToCharge;
        return production.add(additions);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PrepressResponse(
            Boolean isNewDesign,
            String designName,
            String existingDesignOrderId,
            Boolean hasDesignCost,
            BigDecimal designCost,
            Boolean clientSuppliesPlates,
            String clientPlateType,
            BigDecimal newPlateCost,
            @Schema(description = "Precio de montaje del catálogo", example = "assembly-price-seed-001")
            String assemblyPriceId,
            String assemblyPriceName,
            BigDecimal assemblyPriceCost,
            Boolean dieCutLine,
            Boolean uvReserve,
            Boolean stamping,
            Boolean embossing,
            BigDecimal totalPlatesValue,
            String prepressDiscountType,
            BigDecimal prepressDiscountValue,
            LocalDateTime prepressCompletedAt
    ) {
        /** Listado: solo nombre / diseño existente (columnas y estación). Sin costos de etapa. */
        static PrepressResponse forList(PrepressDetails d) {
            if (d == null) {
                return null;
            }
            String designName = d.getDesignName();
            String existingId = d.getExistingDesignOrderId();
            if ((designName == null || designName.isBlank()) && (existingId == null || existingId.isBlank())) {
                return null;
            }
            return new PrepressResponse(
                    null,
                    designName,
                    existingId,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );
        }

        static PrepressResponse from(PrepressDetails d) {
            if (d == null) {
                return null;
            }
            return new PrepressResponse(
                    d.getNewDesign(),
                    d.getDesignName(),
                    d.getExistingDesignOrderId(),
                    d.isHasDesignCost(),
                    d.getDesignCost(),
                    d.getClientSuppliesPlates(),
                    ClientPlateType.toValue(d.getClientPlateType()),
                    d.getNewPlateCost(),
                    d.getAssemblyPriceId(),
                    d.getAssemblyPriceName(),
                    d.getAssemblyPriceCost(),
                    d.isDieCutLine(),
                    d.isUvReserve(),
                    d.isStamping(),
                    d.isEmbossing(),
                    d.getTotalPlatesValue(),
                    DiscountType.toValue(d.getPrepressDiscountType()),
                    d.getPrepressDiscountValue(),
                    d.getPrepressCompletedAt()
            );
        }
    }

    public record BillingResponse(
            String billingDiscountType,
            BigDecimal billingDiscountValue,
            String clientCostingMode,
            String clientDiscountType,
            BigDecimal clientDiscountValue,
            String clientProfitabilityType,
            BigDecimal clientProfitabilityValue,
            List<Map<String, Object>> clientVolumeCosting,
            LocalDate deliveryStartDate,
            LocalDate deliveryEndDate,
            BigDecimal advancePercentage,
            String clientSignatureName,
            String bankAccountId,
            LocalDateTime billingCompletedAt
    ) {
        static BillingResponse from(BillingDetails d) {
            if (d == null) {
                return null;
            }
            return new BillingResponse(
                    DiscountType.toValue(d.getBillingDiscountType()),
                    d.getBillingDiscountValue(),
                    ClientCostingMode.toValue(d.getClientCostingMode()),
                    DiscountType.toValue(d.getClientDiscountType()),
                    d.getClientDiscountValue(),
                    DiscountType.toValue(d.getClientProfitabilityType()),
                    d.getClientProfitabilityValue(),
                    d.getClientVolumeCosting(),
                    d.getDeliveryStartDate(),
                    d.getDeliveryEndDate(),
                    d.getAdvancePercentage(),
                    d.getClientSignatureName(),
                    d.getBankAccountId(),
                    d.getBillingCompletedAt()
            );
        }
    }

    public record OperatorResponse(String stage, String userId, String roleCode) {
        static OperatorResponse from(OperatorAssignment o) {
            return new OperatorResponse(o.getStage().name(), o.getUserId(), o.getRoleCode());
        }
    }

    @Schema(name = "ProductionOrderOutsourcedStageResponse",
            description = "Etapa tercerizada. Ciclo fulfillmentStatus: PENDING→DISPATCHED→IN_PROGRESS→COMPLETED.")
    public record OutsourcedStageResponse(
            @Schema(example = "FINISHED_PRODUCTS")
            String stage,
            boolean enabled,
            @Schema(example = "200000.00")
            BigDecimal vendorCost,
            @Schema(example = "50.00")
            BigDecimal markupPercent,
            @Schema(example = "300000.00")
            BigDecimal sellPrice,
            @Schema(example = "supplier-seed-001")
            String supplierId,
            @Schema(example = "Acabados XYZ")
            String supplierName,
            java.time.LocalDate quotedAt,
            @Schema(example = "1000")
            int quantity,
            String costResponsibleUserId,
            String costResponsibleUserName,
            java.time.LocalDate quoteValidUntil,
            java.time.LocalDate sentAt,
            String sentDescription,
            java.time.LocalDate expectedReturnAt,
            java.time.LocalDate receivedAt,
            String receivedByUserId,
            @Schema(
                    description = "Estado operativo de la tercerización",
                    example = "PENDING",
                    allowableValues = {"PENDING", "DISPATCHED", "IN_PROGRESS", "COMPLETED"}
            )
            String fulfillmentStatus
    ) {
        static OutsourcedStageResponse from(OutsourcedStage row) {
            return new OutsourcedStageResponse(
                    row.getStage() == null ? null : row.getStage().name(),
                    row.isEnabled(),
                    row.getVendorCost(),
                    row.getMarkupPercent(),
                    row.resolveSellPrice(),
                    row.getSupplierId(),
                    row.getSupplierName(),
                    row.getQuotedAt(),
                    row.getQuantity(),
                    row.getCostResponsibleUserId(),
                    row.getCostResponsibleUserName(),
                    row.getQuoteValidUntil(),
                    row.getSentAt(),
                    row.getSentDescription(),
                    row.getExpectedReturnAt(),
                    row.getReceivedAt(),
                    row.getReceivedByUserId(),
                    row.getFulfillmentStatus().name()
            );
        }
    }

    public record StageDiscountResponse(String stage, String discountType, BigDecimal discountValue) {
        static StageDiscountResponse from(StageDiscount d) {
            return new StageDiscountResponse(
                    d.getStage().name(),
                    DiscountType.toValue(d.getDiscountType()),
                    d.getDiscountValue()
            );
        }
    }

    public record PlateResponse(
            @Schema(description = "ID de plancha en servidor (usar como plateId en corte/impresión/postprensa)")
            String productionOrderPlateId,
            String colors,
            @Schema(description = "Tipo de plancha del catálogo", example = "plate-type-seed-001")
            String plateTypeId,
            String plateName,
            String plateSize,
            BigDecimal platePrice,
            Integer quantity,
            Integer cavities,
            @Schema(description = "Ancho del tamaño de papel que entra a máquina (cm)", example = "33.3")
            BigDecimal sheetWidthCm,
            @Schema(description = "Alto del tamaño de papel que entra a máquina (cm)", example = "48.3")
            BigDecimal sheetHeightCm,
            @Schema(description = "Máquina de impresión del registro; null en registros antiguos", example = "814ad646-c4fe-42fa-9f13-4a44823e6bee")
            String printMachineId,
            Integer goodSizes,
            Integer surplus,
            Integer platesCount,
            BigDecimal totalValue,
            String detail,
            String observation,
            Boolean manualEntry,
            String plateSupply,
            Boolean plateReplacement,
            Integer replacementQuantity,
            @Schema(description = "Asistente de montaje aplicado; null si no se usó")
            PlateMountingResponse mounting
    ) {
        static PlateResponse from(Plate p) {
            return new PlateResponse(
                    p.getPlateId(),
                    p.getColors(),
                    p.getPlateTypeId(),
                    p.getPlateName(),
                    p.getPlateSize(),
                    p.getPlatePrice(),
                    p.getQuantity(),
                    p.getCavities(),
                    p.getSheetWidthCm(),
                    p.getSheetHeightCm(),
                    p.getPrintMachineId(),
                    p.getGoodSizes(),
                    p.getSurplus(),
                    p.getPlatesCount(),
                    p.getTotalValue(),
                    p.getDetail(),
                    p.getObservation(),
                    p.isManualEntry(),
                    p.getPlateSupply(),
                    p.isPlateReplacement(),
                    p.getReplacementQuantity(),
                    PlateMountingResponse.from(p.getMounting())
            );
        }
    }

    @Schema(name = "ProductionOrderPlateMountingResponse")
    public record PlateMountingResponse(
            BigDecimal mountWidthMm,
            BigDecimal mountHeightMm,
            BigDecimal bleedMm,
            BigDecimal pieceGapMm,
            String paperTypeId,
            BigDecimal paperGrammage,
            @Schema(allowableValues = {"ALL", "YES", "NO"})
            String coatedFilter,
            String suggestedPaperId
    ) {
        static PlateMountingResponse from(PlateMounting m) {
            if (m == null) {
                return null;
            }
            return new PlateMountingResponse(
                    m.mountWidthMm(), m.mountHeightMm(), m.bleedMm(), m.pieceGapMm(),
                    m.paperTypeId(), m.paperGrammage(),
                    m.coatedFilter() == null ? null : m.coatedFilter().name(),
                    m.suggestedPaperId()
            );
        }
    }

    @Schema(name = "ProductionOrderPaperRowResponse",
            description = "Fila de corte: paperId del catálogo papers + snapshots. Merma = company_waste_settings / plannedWastePercentage (no waste% del paper_cut_layout).")
    public record PaperRowResponse(
            String productionOrderPaperRowId,
            @Schema(description = "Debe coincidir con plates[].productionOrderPlateId")
            String plateId,
            String parentRowId,
            String cutRowKey,
            Boolean isMissingSupply,
            Integer missingSheetsQuantity,
            Boolean clientSuppliesPaper,
            @Schema(description = "Papel del catálogo (FK papers)", example = "paper-seed-001")
            String paperId,
            @Schema(description = "Proveedor usado en el snapshot de precio", example = "supplier-seed-001")
            String supplierId,
            @Schema(description = "Snapshot del nombre del papel")
            String paperName,
            @Schema(description = "Snapshot del formato (width×height unit)")
            String paperSize,
            @Schema(description = "Valor hoja de lista (cobro al cliente). Distinto de plantSheetCost (costo planta).",
                    example = "1500.00")
            BigDecimal sheetValue,
            @Schema(description = "Snapshot de unidad de empaque del precio del proveedor")
            Integer packageUnit,
            Boolean isCoated,
            BigDecimal freightPerSheetSnapshot,
            java.time.LocalDate priceDateSnapshot,
            @Schema(description = "Regla aplicada", allowableValues = {"PREFERRED", "REPLACEMENT", "BEST_COST"},
                    example = "PREFERRED")
            String priceRule,
            Integer piecesPerSheetSnapshot,
            BigDecimal netSheets,
            BigDecimal wasteSheets,
            BigDecimal totalSheets,
            BigDecimal costPerPiece,
            Boolean isCoatedSnapshot,
            @Schema(description = "Despiece de catálogo (cut_layouts)", example = "cut-layout-seed-001")
            String cutLayoutId,
            String cutLayoutName,
            String cutLayoutSize,
            Integer piecesPerSheet,
            @Schema(description = "Tarifa de corte snapshot desde cut_layouts.cut_value")
            BigDecimal cutValue,
            Boolean isPaperCut,
            Integer deliveredSheetsByClient,
            Integer manualGoodSizes,
            Integer manualSurplus,
            Integer calculatedSheetsCount,
            @Schema(description = "Total cobro papel (hojas × sheetValue). Distinto de totalPlantPaperValue.",
                    example = "382500.00")
            BigDecimal totalPaperValue,
            BigDecimal totalCutValue,
            @Schema(description = "Merma de corte aplicada (OP / company_waste_settings). No es el waste% sugerido del despiece.",
                    example = "2.00")
            BigDecimal plannedWastePercentage,
            @Schema(description = "Remanente usado como origen del corte", example = "paper-remnant-seed-001")
            String paperRemnantId,
            @Schema(description = "Unidades descontadas del remanente al guardar el corte")
            BigDecimal remnantQuantityUsed,
            @Schema(description = "Costo planta por hoja. Con remanente: unitCost congelado. Sin remanente: igual a sheetValue.",
                    example = "420.00")
            BigDecimal plantSheetCost,
            @Schema(description = "Total costo planta de papel (hojas × plantSheetCost). Distinto de totalPaperValue (cobro).",
                    example = "107100.00")
            BigDecimal totalPlantPaperValue,
            @Schema(description = "MANUAL = despiece del catálogo; AUTO = cálculo automático + tarifa de corte",
                    allowableValues = {"MANUAL", "AUTO"}, example = "AUTO")
            String layoutMode,
            @Schema(description = "Tarifa de corte aplicada en modo AUTO", example = "cut-rate-seed-001")
            String cutRateId,
            @Schema(description = "Refile por borde (mm) con el que se calculó el modo AUTO", example = "5.00")
            BigDecimal trimMmSnapshot,
            @Schema(description = "Tipo de papel usado para la tarifa de corte (null = Todos los tipos)")
            String cutPaperTypeId,
            @Schema(description = "Desglose del cobro de corte por tramos (modo AUTO)")
            java.util.Map<String, Object> cutBreakdown
    ) {
        static PaperRowResponse from(PaperRow r) {
            return new PaperRowResponse(
                    r.getPaperRowId(),
                    r.getPlateId(),
                    r.getParentRowId(),
                    r.getCutRowKey(),
                    r.isMissingSupply(),
                    r.getMissingSheetsQuantity(),
                    r.isClientSuppliesPaper(),
                    r.getPaperId(),
                    r.getSupplierId(),
                    r.getPaperName(),
                    r.getPaperSize(),
                    r.getSheetValue(),
                    r.getPackageUnit(),
                    r.getCoated(),
                    r.getFreightPerSheetSnapshot(),
                    r.getPriceDateSnapshot(),
                    r.getPriceRule() == null ? null : r.getPriceRule().toApiValue(),
                    r.getPiecesPerSheetSnapshot(),
                    r.getNetSheets(),
                    r.getWasteSheets(),
                    r.getTotalSheets(),
                    r.getCostPerPiece(),
                    r.getCoatedSnapshot(),
                    r.getCutLayoutId(),
                    r.getCutLayoutName(),
                    r.getCutLayoutSize(),
                    r.getPiecesPerSheet(),
                    r.getCutValue(),
                    r.getPaperCut(),
                    r.getDeliveredSheetsByClient(),
                    r.getManualGoodSizes(),
                    r.getManualSurplus(),
                    r.getCalculatedSheetsCount(),
                    r.getTotalPaperValue(),
                    r.getTotalCutValue(),
                    r.getPlannedWastePercentage(),
                    r.getPaperRemnantId(),
                    r.getRemnantQuantityUsed(),
                    r.getPlantSheetCost(),
                    r.getTotalPlantPaperValue(),
                    r.getLayoutMode() == null ? "MANUAL" : r.getLayoutMode().name(),
                    r.getCutRateId(),
                    r.getTrimMmSnapshot(),
                    r.getCutPaperTypeId(),
                    r.getCutBreakdown()
            );
        }
    }

    public record PrintResponse(
            String productionOrderPrintId,
            @Schema(description = "Debe coincidir con plates[].productionOrderPlateId")
            String plateId,
            Boolean clientSuppliesSherpa,
            BigDecimal sherpaTestPrice,
            BigDecimal machineOutputValue,
            Map<String, Object> inkEstimation,
            String printingDiscountType,
            BigDecimal printingDiscountValue,
            Boolean completed,
            List<PrintEntryResponse> entries
    ) {
        static PrintResponse from(PrintConfig p) {
            return new PrintResponse(
                    p.getPrintId(),
                    p.getPlateId(),
                    p.getClientSuppliesSherpa(),
                    p.getSherpaTestPrice(),
                    p.getMachineOutputValue(),
                    p.getInkEstimation(),
                    DiscountType.toValue(p.getPrintingDiscountType()),
                    p.getPrintingDiscountValue(),
                    p.isCompleted(),
                    p.getEntries().stream().map(PrintEntryResponse::from).toList()
            );
        }
    }

    public record PrintEntryResponse(
            String productionOrderPrintEntryId,
            Integer shotsInkCount,
            List<String> shotsInks,
            Integer reverseInkCount,
            List<String> reverseInks,
            String basicFlipType,
            @Schema(description = "Tarifa por millar del catálogo (grupo básico)", example = "thousand-rate-seed-001")
            String basicThousandRateId,
            String basicRateName,
            BigDecimal basicRatePrice,
            BigDecimal basicRateGripperFlipPrice,
            BigDecimal basicRateSquareFlipPrice,
            BigDecimal basicCalculatedThousands,
            BigDecimal basicPrintingPrice,
            String pantoneFlipType,
            Boolean clientSuppliesPantoneInk,
            BigDecimal pantoneInkChargePrice,
            String pantoneThousandRateId,
            String pantoneRateName,
            BigDecimal pantoneRatePrice,
            BigDecimal pantoneRateGripperFlipPrice,
            BigDecimal pantoneRateSquareFlipPrice,
            BigDecimal pantoneCalculatedThousands,
            BigDecimal pantonePrintingPrice,
            @Schema(description = "Primer tramo de la tarifa por millar de Impresión usada para Color básico")
            String printingThousandRateId,
            @Schema(description = "Primer tramo de la tarifa por millar de Impresión usada para Pantone")
            String pantonePrintingThousandRateId,
            @Schema(description = "Con volteo: posiciones (desde 0) de los colores de tiro deshabilitados en esta OP")
            List<Integer> shotsDisabledSlots,
            @Schema(description = "Con volteo: posiciones (desde 0) de los colores de retiro deshabilitados en esta OP")
            List<Integer> reverseDisabledSlots
    ) {
        static PrintEntryResponse from(PrintEntry e) {
            return new PrintEntryResponse(
                    e.getPrintEntryId(),
                    e.getShotsInkCount(),
                    e.getShotsInks(),
                    e.getReverseInkCount(),
                    e.getReverseInks(),
                    FlipType.toValue(e.getBasicFlipType()),
                    e.getBasicThousandRateId(),
                    e.getBasicRateName(),
                    e.getBasicRatePrice(),
                    e.getBasicRateGripperFlipPrice(),
                    e.getBasicRateSquareFlipPrice(),
                    e.getBasicCalculatedThousands(),
                    e.getBasicPrintingPrice(),
                    FlipType.toValue(e.getPantoneFlipType()),
                    e.getClientSuppliesPantoneInk(),
                    e.getPantoneInkChargePrice(),
                    e.getPantoneThousandRateId(),
                    e.getPantoneRateName(),
                    e.getPantoneRatePrice(),
                    e.getPantoneRateGripperFlipPrice(),
                    e.getPantoneRateSquareFlipPrice(),
                    e.getPantoneCalculatedThousands(),
                    e.getPantonePrintingPrice(),
                    e.getPrintingThousandRateId(),
                    e.getPantonePrintingThousandRateId(),
                    e.getShotsDisabledSlots(),
                    e.getReverseDisabledSlots()
            );
        }
    }

    public record PostpressRecordResponse(
            String productionOrderPostpressRecordId,
            @Schema(description = "Debe coincidir con plates[].productionOrderPlateId")
            String plateId,
            @Schema(allowableValues = {"FINISHED_PRODUCT", "FINISHING_PROCESS"})
            String type,
            Boolean completed,
            List<PostpressLineResponse> lines
    ) {
        static PostpressRecordResponse from(PostpressRecord r) {
            return new PostpressRecordResponse(
                    r.getRecordId(),
                    r.getPlateId(),
                    r.getType() == null ? null : r.getType().name(),
                    r.isCompleted(),
                    r.getLines().stream().map(PostpressLineResponse::from).toList()
            );
        }
    }

    public record PostpressLineResponse(
            String productionOrderPostpressLineId,
            String catalogItemId,
            String itemName,
            String source,
            BigDecimal valuePerCm2,
            BigDecimal minCost,
            BigDecimal areaFactor,
            Integer goodSizes,
            BigDecimal calculatedPrice,
            BigDecimal chargedPrice,
            Boolean appliedMinCost,
            Boolean positive,
            Boolean cliche,
            @Schema(description = "CM2 = área × valor cm²; THOUSAND = Tarifas por millar") String pricingMode,
            @Schema(description = "Primer tramo de la tarifa por millar usada (THOUSAND)") String thousandRateId
    ) {
        static PostpressLineResponse from(PostpressLine l) {
            return new PostpressLineResponse(
                    l.getLineId(),
                    l.getCatalogItemId(),
                    l.getItemName(),
                    l.getSource(),
                    l.getValuePerCm2(),
                    l.getMinCost(),
                    l.getAreaFactor(),
                    l.getGoodSizes(),
                    l.getCalculatedPrice(),
                    l.getChargedPrice(),
                    l.isAppliedMinCost(),
                    l.getPositive(),
                    l.getCliche(),
                    l.getPricingMode() == null ? "CM2" : l.getPricingMode(),
                    l.getThousandRateId()
            );
        }
    }

    @Schema(
            name = "ProductionOrderOutsourcedItemUsageResponse",
            description = "Tercerización por plancha (catalogItemId=__plate__ en preprensa/corte/impresión) "
                    + "o plancha×ítem (terminados/acabados). Varios slots pueden compartir proveedor."
    )
    public record OutsourcedItemUsageResponse(
            String productionOrderOutsourcedItemUsageId,
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            String plateId,
            @Schema(description = "Id de catálogo, o __plate__ si el slot es solo por plancha", example = "__plate__")
            String catalogItemId,
            String catalogItemNameSnapshot,
            String supplierId,
            String supplierName,
            BigDecimal vendorCost,
            BigDecimal markupPercent,
            BigDecimal sellPrice
    ) {
        static OutsourcedItemUsageResponse from(OutsourcedItemUsage usage) {
            return new OutsourcedItemUsageResponse(
                    usage.getOutsourcedItemUsageId(),
                    usage.getPhase(),
                    usage.getPlateId(),
                    usage.getCatalogItemId(),
                    usage.getCatalogItemNameSnapshot(),
                    usage.getSupplierId(),
                    usage.getSupplierName(),
                    usage.getVendorCost(),
                    usage.getMarkupPercent(),
                    usage.getSellPrice()
            );
        }
    }

    @Schema(
            name = "ProductionOrderMachineUsageResponse",
            description = "Uso de máquina por fase. En terminados/acabados el slot es plateId×catalogItemId "
                    + "(permite la misma máquina en varios ítems) con plannedWastePercentage opcional."
    )
    public record MachineUsageResponse(
            String productionOrderMachineUsageId,
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            String machineId,
            @Schema(description = "Nombre de la máquina al guardar. No cambia si luego se renombra el catálogo.")
            String machineNameSnapshot,
            @Schema(description = "Costo/hora al guardar. No se recalcula si cambia la tarifa de la máquina.")
            BigDecimal costPerHourSnapshot,
            Integer estimatedSetupMinutes,
            Integer estimatedRunMinutes,
            @Schema(description = "Calculado en la base: (setup + run) / 60 * costPerHourSnapshot")
            BigDecimal estimatedMachineCost,
            @Schema(description = "Minutos reales de arranque, capturados al cerrar la fase. null hasta entonces.")
            Integer actualSetupMinutes,
            @Schema(description = "Minutos reales de producción, capturados al cerrar la fase. null hasta entonces.")
            Integer actualRunMinutes,
            @Schema(description = "Calculado en la base con los minutos reales. null hasta capturarlos.")
            BigDecimal actualMachineCost,
            @Schema(description = "Plancha / corteRowKey del postpress. Obligatorio en terminados/acabados por ítem.")
            String plateId,
            @Schema(description = "Id de catálogo del terminado u operación de acabado. Obligatorio en esas fases.")
            String catalogItemId,
            @Schema(description = "Nombre del terminado/acabado al cotizar (trazabilidad UI).")
            String catalogItemNameSnapshot,
            @Schema(description = "Merma esperada (%) del slot (terminados/acabados). null fuera de esas fases.")
            BigDecimal plannedWastePercentage
    ) {
        static MachineUsageResponse from(MachineUsage usage) {
            return new MachineUsageResponse(
                    usage.getMachineUsageId(),
                    usage.getPhase(),
                    usage.getMachineId(),
                    usage.getMachineNameSnapshot(),
                    usage.getCostPerHourSnapshot(),
                    usage.getEstimatedSetupMinutes(),
                    usage.getEstimatedRunMinutes(),
                    usage.getEstimatedMachineCost(),
                    usage.getActualSetupMinutes(),
                    usage.getActualRunMinutes(),
                    usage.getActualMachineCost(),
                    usage.getPlateId(),
                    usage.getCatalogItemId(),
                    usage.getCatalogItemNameSnapshot(),
                    usage.getPlannedWastePercentage()
            );
        }
    }

    public record WasteRecordResponse(
            String productionOrderWasteRecordId,
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            @Schema(allowableValues = {"merma_corte", "merma_operativa", "merma_administrativa", "desperdicio"})
            String wasteCategory,
            @Schema(allowableValues = {"exceso", "retrabajo"})
            String wasteOrigin,
            @Schema(allowableValues = {"papel", "tinta", "plancha", "acabado", "otro"})
            String materialType,
            String paperRowId,
            BigDecimal plannedQuantity,
            @Schema(description = "Parte de la cantidad observada que cabe en la merma planificada. null hasta el cierre de fase.")
            BigDecimal actualQuantity,
            BigDecimal unitCostSnapshot,
            @Schema(description = "plannedQuantity * unitCostSnapshot, calculado en la base")
            BigDecimal plannedCost,
            @Schema(description = "actualQuantity * unitCostSnapshot, calculado en la base. null hasta capturar actualQuantity.")
            BigDecimal actualCost,
            @Schema(description = "En desperdicio, etiqueta del motivo. En la merma de corte e impresión el GET no devuelve el marcador de arranque: los pliegos fijos salen en plannedCutMakereadyQuantity y plannedOperationalMakereadyQuantity.")
            String note
    ) {
        static WasteRecordResponse from(WasteRecord record) {
            return new WasteRecordResponse(
                    record.getWasteRecordId(),
                    record.getPhase(),
                    record.getWasteCategory(),
                    record.getWasteOrigin(),
                    record.getMaterialType(),
                    record.getPaperRowId(),
                    record.getPlannedQuantity(),
                    record.getActualQuantity(),
                    record.getUnitCostSnapshot(),
                    record.getPlannedCost(),
                    record.getActualCost(),
                    record.getNote()
            );
        }
    }

    @Schema(name = "ReprintWasteResponse")
    public record ReprintWasteResponse(
            String id,
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            @Schema(allowableValues = {"desperdicio"})
            String wasteCategory,
            @Schema(allowableValues = {"retrabajo"})
            String wasteOrigin,
            @Schema(allowableValues = {"papel", "tinta", "plancha", "acabado", "otro"})
            String materialType,
            BigDecimal plannedQuantity,
            BigDecimal actualQuantity,
            BigDecimal unitCostSnapshot,
            BigDecimal plannedCost,
            BigDecimal actualCost,
            String note
    ) {
        public static ReprintWasteResponse from(WasteRecord record) {
            return new ReprintWasteResponse(
                    record.getWasteRecordId(),
                    record.getPhase(),
                    record.getWasteCategory(),
                    record.getWasteOrigin(),
                    record.getMaterialType(),
                    record.getPlannedQuantity(),
                    record.getActualQuantity(),
                    record.getUnitCostSnapshot(),
                    record.getPlannedCost(),
                    record.getActualCost(),
                    record.getNote()
            );
        }
    }
}
