package com.inkcore.infrastructure.in.rest.clients;

import com.inkcore.application.order.usecase.CreateClientPaymentReceiptUseCase;
import com.inkcore.application.order.usecase.GetClientPaymentReceiptUseCase;
import com.inkcore.application.order.usecase.ListClientPaymentReceiptsUseCase;
import com.inkcore.application.order.usecase.ReverseClientPaymentReceiptUseCase;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.MediaType;
import com.inkcore.infrastructure.in.rest.openapi.ClientPaymentReceiptDetailSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ClientPaymentReceiptReversalSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ClientPaymentReceiptSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.orders.OrderResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/clients")
@Tag(
        name = "Recibos de caja",
        description = "Pago de un cliente repartido entre varias de sus CxC (recibo RC-{n}). "
                + "Cada CxC recibe su abono LIQ-{n} y cambia de estado (parcial/pagada)."
)
@SecurityRequirement(name = "bearerAuth")
public class ClientPaymentReceiptController {

    private final CreateClientPaymentReceiptUseCase createUseCase;
    private final ReverseClientPaymentReceiptUseCase reverseUseCase;
    private final GetClientPaymentReceiptUseCase getUseCase;
    private final ListClientPaymentReceiptsUseCase listUseCase;
    private final ApiResponseFactory responseFactory;

    public ClientPaymentReceiptController(
            CreateClientPaymentReceiptUseCase createUseCase,
            ReverseClientPaymentReceiptUseCase reverseUseCase,
            GetClientPaymentReceiptUseCase getUseCase,
            ListClientPaymentReceiptsUseCase listUseCase,
            ApiResponseFactory responseFactory
    ) {
        this.listUseCase = listUseCase;
        this.createUseCase = createUseCase;
        this.reverseUseCase = reverseUseCase;
        this.getUseCase = getUseCase;
        this.responseFactory = responseFactory;
    }

    @PostMapping("/{clientId}/payment-receipts")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "createClientPaymentReceipt",
            summary = "Registrar un pago del cliente repartido entre varias CxC",
            description = "Crea el recibo RC-{n} y, por cada CxC indicada, una liquidación LIQ-{n} tipo abono "
                    + "aplicada a esa CxC (misma regla que POST /orders/{op}/payments). Todo o nada. "
                    + "Reglas: las CxC deben ser del cliente y estar pendientes o parciales; "
                    + "Σ allocations.amount = amount; ninguna parte supera el saldo de su CxC; "
                    + "solo medios de caja (no retención)."
    )
    @ApiResponse(
            responseCode = "201",
            description = "Recibo de caja creado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ClientPaymentReceiptSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<OrderResponses.ClientPaymentReceiptResponse>> create(
            @Parameter(description = "ID del cliente", required = true) @PathVariable String clientId,
            @Valid @RequestBody CreateClientPaymentReceiptRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        CreateClientPaymentReceiptUseCase.ReceiptResult result = createUseCase.execute(
                new CreateClientPaymentReceiptUseCase.CreateReceiptCommand(
                        clientId,
                        request.amount(),
                        request.paymentMethod(),
                        request.reference(),
                        request.paidAt(),
                        request.notes(),
                        request.allocations().stream()
                                .map(a -> new CreateClientPaymentReceiptUseCase.Allocation(a.cxcDocumentId(), a.amount()))
                                .toList()
                ),
                authentication
        );
        return responseFactory.success(
                httpRequest,
                HttpStatus.CREATED,
                OrderResponses.ClientPaymentReceiptResponse.from(result)
        );
    }

    @GetMapping("/{clientId}/payment-receipts")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "listClientPaymentReceipts",
            summary = "Listar los recibos de caja de un cliente",
            description = "Recibos RC-{n} del cliente, del más reciente al más antiguo, con su estado "
                    + "(vigente, anulado, anulado_parcial). Para volver a imprimir uno use GET .../{receiptNumber}."
    )
    @ApiResponse(responseCode = "200", description = "Recibos de caja del cliente")
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<OrderResponses.ClientPaymentReceiptSummaryResponse>>> list(
            @Parameter(description = "ID del cliente", required = true) @PathVariable String clientId,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                listUseCase.execute(clientId, authentication).stream()
                        .map(OrderResponses.ClientPaymentReceiptSummaryResponse::from)
                        .toList()
        );
    }

    @GetMapping("/{clientId}/payment-receipts/{receiptNumber}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "getClientPaymentReceipt",
            summary = "Consultar un recibo de caja para imprimirlo",
            description = "Devuelve el recibo RC-{n}: datos del pago y una línea por CxC con su saldo antes y "
                    + "después del recibo (histórico), el valor aplicado, la LIQ y si fue anulada. 404 si no existe."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Recibo de caja",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ClientPaymentReceiptDetailSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<OrderResponses.ClientPaymentReceiptDetailResponse>> get(
            @Parameter(description = "ID del cliente", required = true) @PathVariable String clientId,
            @Parameter(description = "Número del recibo", required = true, example = "RC-4")
            @PathVariable String receiptNumber,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return responseFactory.success(
                httpRequest,
                HttpStatus.OK,
                OrderResponses.ClientPaymentReceiptDetailResponse.from(
                        getUseCase.execute(clientId, receiptNumber, authentication))
        );
    }

    @PostMapping("/{clientId}/payment-receipts/{receiptNumber}/reverse")
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "reverseClientPaymentReceipt",
            summary = "Anular un recibo de caja completo",
            description = "Anula (append-only) cada abono LIQ vigente del recibo; cada CxC recupera su saldo y estado. "
                    + "409 si el recibo ya estaba anulado."
    )
    @ApiResponse(
            responseCode = "201",
            description = "Recibo de caja anulado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ClientPaymentReceiptReversalSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<OrderResponses.ClientPaymentReceiptReversalResponse>> reverse(
            @Parameter(description = "ID del cliente", required = true) @PathVariable String clientId,
            @Parameter(description = "Número del recibo", required = true, example = "RC-4")
            @PathVariable String receiptNumber,
            @RequestBody(required = false) ReverseClientPaymentReceiptRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        ReverseClientPaymentReceiptUseCase.ReverseReceiptResult result = reverseUseCase.execute(
                clientId, receiptNumber, request == null ? null : request.reason(), authentication);
        return responseFactory.success(
                httpRequest,
                HttpStatus.CREATED,
                OrderResponses.ClientPaymentReceiptReversalResponse.from(result)
        );
    }

    @Schema(name = "ClientPaymentReceiptAllocationRequest", description = "Valor que se aplica a una CxC del cliente")
    public record AllocationRequest(
            @Schema(example = "cxc-uuid-001", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank String cxcDocumentId,
            @Schema(example = "150000.00", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull @DecimalMin("0.01") BigDecimal amount
    ) {
    }

    @Schema(name = "CreateClientPaymentReceiptRequest", description = "Pago recibido del cliente y su reparto por CxC")
    public record CreateClientPaymentReceiptRequest(
            @Schema(description = "Valor recibido; debe ser igual a la suma de allocations", example = "350000.00",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @Schema(allowableValues = {"efectivo", "transferencia", "cheque", "tarjeta", "otro"},
                    example = "transferencia", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank String paymentMethod,
            @Schema(example = "TRF-88812") String reference,
            @Schema(description = "Fecha/hora del pago (sin Z)", example = "2026-12-10T10:00:00")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime paidAt,
            @Schema(example = "Pago facturas noviembre") String notes,
            @NotEmpty List<@Valid AllocationRequest> allocations
    ) {
    }

    @Schema(name = "ReverseClientPaymentReceiptRequest", description = "Motivo opcional de anulación del recibo")
    public record ReverseClientPaymentReceiptRequest(
            @Schema(example = "Transferencia rechazada") String reason
    ) {
    }
}
