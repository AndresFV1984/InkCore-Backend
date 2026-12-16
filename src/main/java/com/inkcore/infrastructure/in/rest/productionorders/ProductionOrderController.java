package com.inkcore.infrastructure.in.rest.productionorders;

import com.inkcore.application.productionorder.usecase.CreateProductionOrderCommand;
import com.inkcore.application.productionorder.usecase.CreateProductionOrderUseCase;
import com.inkcore.application.productionorder.usecase.DeleteProductionOrderUseCase;
import com.inkcore.application.productionorder.usecase.GenerateProductionOrderBillingPdfUseCase;
import com.inkcore.application.productionorder.usecase.GetProductionOrderCostSummaryUseCase;
import com.inkcore.application.productionorder.usecase.ManageActualCostLinesUseCase;
import com.inkcore.application.productionorder.usecase.RegisterReprintWasteUseCase;
import com.inkcore.application.productionorder.usecase.ListProductionOrderStagePrioritiesUseCase;
import com.inkcore.application.productionorder.usecase.ReorderProductionOrderStageUseCase;
import com.inkcore.application.productionorder.usecase.ReorderProductionOrdersUseCase;
import com.inkcore.application.productionorder.usecase.GetProductionOrderUseCase;
import com.inkcore.application.productionorder.usecase.ListProductionOrdersUseCase;
import com.inkcore.application.productionorder.usecase.MachineUsageInput;
import com.inkcore.application.productionorder.usecase.OperatorAssignmentCommand;
import com.inkcore.application.productionorder.usecase.OutsourcedItemUsageInput;
import com.inkcore.application.productionorder.usecase.OutsourcedFulfillmentCycleCommand;
import com.inkcore.application.productionorder.usecase.UpdateOutsourcedFulfillmentCommand;
import com.inkcore.application.productionorder.usecase.UpdateOutsourcedFulfillmentUseCase;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderBillingCommand;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderBillingUseCase;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPaperCuttingCommand;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPaperCuttingUseCase;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPostpressCommand;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPostpressUseCase;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPrepressCommand;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPrepressUseCase;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPrintingCommand;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderPrintingUseCase;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderSpecificationsCommand;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderSpecificationsUseCase;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderStatusCommand;
import com.inkcore.application.productionorder.usecase.UpdateProductionOrderStatusUseCase;
import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.application.station.StationOrderProgressService;
import com.inkcore.domain.order.model.AccountsReceivable;
import com.inkcore.domain.order.model.CustomerOrder;
import com.inkcore.domain.order.ports.out.AccountsReceivableRepositoryPort;
import com.inkcore.domain.order.ports.out.CustomerOrderRepositoryPort;
import com.inkcore.domain.productionorder.model.PostpressType;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.CostSummaryRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ProductionOrderActualCostLineListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ProductionOrderActualCostLineSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ProductionOrderCostBaselineLineListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ProductionOrderCostSummarySuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ReprintWasteSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ProductionOrderListSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ProductionOrderSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.MachineUsageRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.OperatorRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.PaperRowRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.PlateRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.PostpressLineRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.PostpressRecordRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.PrintEntryRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.PrintRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.RegisterRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.OutsourcedFulfillmentCycleRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.OutsourcedStageRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdateBillingRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdateOutsourcedFulfillmentRequest;
import com.inkcore.application.productionorder.usecase.OutsourcedStageCommand;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdatePaperCuttingRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdatePostpressRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdatePrepressRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdatePrintingRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdateSpecificationsRequest;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.UpdateStatusRequest;
import com.inkcore.infrastructure.in.rest.shared.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/production-orders")
@Tag(
        name = "Órdenes de producción",
        description = "Wizard OP (OP-{n}). GET detalle = agregado completo (solo lectura); "
                + "GET list = cabecera + tercerización/preprensa ligera "
                + "(totalToCharge = quoted_price). Primer IN_PROGRESS* congela baseline "
                + "(cost-baseline-lines / estimatesFrozenAt). Costos reales: actual-cost-lines. "
                + "Preprensa/corte/impresión/terminados/acabados: outsourcedItemUsages por "
                + "plateId×catalogItemId (__plate__ = solo plancha). "
                + "Terminados/acabados: machineUsages por plateId×catalogItemId "
                + "(merma plannedWastePercentage por slot). "
                + "Tercerización PENDING→DISPATCHED→IN_PROGRESS→COMPLETED. "
                + "IN_PROGRESS* crea customer_orders (ODP/ABN). ANULADA reemplaza CANCELLED."
)
@SecurityRequirement(name = "bearerAuth")
public class ProductionOrderController {

    private final CreateProductionOrderUseCase createUseCase;
    private final GetProductionOrderUseCase getUseCase;
    private final ListProductionOrdersUseCase listUseCase;
    private final UpdateProductionOrderSpecificationsUseCase updateSpecificationsUseCase;
    private final UpdateProductionOrderPrepressUseCase updatePrepressUseCase;
    private final UpdateProductionOrderPaperCuttingUseCase updatePaperCuttingUseCase;
    private final UpdateProductionOrderPrintingUseCase updatePrintingUseCase;
    private final UpdateProductionOrderPostpressUseCase updatePostpressUseCase;
    private final UpdateProductionOrderBillingUseCase updateBillingUseCase;
    private final UpdateOutsourcedFulfillmentUseCase updateOutsourcedFulfillmentUseCase;
    private final UpdateProductionOrderStatusUseCase updateStatusUseCase;
    private final ReorderProductionOrdersUseCase reorderUseCase;
    private final ListProductionOrderStagePrioritiesUseCase listStagePrioritiesUseCase;
    private final ReorderProductionOrderStageUseCase reorderStageUseCase;
    private final DeleteProductionOrderUseCase deleteUseCase;
    private final GenerateProductionOrderBillingPdfUseCase generatePdfUseCase;
    private final GetProductionOrderCostSummaryUseCase costSummaryUseCase;
    private final ManageActualCostLinesUseCase actualCostLinesUseCase;
    private final RegisterReprintWasteUseCase reprintWasteUseCase;
    private final StationOrderProgressService orderProgressService;
    private final CustomerOrderRepositoryPort customerOrderRepository;
    private final AccountsReceivableRepositoryPort accountsReceivableRepository;
    private final CostSummaryRepositoryPort costSummaryRepository;
    private final AuthenticatedCompanyResolver companyResolver;
    private final ApiResponseFactory responseFactory;

    public ProductionOrderController(
            CreateProductionOrderUseCase createUseCase,
            GetProductionOrderUseCase getUseCase,
            ListProductionOrdersUseCase listUseCase,
            UpdateProductionOrderSpecificationsUseCase updateSpecificationsUseCase,
            UpdateProductionOrderPrepressUseCase updatePrepressUseCase,
            UpdateProductionOrderPaperCuttingUseCase updatePaperCuttingUseCase,
            UpdateProductionOrderPrintingUseCase updatePrintingUseCase,
            UpdateProductionOrderPostpressUseCase updatePostpressUseCase,
            UpdateProductionOrderBillingUseCase updateBillingUseCase,
            UpdateOutsourcedFulfillmentUseCase updateOutsourcedFulfillmentUseCase,
            UpdateProductionOrderStatusUseCase updateStatusUseCase,
            ReorderProductionOrdersUseCase reorderUseCase,
            ListProductionOrderStagePrioritiesUseCase listStagePrioritiesUseCase,
            ReorderProductionOrderStageUseCase reorderStageUseCase,
            DeleteProductionOrderUseCase deleteUseCase,
            GenerateProductionOrderBillingPdfUseCase generatePdfUseCase,
            GetProductionOrderCostSummaryUseCase costSummaryUseCase,
            ManageActualCostLinesUseCase actualCostLinesUseCase,
            RegisterReprintWasteUseCase reprintWasteUseCase,
            StationOrderProgressService orderProgressService,
            CustomerOrderRepositoryPort customerOrderRepository,
            AccountsReceivableRepositoryPort accountsReceivableRepository,
            CostSummaryRepositoryPort costSummaryRepository,
            AuthenticatedCompanyResolver companyResolver,
            ApiResponseFactory responseFactory
    ) {
        this.createUseCase = createUseCase;
        this.getUseCase = getUseCase;
        this.listUseCase = listUseCase;
        this.updateSpecificationsUseCase = updateSpecificationsUseCase;
        this.updatePrepressUseCase = updatePrepressUseCase;
        this.updatePaperCuttingUseCase = updatePaperCuttingUseCase;
        this.updatePrintingUseCase = updatePrintingUseCase;
        this.updatePostpressUseCase = updatePostpressUseCase;
        this.updateBillingUseCase = updateBillingUseCase;
        this.updateOutsourcedFulfillmentUseCase = updateOutsourcedFulfillmentUseCase;
        this.updateStatusUseCase = updateStatusUseCase;
        this.reorderUseCase = reorderUseCase;
        this.listStagePrioritiesUseCase = listStagePrioritiesUseCase;
        this.reorderStageUseCase = reorderStageUseCase;
        this.deleteUseCase = deleteUseCase;
        this.generatePdfUseCase = generatePdfUseCase;
        this.costSummaryUseCase = costSummaryUseCase;
        this.actualCostLinesUseCase = actualCostLinesUseCase;
        this.reprintWasteUseCase = reprintWasteUseCase;
        this.orderProgressService = orderProgressService;
        this.customerOrderRepository = customerOrderRepository;
        this.accountsReceivableRepository = accountsReceivableRepository;
        this.costSummaryRepository = costSummaryRepository;
        this.companyResolver = companyResolver;
        this.responseFactory = responseFactory;
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "registerProductionOrder",
            summary = "Crea una OP con Especificaciones.",
            description = "Crea el núcleo de la Orden de Producción. companyId y createdBy salen del JWT. "
                    + "No enviar orderNumber: el backend genera un consecutivo corto único por empresa "
                    + "(OP-1, OP-2, OP-42, …). Requiere clientId, workName y requestedQuantity (>0). "
                    + "Precarga machineUsages con la máquina preferred activa de cada fase "
                    + "(estimatedSetupMinutes = setupMinutes del catálogo; estimatedRunMinutes = 0)."
    )
    @ApiResponse(
            responseCode = "201",
            description = "Orden creada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class),
                    examples = @ExampleObject(name = "OrdenCreada", value = ProductionOrderSwaggerExamples.SUCCESS_CREATED)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> register(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    description = "Especificaciones iniciales. Sin companyId ni orderNumber.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RegisterRequest.class),
                            examples = @ExampleObject(name = "RegistrarOP", value = ProductionOrderSwaggerExamples.REGISTER_BODY)
                    )
            )
            @Valid @RequestBody RegisterRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder created = createUseCase.execute(toCreateCommand(request), authentication);
        return responseFactory.created(httpRequest, "CREATED", "Production order created",
                ProductionOrderResponse.from(created));
    }

    @GetMapping("/get/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "getProductionOrder",
            summary = "Obtiene la OP agregada completa.",
            description = "Devuelve el agregado completo para rehidratar el wizard: prepress, plates "
                    + "(productionOrderPlateId), paperRows, prints, postpressRecords "
                    + "(FINISHED_PRODUCT / FINISHING_PROCESS), billing, operators, stageDiscounts, "
                    + "timestamps de progreso, version, cantidadDisponible (persistida en "
                    + "station_order_progress; sin recálculo desde eventos), totalToCharge "
                    + "(calculado en memoria del agregado; null si aún no se cotizó; no sincroniza "
                    + "quoted_price — eso ocurre en PUT de etapa/cobro), negotiatedAdditionsTotal "
                    + "(ADN vigentes), amountToCollect (cobro + ADN; base de Abonos) y, si ya existe, "
                    + "customerOrderId + odpNumber + abonosNumber (ABN) del pedido/cuenta. "
                    + "Solo lectura. Solo de la empresa del usuario autenticado."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Orden encontrada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class),
                    examples = @ExampleObject(name = "OrdenCompleta", value = ProductionOrderSwaggerExamples.SUCCESS_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> get(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder order = getUseCase.execute(productionOrderId, authentication);
        String companyId = companyResolver.resolveCompanyId(authentication);
        // Lectura: usar cantidad_disponible persistida (igual que /list). El recálculo desde
        // eventos de estación es costoso y solo aplica tras escrituras (AVANCE, tercerización, cierre).
        int cantidad = orderProgressService.getCantidadDisponible(companyId, order.getProductionOrderId());
        CustomerOrder linkedOrder = customerOrderRepository
                .findByProductionOrderId(companyId, order.getProductionOrderId())
                .orElse(null);
        String abonosNumber = accountsReceivableRepository
                .findByProductionOrderId(companyId, order.getProductionOrderId())
                .map(AccountsReceivable::getAbonosNumber)
                .orElse(null);
        return responseFactory.success(httpRequest, HttpStatus.OK,
                toResponse(order, cantidad, linkedOrder, abonosNumber));
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "listProductionOrders",
            summary = "Lista paginada de OPs de la empresa del usuario.",
            description = "Filtros opcionales: orderNumber (búsqueda parcial, ej. OP-42 o 42), status "
                    + "(ANULADA; CANCELLED se normaliza a ANULADA), clientId, fromDate/toDate (orderDate), state. "
                    + "Cada ítem incluye customerOrderId/odpNumber/abonosNumber cuando la OP ya tiene pedido, "
                    + "totalToCharge (= production_order_cost_summary.quoted_price; null si aún no se cotizó), "
                    + "negotiatedAdditionsTotal (suma ADN vigentes) y amountToCollect. "
                    + "Listado liviano para columnas del dashboard: no hidrata ni serializa "
                    + "placas/corte/impresión/postprensa/cobro (esas etapas solo en GET /get/{id} "
                    + "al abrir una OP). Sí incluye outsourcedStages (Tercerización) y preprensa ligera. "
                    + "Siempre acotado al companyId del JWT. Las respuestas nunca devuelven CANCELLED."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Listado paginado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderListSuccessEnvelope.class),
                    examples = @ExampleObject(name = "ListadoOP", value = ProductionOrderSwaggerExamples.SUCCESS_LIST)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<PageResponse<ProductionOrderResponse>>> list(
            @Parameter(description = "Búsqueda por número de OP (parcial, sin distinguir mayúsculas)", example = "OP-42")
            @RequestParam(required = false) String orderNumber,
            @Parameter(
                    description = "Estado de planta. ANULADA reemplaza CANCELLED (alias temporal de filtro).",
                    example = "ANULADA"
            )
            @RequestParam(required = false) String status,
            @Parameter(description = "Filtro por cliente")
            @RequestParam(required = false) String clientId,
            @Parameter(description = "Fecha orden desde (inclusive)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @Parameter(description = "Fecha orden hasta (inclusive)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @Parameter(description = "true=activas, false=archivadas")
            @RequestParam(required = false) Boolean state,
            @Parameter(description = "Página 0-based", example = "0")
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @Parameter(description = "Tamaño (máx. 100)", example = "20")
            @RequestParam(required = false, defaultValue = "20") Integer size,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        var result = listUseCase.execute(status, clientId, orderNumber, fromDate, toDate, state,
                PageQuery.of(page, size), authentication);
        String companyId = companyResolver.resolveCompanyId(authentication);
        List<String> orderIds = result.content().stream().map(ProductionOrder::getProductionOrderId).toList();
        var cantidadByOrder = orderProgressService.mapCantidadDisponible(companyId, orderIds);
        Map<String, CustomerOrder> orderByProductionOrderId = customerOrderRepository
                .findByProductionOrderIds(companyId, orderIds)
                .stream()
                .collect(Collectors.toMap(CustomerOrder::getProductionOrderId, Function.identity(), (a, b) -> a));
        Map<String, String> abonosByProductionOrderId = accountsReceivableRepository
                .findByProductionOrderIds(companyId, orderIds)
                .stream()
                .filter(ar -> ar.getAbonosNumber() != null && !ar.getAbonosNumber().isBlank())
                .collect(Collectors.toMap(
                        AccountsReceivable::getProductionOrderId,
                        AccountsReceivable::getAbonosNumber,
                        (a, b) -> a
                ));
        // quoted_price persistido = totalToCharge (evita hidratar corte/impresión/postprensa).
        Map<String, java.math.BigDecimal> quotedByOrder =
                costSummaryRepository.mapQuotedPriceByOrderIds(companyId, orderIds);
        PageResponse<ProductionOrderResponse> data = PageResponse.from(
                result,
                order -> toListResponse(
                        order,
                        cantidadByOrder.getOrDefault(order.getProductionOrderId(), 0),
                        orderByProductionOrderId.get(order.getProductionOrderId()),
                        abonosByProductionOrderId.get(order.getProductionOrderId()),
                        quotedByOrder.get(order.getProductionOrderId())
                )
        );
        return responseFactory.okStandard(httpRequest, data);
    }

    @PutMapping("/update-specifications/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderSpecifications",
            summary = "Actualiza Especificaciones.",
            description = "Requiere version (optimistic locking). 409 si la versión no coincide. "
                    + "Si viene operators: replace-all del set de responsables (operators:[] limpia). "
                    + "Si se omite operators: no se modifican los responsables."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Especificaciones actualizadas",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class),
                    examples = @ExampleObject(name = "EspecificacionesOk", value = ProductionOrderSwaggerExamples.SUCCESS_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updateSpecifications(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdateSpecificationsRequest.class),
                            examples = @ExampleObject(name = "UpdateSpecs", value = ProductionOrderSwaggerExamples.SPECIFICATIONS_BODY)
                    )
            )
            @Valid @RequestBody UpdateSpecificationsRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updateSpecificationsUseCase.execute(
                productionOrderId,
                new UpdateProductionOrderSpecificationsCommand(
                        request.version(), request.clientId(), request.workName(), request.sellerId(),
                        request.orderDate(), request.requestedQuantity(), request.proposalQuantity1(),
                        request.proposalQuantity2(), toOperatorCommands(request.operators()), request.operatorUserId(),
                        request.finalWidthMm(), request.finalHeightMm()
                ),
                authentication
        );
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-prepress/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderPrepress",
            summary = "Actualiza Preprensa y planchas.",
            description = "Upsert de prepress_details + reemplazo de plates. "
                    + "isNewDesign=false exige existingDesignOrderId y clientPlateType. "
                    + "plateReplacement=true exige replacementQuantity. Snapshots de plate_types/assembly_prices. "
                    + "machineUsages guarda snapshot de costPerHour de máquinas type=preprensa; "
                    + "la respuesta incluye estimatedMachineCost y estimatedWasteCost de esa fase. "
                    + "plannedWastePercentage genera merma_operativa sobre las planchas (material plancha). "
                    + "null en machineUsages no toca las máquinas; [] las quita. "
                    + "Al reemplazar planchas se limpian corte, impresión, postprensa, máquinas de otras fases y mermas."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Preprensa actualizada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class),
                    examples = @ExampleObject(name = "PreprensaOk", value = ProductionOrderSwaggerExamples.PREPRESS_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updatePrepress(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdatePrepressRequest.class),
                            examples = @ExampleObject(name = "UpdatePrepress", value = ProductionOrderSwaggerExamples.PREPRESS_BODY)
                    )
            )
            @Valid @RequestBody UpdatePrepressRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updatePrepressUseCase.execute(
                productionOrderId, toPrepressCommand(request), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-paper-cutting/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderPaperCutting",
            summary = "Actualiza Corte de papel.",
            description = "Reemplaza paper_rows. paperId = catálogo papers (material+formato). "
                    + "supplierId y priceRule (PREFERRED|REPLACEMENT|BEST_COST) definen el precio snapshot. "
                    + "cutLayoutId = despiece de catálogo; paperCutLayoutId (opcional) resuelve cutLayoutId desde paper_cut_layouts. "
                    + "Totales (sheets/paper/cut) calculados en servidor. "
                    + "Dual pricing (solo response): sheetValue/totalPaperValue = cobro lista; "
                    + "plantSheetCost/totalPlantPaperValue = costo planta "
                    + "(con remanente: unitCost del remanente; sin remanente: igual a lista; cliente aporta: 0). "
                    + "plannedWastePercentage genera merma_corte vía company_waste_settings (NO usa wastePercentage del paper_cut_layout; ese campo es solo sugerencia UI). "
                    + "Si se omite plannedWastePercentage se usa el default de la compañía. "
                    + "plannedMakereadyQuantity suma pliegos fijos de arranque a esa merma; si se omite se usan los de la compañía (inicial 0). "
                    + "machineUsages guarda snapshot de máquinas type=corte-papel. "
                    + "null no toca las máquinas de la fase; [] las quita. "
                    + "Filas de faltante: isMissingSupply + parentRowId."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Corte actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updatePaperCutting(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdatePaperCuttingRequest.class),
                            examples = @ExampleObject(name = "UpdateCutting", value = ProductionOrderSwaggerExamples.PAPER_CUTTING_BODY)
                    )
            )
            @Valid @RequestBody UpdatePaperCuttingRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updatePaperCuttingUseCase.execute(
                productionOrderId, toPaperCuttingCommand(request), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-printing/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderPrinting",
            summary = "Actualiza Impresión.",
            description = "1 print por plancha + entries 0..N. inkEstimation.entries[] solo metadatos + "
                    + "objectKey/previewObjectKey (sin Base64); keys tmp/ se promueven al guardar. "
                    + "Tiro+retiro debe igualar colors de la plancha. "
                    + "plannedOperationalWastePercentage genera merma_operativa; si se omite se usa el default de la compañía. "
                    + "plannedMakereadyQuantity suma pliegos fijos de arranque; si se omite se usan los de la compañía (inicial 0). "
                    + "machineUsages guarda snapshot de máquinas type=impresion. null no toca las máquinas de la fase; [] las quita."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Impresión actualizada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updatePrinting(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdatePrintingRequest.class),
                            examples = @ExampleObject(name = "UpdatePrinting", value = ProductionOrderSwaggerExamples.PRINTING_BODY)
                    )
            )
            @Valid @RequestBody UpdatePrintingRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updatePrintingUseCase.execute(
                productionOrderId, toPrintingCommand(request), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-finished-products/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderFinishedProducts",
            summary = "Actualiza Terminados.",
            description = "type=FINISHED_PRODUCT. catalogItemId debe existir en finished_products. "
                    + "calculatedPrice/chargedPrice/appliedMinCost se calculan en servidor. Vinculación por plateId. "
                    + "machineUsages: un slot por plateId×catalogItemId (misma máquina permitida en varios ítems) "
                    + "con plannedWastePercentage opcional por fila. "
                    + "outsourcedItemUsages: slots de tercerización por plancha×ítem (varios con el mismo proveedor). "
                    + "null no toca; [] limpia la fase. "
                    + "plannedWastePercentage (body) genera merma_operativa de etapa; si se omite se promedia desde los slots. "
                    + "La respuesta incluye estimatedMachineCost y estimatedWasteCost de la fase."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Terminados actualizados",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class),
                    examples = @ExampleObject(name = "TerminadosOk", value = ProductionOrderSwaggerExamples.POSTPRESS_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updateFinishedProducts(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdatePostpressRequest.class),
                            examples = @ExampleObject(name = "UpdateFinishedProducts", value = ProductionOrderSwaggerExamples.POSTPRESS_BODY)
                    )
            )
            @Valid @RequestBody UpdatePostpressRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updatePostpressUseCase.execute(
                productionOrderId, PostpressType.FINISHED_PRODUCT, toPostpressCommand(request), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-finishing-processes/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderFinishingProcesses",
            summary = "Actualiza Acabados.",
            description = "type=FINISHING_PROCESS. catalogItemId debe existir en finishing_processes. "
                    + "positive/cliche no aplican. Vinculación por plateId. "
                    + "machineUsages: un slot por plateId×catalogItemId (misma máquina permitida en varios ítems) "
                    + "con plannedWastePercentage opcional por fila. "
                    + "outsourcedItemUsages: slots de tercerización por plancha×ítem (varios con el mismo proveedor). "
                    + "null no toca; [] limpia la fase. "
                    + "plannedWastePercentage (body) genera merma_operativa de etapa; si se omite se promedia desde los slots. "
                    + "La respuesta incluye estimatedMachineCost y estimatedWasteCost de la fase."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Acabados actualizados",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class),
                    examples = @ExampleObject(name = "AcabadosOk", value = ProductionOrderSwaggerExamples.FINISHING_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updateFinishingProcesses(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdatePostpressRequest.class),
                            examples = @ExampleObject(name = "UpdateFinishingProcesses", value = ProductionOrderSwaggerExamples.POSTPRESS_BODY)
                    )
            )
            @Valid @RequestBody UpdatePostpressRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updatePostpressUseCase.execute(
                productionOrderId, PostpressType.FINISHING_PROCESS, toPostpressCommand(request), authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-billing/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderBilling",
            summary = "Actualiza Cobro.",
            description = "Upsert de billing_details 1:1. clientCostingMode=exact|volume. "
                    + "Totales de cobro se calculan en servidor (no se persisten). "
                    + "quoted_price del resumen de costo se actualiza con totalToCharge."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cobro actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updateBilling(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdateBillingRequest.class),
                            examples = @ExampleObject(name = "UpdateBilling", value = ProductionOrderSwaggerExamples.BILLING_BODY)
                    )
            )
            @Valid @RequestBody UpdateBillingRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updateBillingUseCase.execute(
                productionOrderId,
                new UpdateProductionOrderBillingCommand(
                        request.version(), request.billingDiscountType(), request.billingDiscountValue(),
                        request.clientCostingMode(), request.clientDiscountType(), request.clientDiscountValue(),
                        request.clientProfitabilityType(), request.clientProfitabilityValue(),
                        request.clientVolumeCosting(), request.deliveryStartDate(), request.deliveryEndDate(),
                        request.advancePercentage(), request.clientSignatureName(), request.bankAccountId(),
                        request.completed(), toOperatorCommands(request.operators()), request.operatorUserId(),
                        toOutsourcedCommands(request.outsourcedStages())
                ),
                authentication
        );
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-outsourced-fulfillment/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateOutsourcedFulfillment",
            summary = "Actualiza el ciclo de Tercerización.",
            description = "Flujo independiente del menú Tercerización. Persiste solo envío, retorno, "
                    + "recepción, descripción y fulfillmentStatus de etapas ya tercerizadas. "
                    + "No modifica cobro (vendorCost/markup), proveedores de cotización, "
                    + "outsourcedItemUsages ni pasos del wizard de Producción."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Ciclo de tercerización actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updateOutsourcedFulfillment(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @Valid @RequestBody UpdateOutsourcedFulfillmentRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ProductionOrder updated = updateOutsourcedFulfillmentUseCase.execute(
                productionOrderId,
                new UpdateOutsourcedFulfillmentCommand(
                        request.version(),
                        toFulfillmentCycleCommands(request.stages())
                ),
                authentication
        );
        return responseFactory.success(httpRequest, HttpStatus.OK, ProductionOrderResponse.from(updated));
    }

    @PutMapping("/update-status/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderStatus",
            summary = "Cambia status de planta y/o baja lógica (state=false).",
            description = "Baja lógica sin restricción. Alternativa al DELETE físico cuando la OP no es elegible. "
                    + "Estado de planta: ANULADA reemplaza CANCELLED; el API acepta CANCELLED (y aliases) "
                    + "durante la transición y persiste/responde siempre ANULADA. "
                    + "Si el status pasa de un estado no-progreso a cualquier IN_PROGRESS*, el backend crea "
                    + "(idempotente) customer_orders con customerOrderId + odpNumber=ODP-{n} y la cuenta "
                    + "de Abonos abonosNumber=ABN-{n}; ambos se devuelven en la respuesta. "
                    + "En ese mismo paso congela el baseline de costos (estimatesFrozen / cost-baseline-lines) "
                    + "si aún no estaba congelado. "
                    + "Distinto de order_deliveries.deliveryNumber (ENT-{n}), cxcNumber (CXC) y paymentNumber LIQ-{n}. "
                    + "Remanentes con sourceProductionOrderId=esta OP: su status se sincroniza con la etapa "
                    + "de corte (planta/tercerizado → PENDING / IN_PROGRESS(_CUTTING) / AVAILABLE; "
                    + "OP ANULADA → ANULADA; INACTIVE no se sobrescribe)."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Estado actualizado (status de planta canónico; anulación → ANULADA; progreso → pedido)",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderSuccessEnvelope.class),
                    examples = {
                            @ExampleObject(
                                    name = "OpEnProgresoConPedido",
                                    summary = "IN_PROGRESS crea/devuelve customer_orders",
                                    value = ProductionOrderSwaggerExamples.SUCCESS_STATUS_IN_PROGRESS
                            ),
                            @ExampleObject(
                                    name = "OpAnulada",
                                    value = ProductionOrderSwaggerExamples.SUCCESS_STATUS_ANULADA
                            )
                    }
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse>> updateStatus(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdateStatusRequest.class),
                            examples = {
                                    @ExampleObject(
                                            name = "PasarAProgreso",
                                            summary = "Crea customer_orders (ODP-{n}) si aún no existe",
                                            value = ProductionOrderSwaggerExamples.STATUS_BODY_IN_PROGRESS
                                    ),
                                    @ExampleObject(name = "AnularOP", value = ProductionOrderSwaggerExamples.STATUS_BODY),
                                    @ExampleObject(
                                            name = "AnularOPCompatCancelled",
                                            summary = "Alias temporal CANCELLED → persiste ANULADA",
                                            value = ProductionOrderSwaggerExamples.STATUS_BODY_COMPAT_CANCELLED
                                    )
                            }
                    )
            )
            @Valid @RequestBody UpdateStatusRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        UpdateProductionOrderStatusUseCase.Result updated = updateStatusUseCase.execute(
                productionOrderId,
                new UpdateProductionOrderStatusCommand(request.version(), request.status(), request.state()),
                authentication
        );
        String companyId = companyResolver.resolveCompanyId(authentication);
        int cantidad = orderProgressService.getCantidadDisponible(
                companyId,
                updated.order().getProductionOrderId()
        );
        String abonosNumber = accountsReceivableRepository
                .findByProductionOrderId(companyId, updated.order().getProductionOrderId())
                .map(AccountsReceivable::getAbonosNumber)
                .orElse(null);
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                toResponse(updated.order(), cantidad, updated.customerOrder(), abonosNumber)
        );
    }

    @GetMapping("/stage-priorities")
    @Operation(
            operationId = "listProductionOrderStagePriorities",
            summary = "Consulta el turno de cada etapa de las órdenes en proceso."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Turnos por etapa",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "TurnosPorEtapa", value = ProductionOrderSwaggerExamples.STAGE_PRIORITIES)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<ProductionOrderRequests.StagePriorityResponse>>> listStagePriorities(
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                listStagePrioritiesUseCase.execute(authentication).stream()
                        .map(ProductionOrderRequests.StagePriorityResponse::from)
                        .toList()
        );
    }

    @PutMapping("/stage-priority")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "reorderProductionOrderStage",
            summary = "Define el turno de una etapa entre las órdenes en proceso.",
            description = "Solo aplica a órdenes en proceso. El cuerpo debe incluir todas esas órdenes, sin repetir. "
                    + "No cambia el turno de la orden completa ni version."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Turno de la etapa actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "TurnoEtapa", value = ProductionOrderSwaggerExamples.REORDER_STAGE_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<ReorderProductionOrderStageUseCase.StageAssignment>>> reorderStage(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ProductionOrderRequests.ReorderStageRequest.class),
                            examples = @ExampleObject(name = "ReordenarEtapa", value = ProductionOrderSwaggerExamples.REORDER_STAGE_BODY)
                    )
            )
            @Valid @RequestBody ProductionOrderRequests.ReorderStageRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                reorderStageUseCase.execute(request.stage(), request.productionOrderIds(), authentication)
        );
    }

    @PutMapping("/reorder")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(
            operationId = "reorderProductionOrders",
            summary = "Define el orden de trabajo de las órdenes abiertas.",
            description = "La posición es de la orden completa y la heredan todas las etapas. "
                    + "1 es la siguiente. El cuerpo debe incluir todas las órdenes abiertas "
                    + "(activas, no finalizadas ni anuladas), sin repetir. "
                    + "No modifica version, para no chocar con el guardado del wizard. "
                    + "El operador consulta ese orden al iniciar; no lo cambia."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cola actualizada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "ColaOrden", value = ProductionOrderSwaggerExamples.REORDER_OK)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<ReorderProductionOrdersUseCase.PriorityAssignment>>> reorder(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ProductionOrderRequests.ReorderRequest.class),
                            examples = @ExampleObject(name = "ReordenarOrdenes", value = ProductionOrderSwaggerExamples.REORDER_BODY)
                    )
            )
            @Valid @RequestBody ProductionOrderRequests.ReorderRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                reorderUseCase.execute(request.productionOrderIds(), authentication)
        );
    }

    @DeleteMapping("/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "deleteProductionOrder",
            summary = "Baja física condicionada (sin operadores y sin cobro).",
            description = "Solo si no hay filas en production_order_operators y billing_completed_at es NULL. "
                    + "Si no es elegible → 422. Cascade ON DELETE CASCADE en BD. "
                    + "Si no aplica, usar update-status con state=false."
    )
    @ApiResponse(responseCode = "204", description = "Eliminada físicamente")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            Authentication authentication
    ) {
        deleteUseCase.execute(productionOrderId, authentication);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/generate-billing-pdf/{productionOrderId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "generateProductionOrderBillingPdf",
            summary = "Genera el PDF de cobro.",
            description = "Responde application/pdf (attachment). Totales calculados en servidor."
    )
    @ApiResponse(
            responseCode = "200",
            description = "PDF de cobro",
            content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE)
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<byte[]> generateBillingPdf(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            Authentication authentication
    ) {
        byte[] pdf = generatePdfUseCase.execute(productionOrderId, authentication);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"production-order-" + productionOrderId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/{productionOrderId}/waste/reprint")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "registerProductionOrderReprintWaste",
            summary = "Registra un retrabajo como desperdicio.",
            description = "Agrega un registro desperdicio con waste_origin = retrabajo. "
                    + "phase: preprensa, corte-papel, impresion, terminados o acabados. quantity mayor que cero. "
                    + "wasteReason usa el mismo catálogo del cierre de fase y se guarda la etiqueta en note. "
                    + "machineId es opcional y solo valida que la máquina esté cotizada en la fase. "
                    + "Cada llamada agrega un registro: no reemplaza excesos ni retrabajos anteriores "
                    + "y no modifica quoted_price ni el total a cobrar. "
                    + "El trigger de waste_records recalcula el resumen de costo."
    )
    @ApiResponse(
            responseCode = "201",
            description = "Retrabajo registrado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ReprintWasteSuccessEnvelope.class),
                    examples = @ExampleObject(name = "RetrabajoCreado", value = ProductionOrderSwaggerExamples.REPRINT_CREATED)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<ProductionOrderResponse.ReprintWasteResponse>> reprint(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ProductionOrderRequests.ReprintWasteRequest.class),
                            examples = @ExampleObject(name = "Retrabajo", value = ProductionOrderSwaggerExamples.REPRINT_BODY)
                    )
            )
            @Valid @RequestBody ProductionOrderRequests.ReprintWasteRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        var saved = reprintWasteUseCase.execute(
                productionOrderId,
                request.phase(),
                request.quantity(),
                request.wasteReason(),
                request.machineId(),
                authentication
        );
        return responseFactory.created(
                httpRequest,
                "CREATED",
                "Retrabajo registrado",
                ProductionOrderResponse.ReprintWasteResponse.from(saved)
        );
    }

    @GetMapping("/{productionOrderId}/cost-summary")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "getProductionOrderCostSummary",
            summary = "Resumen de costo de la orden",
            description = "Lee production_order_cost_summary (material, máquina, merma, desperdicio, estimado vs real, margen) "
                    + "más baselineLines, actualCostLines y varianza por etapa. "
                    + "Tras estimatesFrozen=true el trigger no pisa estimated_* ni quoted_price; "
                    + "actualMaterialCost usa actualCostLines si existen. quoted_price no cambia con desperdicio."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Resumen de costo",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderCostSummarySuccessEnvelope.class),
                    examples = @ExampleObject(name = "ResumenCosto", value = ProductionOrderSwaggerExamples.COST_SUMMARY)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CostSummaryResponse>> costSummary(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                CostSummaryResponse.from(costSummaryUseCase.execute(productionOrderId, authentication))
        );
    }

    @GetMapping("/{productionOrderId}/cost-baseline-lines")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "listProductionOrderCostBaselineLines",
            summary = "Líneas de baseline congeladas",
            description = "Snapshot de insumos/costos estimados al primer IN_PROGRESS*. Vacío si aún no hay freeze. "
                    + "lineKind lo define el backend (PAPER, CUT, PLATE, DESIGN, NEW_PLATE, ASSEMBLY, INK, "
                    + "POSTPRESS, MACHINE, WASTE, OTHER, …); no es un enum cerrado en BD."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Baseline de costos",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderCostBaselineLineListSuccessEnvelope.class),
                    examples = @ExampleObject(
                            name = "BaselineCongelado",
                            value = ProductionOrderSwaggerExamples.COST_BASELINE_LINES
                    )
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<CostSummaryResponse.BaselineLineResponse>>> listBaselineLines(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        List<CostSummaryResponse.BaselineLineResponse> body = actualCostLinesUseCase
                .listBaseline(productionOrderId, authentication)
                .stream()
                .map(CostSummaryResponse.BaselineLineResponse::from)
                .toList();
        return responseFactory.success(httpRequest, HttpStatus.OK, body);
    }

    @GetMapping("/{productionOrderId}/actual-cost-lines")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "listProductionOrderActualCostLines",
            summary = "Costos reales de material por etapa",
            description = "Líneas capturadas post-aprobación. Alimentan actualMaterialCost del cost-summary."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Líneas de costo real",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderActualCostLineListSuccessEnvelope.class),
                    examples = @ExampleObject(
                            name = "CostosReales",
                            value = ProductionOrderSwaggerExamples.ACTUAL_COST_LINES
                    )
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<CostSummaryResponse.ActualCostLineResponse>>> listActualCostLines(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        List<CostSummaryResponse.ActualCostLineResponse> body = actualCostLinesUseCase
                .list(productionOrderId, authentication)
                .stream()
                .map(CostSummaryResponse.ActualCostLineResponse::from)
                .toList();
        return responseFactory.success(httpRequest, HttpStatus.OK, body);
    }

    @PostMapping("/{productionOrderId}/actual-cost-lines")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "createProductionOrderActualCostLine",
            summary = "Registra un costo real de insumo",
            description = "Requiere cotización congelada (primer IN_PROGRESS*). "
                    + "Opcionalmente enlaza baselineLineId. No altera quoted_price; la ganancia/sobrecosto queda en la etapa."
    )
    @ApiResponse(
            responseCode = "201",
            description = "Costo real creado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderActualCostLineSuccessEnvelope.class),
                    examples = @ExampleObject(
                            name = "CostoRealCreado",
                            value = ProductionOrderSwaggerExamples.ACTUAL_COST_LINE_CREATED
                    )
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CostSummaryResponse.ActualCostLineResponse>> createActualCostLine(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ActualCostLineRequest.class),
                            examples = @ExampleObject(
                                    name = "RegistrarCostoReal",
                                    value = ProductionOrderSwaggerExamples.ACTUAL_COST_LINE_BODY
                            )
                    )
            )
            @Valid @RequestBody ActualCostLineRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.created(
                httpRequest,
                "CREATED",
                "Costo real registrado",
                CostSummaryResponse.ActualCostLineResponse.from(
                        actualCostLinesUseCase.create(productionOrderId, toActualCostCommand(request), authentication)
                )
        );
    }

    @PutMapping("/{productionOrderId}/actual-cost-lines/{lineId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "updateProductionOrderActualCostLine",
            summary = "Actualiza un costo real",
            description = "Reemplaza cantidad/costo unitario/proveedor de una línea real. Recalcula actualMaterialCost."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Costo real actualizado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ProductionOrderActualCostLineSuccessEnvelope.class),
                    examples = @ExampleObject(
                            name = "CostoRealActualizado",
                            value = ProductionOrderSwaggerExamples.ACTUAL_COST_LINE_CREATED
                    )
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<CostSummaryResponse.ActualCostLineResponse>> updateActualCostLine(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @Parameter(description = "ID de la línea de costo real", example = "actual-cost-line-001")
            @PathVariable String lineId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ActualCostLineRequest.class),
                            examples = @ExampleObject(
                                    name = "ActualizarCostoReal",
                                    value = ProductionOrderSwaggerExamples.ACTUAL_COST_LINE_BODY
                            )
                    )
            )
            @Valid @RequestBody ActualCostLineRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                CostSummaryResponse.ActualCostLineResponse.from(
                        actualCostLinesUseCase.update(
                                productionOrderId, lineId, toActualCostCommand(request), authentication)
                )
        );
    }

    @DeleteMapping("/{productionOrderId}/actual-cost-lines/{lineId}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "deleteProductionOrderActualCostLine",
            summary = "Elimina un costo real",
            description = "Quita la línea; si no quedan líneas reales, actualMaterialCost vuelve al estimado congelado."
    )
    @ApiResponse(responseCode = "200", description = "Costo real eliminado")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<Void>> deleteActualCostLine(
            @Parameter(description = "ID de la orden", example = ProductionOrderSwaggerExamples.ORDER_ID)
            @PathVariable String productionOrderId,
            @Parameter(description = "ID de la línea de costo real", example = "actual-cost-line-001")
            @PathVariable String lineId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        actualCostLinesUseCase.delete(productionOrderId, lineId, authentication);
        return responseFactory.success(httpRequest, HttpStatus.OK, null);
    }

    private static ManageActualCostLinesUseCase.ActualCostLineCommand toActualCostCommand(ActualCostLineRequest request) {
        return new ManageActualCostLinesUseCase.ActualCostLineCommand(
                request.phase(),
                request.baselineLineId(),
                request.supplyName(),
                request.quantity(),
                request.unitCost(),
                request.supplierId(),
                request.supplierName(),
                request.costDate(),
                request.notes()
        );
    }

    @Schema(name = "ProductionOrderActualCostLineRequest")
    public record ActualCostLineRequest(
            @Schema(
                    description = "Etapa de la OP",
                    allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"},
                    example = "corte-papel"
            )
            @NotBlank String phase,
            @Schema(description = "Línea de baseline a comparar (opcional)", example = "baseline-line-001")
            String baselineLineId,
            @Schema(description = "Nombre del insumo", example = "Bond 70x100 75g")
            @NotBlank String supplyName,
            @Schema(description = "Cantidad real consumida", example = "520.00")
            @NotNull BigDecimal quantity,
            @Schema(description = "Costo unitario real", example = "1900.00")
            @NotNull BigDecimal unitCost,
            @Schema(example = "supplier-seed-001")
            String supplierId,
            @Schema(example = "Papeles del Norte")
            String supplierName,
            @Schema(description = "Fecha del costo; default CURRENT_DATE si se omite", example = "2026-09-22")
            LocalDate costDate,
            @Schema(example = "Compra urgente + merma de proveedor")
            String notes
    ) {
    }

    private static CreateProductionOrderCommand toCreateCommand(RegisterRequest request) {
        return new CreateProductionOrderCommand(
                request.clientId(), request.workName(), request.sellerId(), request.orderDate(),
                request.requestedQuantity(), request.proposalQuantity1(), request.proposalQuantity2(),
                request.operatorUserId(), request.finalWidthMm(), request.finalHeightMm()
        );
    }

    private static UpdateProductionOrderPrepressCommand toPrepressCommand(UpdatePrepressRequest request) {
        List<UpdateProductionOrderPrepressCommand.PlateInput> plates = request.plates() == null
                ? List.of()
                : request.plates().stream().map(ProductionOrderController::toPlateInput).toList();
        return new UpdateProductionOrderPrepressCommand(
                request.version(), request.isNewDesign(), request.designName(), request.existingDesignOrderId(),
                request.hasDesignCost(), request.designCost(), request.clientSuppliesPlates(),
                request.clientPlateType(), request.newPlateCost(), request.assemblyPriceId(),
                request.dieCutLine(), request.uvReserve(), request.stamping(), request.embossing(),
                request.prepressDiscountType(), request.prepressDiscountValue(), request.completed(),
                toOperatorCommands(request.operators()), request.operatorUserId(), plates,
                toMachineUsages(request.machineUsages()), request.plannedWastePercentage(),
                toOutsourcedCommand(request.outsourcedPricing()),
                toOutsourcedItemUsages(request.outsourcedItemUsages())
        );
    }

    private static UpdateProductionOrderPrepressCommand.PlateInput toPlateInput(PlateRequest p) {
        return new UpdateProductionOrderPrepressCommand.PlateInput(
                p.plateId(), p.colors(), p.plateTypeId(), p.quantity(), p.cavities(),
                p.sheetWidthCm(), p.sheetHeightCm(), p.printMachineId(), p.surplus(),
                p.platesCount(), p.detail(), p.observation(), p.manualEntry(), p.plateSupply(),
                p.plateReplacement(), p.replacementQuantity(), p.plateName(), p.plateSize(), p.platePrice(),
                toPlateMountingInput(p.mounting())
        );
    }

    private static UpdateProductionOrderPrepressCommand.PlateMountingInput toPlateMountingInput(
            ProductionOrderRequests.PlateMountingRequest m
    ) {
        if (m == null) {
            return null;
        }
        return new UpdateProductionOrderPrepressCommand.PlateMountingInput(
                m.mountWidthMm(), m.mountHeightMm(), m.bleedMm(), m.pieceGapMm(),
                m.paperTypeId(), m.paperGrammage(), m.coatedFilter(), m.suggestedPaperId()
        );
    }

    private static UpdateProductionOrderPaperCuttingCommand toPaperCuttingCommand(UpdatePaperCuttingRequest request) {
        List<UpdateProductionOrderPaperCuttingCommand.PaperRowInput> rows = request.paperRows() == null
                ? List.of()
                : request.paperRows().stream().map(ProductionOrderController::toPaperRowInput).toList();
        return new UpdateProductionOrderPaperCuttingCommand(
                request.version(), request.clientSuppliesPaperDefault(), request.roundingMargin(),
                request.completed(), toOperatorCommands(request.operators()), request.operatorUserId(),
                request.discountType(), request.discountValue(), rows,
                toMachineUsages(request.machineUsages()), request.plannedMakereadyQuantity(),
                toOutsourcedCommand(request.outsourcedPricing()),
                toOutsourcedItemUsages(request.outsourcedItemUsages())
        );
    }

    private static UpdateProductionOrderPaperCuttingCommand.PaperRowInput toPaperRowInput(PaperRowRequest r) {
        return new UpdateProductionOrderPaperCuttingCommand.PaperRowInput(
                r.paperRowId(), r.plateId(), r.parentRowId(), r.cutRowKey(), r.isMissingSupply(),
                r.missingSheetsQuantity(), r.clientSuppliesPaper(), r.paperId(),
                r.supplierId(), r.cutLayoutId(), r.paperCutLayoutId(), r.priceRule(),
                r.isPaperCut(), r.deliveredSheetsByClient(), r.manualGoodSizes(), r.manualSurplus(),
                r.plannedWastePercentage(), r.paperRemnantId(), r.layoutMode(), r.selectedCutRateId()
        );
    }

    private static UpdateProductionOrderPrintingCommand toPrintingCommand(UpdatePrintingRequest request) {
        List<UpdateProductionOrderPrintingCommand.PrintInput> prints = request.prints() == null
                ? List.of()
                : request.prints().stream().map(ProductionOrderController::toPrintInput).toList();
        return new UpdateProductionOrderPrintingCommand(
                request.version(), request.completed(),
                toOperatorCommands(request.operators()), request.operatorUserId(),
                request.plannedOperationalWastePercentage(),
                toMachineUsages(request.machineUsages()),
                prints,
                request.plannedMakereadyQuantity(),
                toOutsourcedCommand(request.outsourcedPricing()),
                toOutsourcedItemUsages(request.outsourcedItemUsages())
        );
    }

    private static UpdateProductionOrderPrintingCommand.PrintInput toPrintInput(PrintRequest p) {
        List<UpdateProductionOrderPrintingCommand.PrintEntryInput> entries = p.entries() == null
                ? List.of()
                : p.entries().stream().map(ProductionOrderController::toPrintEntryInput).toList();
        return new UpdateProductionOrderPrintingCommand.PrintInput(
                p.printId(), p.plateId(), p.clientSuppliesSherpa(), p.sherpaTestPrice(),
                p.machineOutputValue(), p.inkEstimation(), p.printingDiscountType(),
                p.printingDiscountValue(), p.completed(), entries
        );
    }

    private static UpdateProductionOrderPrintingCommand.PrintEntryInput toPrintEntryInput(PrintEntryRequest e) {
        return new UpdateProductionOrderPrintingCommand.PrintEntryInput(
                e.printEntryId(), e.shotsInkCount(), e.shotsInks(), e.reverseInkCount(), e.reverseInks(),
                e.basicFlipType(), e.basicThousandRateId(),
                e.basicRatePrice(), e.basicRateGripperFlipPrice(), e.basicRateSquareFlipPrice(),
                e.basicCalculatedThousands(), e.basicPrintingPrice(),
                e.pantoneFlipType(), e.clientSuppliesPantoneInk(), e.pantoneInkChargePrice(),
                e.pantoneThousandRateId(),
                e.pantoneRatePrice(), e.pantoneRateGripperFlipPrice(), e.pantoneRateSquareFlipPrice(),
                e.pantoneCalculatedThousands(), e.pantonePrintingPrice(),
                e.printingThousandRateId(),
                e.pantonePrintingThousandRateId(),
                e.shotsDisabledSlots(),
                e.reverseDisabledSlots()
        );
    }

    private static UpdateProductionOrderPostpressCommand toPostpressCommand(UpdatePostpressRequest request) {
        List<UpdateProductionOrderPostpressCommand.PostpressRecordInput> records = request.records() == null
                ? List.of()
                : request.records().stream().map(ProductionOrderController::toPostpressRecordInput).toList();
        return new UpdateProductionOrderPostpressCommand(
                request.version(), request.completed(),
                toOperatorCommands(request.operators()), request.operatorUserId(),
                request.discountType(), request.discountValue(), records,
                toMachineUsages(request.machineUsages()), request.plannedWastePercentage(),
                toOutsourcedCommand(request.outsourcedPricing()),
                toOutsourcedItemUsages(request.outsourcedItemUsages())
        );
    }

    private static UpdateProductionOrderPostpressCommand.PostpressRecordInput toPostpressRecordInput(
            PostpressRecordRequest r
    ) {
        List<UpdateProductionOrderPostpressCommand.PostpressLineInput> lines = r.lines() == null
                ? List.of()
                : r.lines().stream().map(ProductionOrderController::toPostpressLineInput).toList();
        return new UpdateProductionOrderPostpressCommand.PostpressRecordInput(
                r.recordId(), r.plateId(), r.completed(), lines
        );
    }

    private static UpdateProductionOrderPostpressCommand.PostpressLineInput toPostpressLineInput(
            PostpressLineRequest l
    ) {
        return new UpdateProductionOrderPostpressCommand.PostpressLineInput(
                l.lineId(), l.catalogItemId(), l.source(),
                l.valuePerCm2(), l.minCost(),
                l.areaFactor(), l.goodSizes(),
                l.calculatedPrice(), l.chargedPrice(),
                l.positive(), l.cliche(),
                l.pricingMode(), l.thousandRateId()
        );
    }

    private static ProductionOrderResponse toResponse(
            ProductionOrder order,
            int cantidadDisponible,
            CustomerOrder linkedOrder,
            String abonosNumber
    ) {
        return ProductionOrderResponse.from(
                order,
                cantidadDisponible,
                linkedOrder == null ? null : linkedOrder.getCustomerOrderId(),
                linkedOrder == null ? null : linkedOrder.getOdpNumber(),
                abonosNumber
        );
    }

    private static ProductionOrderResponse toListResponse(
            ProductionOrder order,
            int cantidadDisponible,
            CustomerOrder linkedOrder,
            String abonosNumber,
            java.math.BigDecimal quotedPrice
    ) {
        // Cabecera de tabla + tercerización. Sin placas/corte/impresión/postprensa.
        return ProductionOrderResponse.fromListItem(
                order,
                cantidadDisponible,
                linkedOrder == null ? null : linkedOrder.getCustomerOrderId(),
                linkedOrder == null ? null : linkedOrder.getOdpNumber(),
                abonosNumber,
                quotedPrice
        );
    }

    /**
     * {@code null} si el request omitió la clave {@code operators} (no tocar responsables).
     * Lista (posiblemente vacía) si la clave vino en el JSON → replace-all.
     */
    private static List<OperatorAssignmentCommand> toOperatorCommands(List<OperatorRequest> operators) {
        if (operators == null) {
            return null;
        }
        return operators.stream()
                .map(o -> new OperatorAssignmentCommand(o.stage(), o.userId(), o.roleCode()))
                .toList();
    }

    private static OutsourcedStageCommand toOutsourcedCommand(OutsourcedStageRequest request) {
        if (request == null) {
            return null;
        }
        return new OutsourcedStageCommand(
                request.stage(),
                request.enabled(),
                request.vendorCost(),
                request.markupPercent(),
                request.sellPrice(),
                request.supplierId(),
                request.supplierName(),
                request.quotedAt(),
                request.quantity(),
                request.costResponsibleUserId(),
                request.costResponsibleUserName(),
                request.quoteValidUntil(),
                request.sentAt(),
                request.sentDescription(),
                request.expectedReturnAt(),
                request.receivedAt(),
                request.receivedByUserId(),
                request.fulfillmentStatus()
        );
    }

    private static List<OutsourcedStageCommand> toOutsourcedCommands(List<OutsourcedStageRequest> rows) {
        if (rows == null) {
            return null;
        }
        return rows.stream().map(ProductionOrderController::toOutsourcedCommand).toList();
    }

    private static List<OutsourcedFulfillmentCycleCommand> toFulfillmentCycleCommands(
            List<OutsourcedFulfillmentCycleRequest> rows
    ) {
        if (rows == null) {
            return List.of();
        }
        return rows.stream()
                .map(row -> new OutsourcedFulfillmentCycleCommand(
                        row.stage(),
                        row.sentAt(),
                        row.sentDescription(),
                        row.expectedReturnAt(),
                        row.receivedAt(),
                        row.receivedByUserId(),
                        row.fulfillmentStatus()
                ))
                .toList();
    }

    private static List<MachineUsageInput> toMachineUsages(List<MachineUsageRequest> machines) {
        if (machines == null) {
            return null;
        }
        return machines.stream()
                .map(machine -> new MachineUsageInput(
                        machine.machineId(),
                        machine.estimatedSetupMinutes(),
                        machine.estimatedRunMinutes(),
                        machine.plateId(),
                        machine.catalogItemId(),
                        machine.catalogItemNameSnapshot(),
                        machine.plannedWastePercentage()
                ))
                .toList();
    }

    private static List<OutsourcedItemUsageInput> toOutsourcedItemUsages(
            List<ProductionOrderRequests.OutsourcedItemUsageRequest> rows
    ) {
        if (rows == null) {
            return null;
        }
        return rows.stream()
                .map(row -> new OutsourcedItemUsageInput(
                        row.plateId(),
                        row.catalogItemId(),
                        row.catalogItemNameSnapshot(),
                        row.supplierId(),
                        row.supplierName(),
                        row.vendorCost(),
                        row.markupPercent(),
                        row.sellPrice()
                ))
                .toList();
    }
}
