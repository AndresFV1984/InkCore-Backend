package com.inkcore.application.order.usecase;

import com.inkcore.application.order.OrderSupport;
import com.inkcore.domain.order.exception.OrderBusinessRuleException;
import com.inkcore.domain.order.model.CxcDocumentStatus;
import com.inkcore.domain.order.model.OrderCxcDocument;
import com.inkcore.domain.order.model.PaymentMethod;
import com.inkcore.domain.order.ports.out.OrderCxcDocumentRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Recibo de caja de cliente (RC-{n}): un pago recibido que el usuario reparte entre varias CxC
 * abiertas del mismo cliente. Cada parte se registra como una liquidación LIQ-{n} aplicada a su CxC
 * (misma regla que el pago desde una OP), así cada CxC queda con su abono y su estado
 * pendiente → parcial → pagada. Todo o nada: si una parte falla, no se registra ninguna.
 *
 * Reglas (práctica estándar de cartera):
 * - Un recibo = un cliente; solo CxC de ese cliente.
 * - Σ partes = valor recibido (sin diferencias sin explicar).
 * - Ninguna parte supera el saldo de su CxC (el sobrepago no se reparte en silencio).
 * - Solo CxC pendientes o parciales; el pago es de caja (no retención).
 */
@Service
public class CreateClientPaymentReceiptUseCase {

    private final OrderSupport support;
    private final OrderCxcDocumentRepositoryPort cxcDocumentRepository;
    private final CreateOrderPaymentUseCase createPaymentUseCase;

    public CreateClientPaymentReceiptUseCase(
            OrderSupport support,
            OrderCxcDocumentRepositoryPort cxcDocumentRepository,
            CreateOrderPaymentUseCase createPaymentUseCase
    ) {
        this.support = support;
        this.cxcDocumentRepository = cxcDocumentRepository;
        this.createPaymentUseCase = createPaymentUseCase;
    }

    @Transactional
    public ReceiptResult execute(CreateReceiptCommand command, Authentication authentication) {
        String companyId = support.companyId(authentication);
        String clientId = requireText(command.clientId(), "clientId es obligatorio");
        BigDecimal received = scale(command.amount());
        if (received == null || received.signum() <= 0) {
            throw new OrderBusinessRuleException("El valor recibido debe ser mayor que 0");
        }
        PaymentMethod method = PaymentMethod.fromValue(command.paymentMethod());
        if (!method.isCashChannel()) {
            throw new OrderBusinessRuleException("El recibo de caja solo admite pagos de caja (no retenciones)");
        }
        List<Allocation> allocations = command.allocations() == null ? List.of() : command.allocations();
        if (allocations.isEmpty()) {
            throw new OrderBusinessRuleException("Seleccione al menos una CxC a pagar");
        }

        Set<String> seen = new HashSet<>();
        BigDecimal allocatedTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Allocation allocation : allocations) {
            String id = requireText(allocation.cxcDocumentId(), "cxcDocumentId es obligatorio en cada CxC");
            if (!seen.add(id)) {
                throw new OrderBusinessRuleException("La CxC está repetida en el recibo");
            }
            BigDecimal part = scale(allocation.amount());
            if (part == null || part.signum() <= 0) {
                throw new OrderBusinessRuleException("El valor a aplicar en cada CxC debe ser mayor que 0");
            }
            allocatedTotal = allocatedTotal.add(part);
        }
        if (allocatedTotal.compareTo(received) != 0) {
            throw new OrderBusinessRuleException(
                    "La suma aplicada a las CxC (" + allocatedTotal.toPlainString()
                            + ") debe ser igual al valor recibido (" + received.toPlainString() + ")"
            );
        }

        // Bloquea las CxC en orden estable (evita interbloqueos entre recibos simultáneos) y valida.
        List<Allocation> ordered = allocations.stream()
                .sorted(Comparator.comparing(a -> a.cxcDocumentId().trim()))
                .toList();
        List<OrderCxcDocument> targets = new ArrayList<>();
        for (Allocation allocation : ordered) {
            OrderCxcDocument doc = cxcDocumentRepository
                    .findByIdForUpdate(companyId, allocation.cxcDocumentId().trim())
                    .orElseThrow(() -> new OrderBusinessRuleException("CxC no encontrada"));
            if (!clientId.equals(doc.getClientId())) {
                throw new OrderBusinessRuleException(
                        "La CxC " + doc.getCxcNumber() + " no pertenece al cliente seleccionado");
            }
            if (doc.getStatus() == CxcDocumentStatus.ANULADA || doc.getStatus() == CxcDocumentStatus.PAGADA) {
                throw new OrderBusinessRuleException(
                        "La CxC " + doc.getCxcNumber() + " no admite abonos (estado "
                                + doc.getStatus().getDbValue() + ")");
            }
            BigDecimal remaining = remaining(companyId, doc);
            BigDecimal part = scale(allocation.amount());
            if (part.compareTo(remaining) > 0) {
                throw new OrderBusinessRuleException(
                        "El valor para la CxC " + doc.getCxcNumber() + " (" + part.toPlainString()
                                + ") supera su saldo (" + remaining.toPlainString() + ")");
            }
            targets.add(doc);
        }

        String receiptNumber = support.nextReceiptNumber(companyId);
        String notes = blankToNull(command.notes());
        List<ReceiptLine> lines = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            Allocation allocation = ordered.get(i);
            OrderCxcDocument doc = targets.get(i);
            CreateOrderPaymentUseCase.CreatePaymentResult payment = createPaymentUseCase.execute(
                    new CreateOrderPaymentUseCase.CreateOrderPaymentCommand(
                            doc.getProductionOrderId(),
                            scale(allocation.amount()),
                            "abono",
                            method.getDbValue(),
                            command.reference(),
                            null,
                            null,
                            null,
                            null,
                            null,
                            command.paidAt(),
                            notes == null ? "Recibo " + receiptNumber : receiptNumber + " · " + notes,
                            doc.getConcept().getDbValue(),
                            doc.getCxcDocumentId(),
                            receiptNumber
                    ),
                    authentication
            );
            OrderCxcDocument after = cxcDocumentRepository
                    .findById(companyId, doc.getCxcDocumentId())
                    .orElse(doc);
            lines.add(new ReceiptLine(after, payment, remaining(companyId, after)));
        }

        return new ReceiptResult(receiptNumber, clientId, received, lines);
    }

    private BigDecimal remaining(String companyId, OrderCxcDocument doc) {
        BigDecimal applied = cxcDocumentRepository.sumApplied(companyId, doc.getCxcDocumentId());
        BigDecimal value = doc.getTotal().subtract(applied == null ? BigDecimal.ZERO : applied)
                .setScale(2, RoundingMode.HALF_UP);
        return value.signum() < 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : value;
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new OrderBusinessRuleException(message);
        }
        return value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record Allocation(String cxcDocumentId, BigDecimal amount) {
    }

    public record CreateReceiptCommand(
            String clientId,
            BigDecimal amount,
            String paymentMethod,
            String reference,
            LocalDateTime paidAt,
            String notes,
            List<Allocation> allocations
    ) {
    }

    /** Una CxC del recibo: el documento después del abono, la liquidación LIQ creada y el saldo que queda. */
    public record ReceiptLine(
            OrderCxcDocument cxcDocument,
            CreateOrderPaymentUseCase.CreatePaymentResult payment,
            BigDecimal remaining
    ) {
    }

    public record ReceiptResult(
            String receiptNumber,
            String clientId,
            BigDecimal amount,
            List<ReceiptLine> lines
    ) {
    }
}
