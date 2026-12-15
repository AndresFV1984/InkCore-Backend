package com.inkcore.application.order.usecase;

import com.inkcore.application.order.OrderSupport;
import com.inkcore.domain.client.model.Client;
import com.inkcore.domain.client.ports.out.ClientRepositoryPort;
import com.inkcore.domain.order.model.CxcDocumentConcept;
import com.inkcore.domain.order.model.CxcDocumentStatus;
import com.inkcore.domain.order.model.NegotiatedAddition;
import com.inkcore.domain.order.model.OrderCxcDocument;
import com.inkcore.domain.order.model.OrderPayment;
import com.inkcore.domain.order.model.OrderPaymentApplication;
import com.inkcore.domain.order.model.PaymentApplicationStatus;
import com.inkcore.domain.order.model.PaymentType;
import com.inkcore.domain.order.ports.out.NegotiatedAdditionRepositoryPort;
import com.inkcore.domain.order.ports.out.OrderCxcDocumentRepositoryPort;
import com.inkcore.domain.order.ports.out.OrderDeliveryRepositoryPort;
import com.inkcore.domain.order.ports.out.OrderPaymentApplicationRepositoryPort;
import com.inkcore.domain.order.ports.out.OrderPaymentRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.domain.user.model.User;
import com.inkcore.domain.user.ports.out.UserRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Consulta un recibo de caja RC-{n} para imprimirlo: encabezado del pago (cliente, medio, referencia,
 * fecha, valor) y una línea por CxC con el saldo que tenía <b>antes</b> y <b>después</b> del recibo
 * (reconstruido desde las aplicaciones de pago, no el saldo actual), más si la línea fue anulada.
 */
@Service
public class GetClientPaymentReceiptUseCase {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final OrderSupport support;
    private final OrderPaymentRepositoryPort paymentRepository;
    private final OrderPaymentApplicationRepositoryPort applicationRepository;
    private final OrderCxcDocumentRepositoryPort cxcDocumentRepository;
    private final OrderDeliveryRepositoryPort deliveryRepository;
    private final NegotiatedAdditionRepositoryPort additionRepository;
    private final ClientRepositoryPort clientRepository;
    private final UserRepositoryPort userRepository;

    public GetClientPaymentReceiptUseCase(
            OrderSupport support,
            OrderPaymentRepositoryPort paymentRepository,
            OrderPaymentApplicationRepositoryPort applicationRepository,
            OrderCxcDocumentRepositoryPort cxcDocumentRepository,
            OrderDeliveryRepositoryPort deliveryRepository,
            NegotiatedAdditionRepositoryPort additionRepository,
            ClientRepositoryPort clientRepository,
            UserRepositoryPort userRepository
    ) {
        this.support = support;
        this.paymentRepository = paymentRepository;
        this.applicationRepository = applicationRepository;
        this.cxcDocumentRepository = cxcDocumentRepository;
        this.deliveryRepository = deliveryRepository;
        this.additionRepository = additionRepository;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ReceiptDetail execute(String clientId, String receiptNumber, Authentication authentication) {
        String companyId = support.companyId(authentication);
        String number = receiptNumber == null ? "" : receiptNumber.trim().toUpperCase();
        List<OrderPayment> payments = paymentRepository.findByReceiptNumber(companyId, number).stream()
                .filter(p -> clientId != null && clientId.equals(p.getClientId()))
                .toList();
        List<OrderPayment> originals = payments.stream()
                .filter(p -> p.getPaymentType() != PaymentType.REVERSION)
                .sorted(Comparator.comparing(OrderPayment::getPaymentNumber, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        if (originals.isEmpty()) {
            throw new ResourceNotFoundException("CLIENT_PAYMENT_RECEIPT_NOT_FOUND", "Recibo de caja no encontrado");
        }
        Map<String, OrderPayment> reversalByOriginalId = new HashMap<>();
        for (OrderPayment p : payments) {
            if (p.getPaymentType() == PaymentType.REVERSION && p.getReversedPaymentId() != null) {
                reversalByOriginalId.put(p.getReversedPaymentId(), p);
            }
        }

        // Momento de reversión de cualquier pago de las OP involucradas (para reconstruir saldos históricos).
        Map<String, LocalDateTime> reversalTimeByPaymentId = new HashMap<>();
        for (String opId : originals.stream().map(OrderPayment::getProductionOrderId).distinct().toList()) {
            for (OrderPayment p : paymentRepository.findByProductionOrderId(companyId, opId)) {
                if (p.getPaymentType() == PaymentType.REVERSION && p.getReversedPaymentId() != null) {
                    reversalTimeByPaymentId.put(p.getReversedPaymentId(), timeOf(p));
                }
            }
        }

        List<ReceiptDetailLine> lines = new ArrayList<>();
        for (OrderPayment payment : originals) {
            List<OrderPaymentApplication> own = applicationRepository.findByPaymentId(companyId, payment.getOrderPaymentId());
            String cxcId = own.stream()
                    .map(OrderPaymentApplication::getCxcDocumentId)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            Optional<OrderCxcDocument> cxc = cxcId == null ? Optional.empty() : cxcDocumentRepository.findById(companyId, cxcId);
            BigDecimal applied = scale(payment.getAmount());
            BigDecimal before = null;
            BigDecimal after = null;
            BigDecimal currentRemaining = null;
            if (cxc.isPresent()) {
                List<OrderPaymentApplication> cxcApps = applicationRepository.findAllByCxcDocumentId(companyId, cxcId);
                before = balanceBefore(cxc.get().getTotal(), cxcApps, payment, reversalTimeByPaymentId);
                after = before.subtract(applied).max(ZERO);
                BigDecimal sum = cxcDocumentRepository.sumApplied(companyId, cxcId);
                currentRemaining = scale(cxc.get().getTotal().subtract(sum == null ? BigDecimal.ZERO : sum)).max(ZERO);
            }
            OrderPayment reversal = reversalByOriginalId.get(payment.getOrderPaymentId());
            lines.add(new ReceiptDetailLine(
                    payment,
                    cxc.orElse(null),
                    orderNumber(payment.getProductionOrderId()),
                    support.resolveOdpNumber(companyId, payment.getProductionOrderId()),
                    cxc.map(doc -> sourceNumber(companyId, doc)).orElse(null),
                    before,
                    applied,
                    after,
                    currentRemaining,
                    reversal
            ));
        }

        OrderPayment head = originals.get(0);
        Client client = clientRepository.findById(clientId).orElse(null);
        BigDecimal amount = originals.stream().map(p -> scale(p.getAmount())).reduce(ZERO, BigDecimal::add);
        long reversedCount = lines.stream().filter(l -> l.reversal() != null).count();
        String status = reversedCount == 0 ? "vigente" : reversedCount == lines.size() ? "anulado" : "anulado_parcial";
        return new ReceiptDetail(
                number,
                clientId,
                client == null ? null : client.getName(),
                client == null ? null : client.getDocumentType(),
                client == null ? null : client.getIdentification(),
                amount,
                head.getPaymentMethod() == null ? null : head.getPaymentMethod().getDbValue(),
                head.getReference(),
                head.getPaidAt(),
                stripReceiptPrefix(head.getNotes(), number),
                head.getRegisteredBy(),
                userName(head.getRegisteredBy()),
                status,
                lines
        );
    }

    /**
     * Saldo de la CxC justo antes de aplicar {@code payment}: total menos las aplicaciones de otros pagos
     * creadas antes y que en ese momento seguían vigentes (no reversadas todavía).
     */
    static BigDecimal balanceBefore(
            BigDecimal total,
            List<OrderPaymentApplication> cxcApps,
            OrderPayment payment,
            Map<String, LocalDateTime> reversalTimeByPaymentId
    ) {
        LocalDateTime at = cxcApps.stream()
                .filter(a -> payment.getOrderPaymentId().equals(a.getPaymentId()))
                .map(GetClientPaymentReceiptUseCase::timeOf)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(timeOf(payment));
        BigDecimal appliedBefore = BigDecimal.ZERO;
        for (OrderPaymentApplication app : cxcApps) {
            if (payment.getOrderPaymentId().equals(app.getPaymentId())) continue;
            LocalDateTime appTime = timeOf(app);
            if (at == null || appTime == null || !appTime.isBefore(at)) continue;
            if (app.getStatus() == PaymentApplicationStatus.REVERSADO) {
                LocalDateTime reversedAt = reversalTimeByPaymentId.get(app.getPaymentId());
                if (reversedAt == null || !reversedAt.isAfter(at)) continue;
            }
            appliedBefore = appliedBefore.add(app.getAmount() == null ? BigDecimal.ZERO : app.getAmount());
        }
        return scale(total.subtract(appliedBefore)).max(ZERO);
    }

    private String orderNumber(String productionOrderId) {
        if (productionOrderId == null) return null;
        return support.productionOrderRepository().findById(productionOrderId)
                .map(order -> order.getOrderNumber())
                .orElse(null);
    }

    private String sourceNumber(String companyId, OrderCxcDocument doc) {
        if (doc.getConcept() == CxcDocumentConcept.ENTREGA && doc.getSourceDeliveryId() != null) {
            return deliveryRepository.findById(companyId, doc.getSourceDeliveryId())
                    .map(d -> d.getDeliveryNumber())
                    .orElse(null);
        }
        if (doc.getConcept() == CxcDocumentConcept.EXTRA && doc.getSourceAdditionId() != null) {
            return additionRepository.findByProductionOrderId(companyId, doc.getProductionOrderId()).stream()
                    .filter(a -> doc.getSourceAdditionId().equals(a.getOrderNegotiatedAdditionId()))
                    .map(NegotiatedAddition::getAdditionNumber)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private String userName(String userId) {
        if (userId == null || userId.isBlank()) return null;
        return userRepository.findById(userId.trim()).map(User::getName).orElse(null);
    }

    /** Las notas de cada LIQ se guardan como "RC-n · {notas}" o "Recibo RC-n"; devuelve solo lo escrito. */
    static String stripReceiptPrefix(String notes, String receiptNumber) {
        if (notes == null) return null;
        String value = notes.trim();
        if (value.equals("Recibo " + receiptNumber)) return null;
        String prefix = receiptNumber + " · ";
        if (value.startsWith(prefix)) value = value.substring(prefix.length()).trim();
        return value.isEmpty() ? null : value;
    }

    private static LocalDateTime timeOf(OrderPaymentApplication app) {
        return app.getCreatedAt() != null ? app.getCreatedAt() : app.getAppliedAt();
    }

    private static LocalDateTime timeOf(OrderPayment payment) {
        return payment.getCreatedAt() != null ? payment.getCreatedAt() : payment.getPaidAt();
    }

    private static BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    /** Una CxC del recibo con su saldo histórico (antes/después) y la anulación de su LIQ, si la hubo. */
    public record ReceiptDetailLine(
            OrderPayment payment,
            OrderCxcDocument cxcDocument,
            String orderNumber,
            String odpNumber,
            String sourceNumber,
            BigDecimal balanceBefore,
            BigDecimal amountApplied,
            BigDecimal balanceAfter,
            BigDecimal currentRemaining,
            OrderPayment reversal
    ) {
        public String currentStatus() {
            return cxcDocument == null || cxcDocument.getStatus() == null
                    ? CxcDocumentStatus.PENDIENTE.getDbValue()
                    : cxcDocument.getStatus().getDbValue();
        }
    }

    public record ReceiptDetail(
            String receiptNumber,
            String clientId,
            String clientName,
            String clientDocumentType,
            String clientIdentification,
            BigDecimal amount,
            String paymentMethod,
            String reference,
            LocalDateTime paidAt,
            String notes,
            String registeredBy,
            String registeredByName,
            /** vigente | anulado | anulado_parcial */
            String status,
            List<ReceiptDetailLine> lines
    ) {
    }
}
