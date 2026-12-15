package com.inkcore.application.order.usecase;

import com.inkcore.application.order.OrderSupport;
import com.inkcore.domain.order.model.OrderPayment;
import com.inkcore.domain.order.model.PaymentType;
import com.inkcore.domain.order.ports.out.OrderPaymentRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Recibos de caja RC-{n} de un cliente (más reciente primero), para volver a imprimirlos.
 * Un recibo = el grupo de liquidaciones que comparten {@code receipt_number}.
 */
@Service
public class ListClientPaymentReceiptsUseCase {

    private final OrderSupport support;
    private final OrderPaymentRepositoryPort paymentRepository;

    public ListClientPaymentReceiptsUseCase(OrderSupport support, OrderPaymentRepositoryPort paymentRepository) {
        this.support = support;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public List<ReceiptSummary> execute(String clientId, Authentication authentication) {
        String companyId = support.companyId(authentication);
        if (clientId == null || clientId.isBlank()) return List.of();
        List<OrderPayment> payments = paymentRepository.findReceiptPaymentsByClientId(companyId, clientId.trim());
        Map<String, String> orderNumbers = new HashMap<>();
        Function<String, String> orderNumber = opId -> opId == null ? null : orderNumbers.computeIfAbsent(opId, id ->
                support.productionOrderRepository().findById(id).map(o -> o.getOrderNumber()).orElse(null));
        return summarize(payments, orderNumber);
    }

    static List<ReceiptSummary> summarize(List<OrderPayment> payments, Function<String, String> orderNumber) {
        Map<String, List<OrderPayment>> byReceipt = new LinkedHashMap<>();
        for (OrderPayment payment : payments) {
            String rc = payment.getReceiptNumber();
            if (rc == null || rc.isBlank()) continue;
            byReceipt.computeIfAbsent(rc.trim(), k -> new ArrayList<>()).add(payment);
        }
        List<ReceiptSummary> result = new ArrayList<>();
        for (Map.Entry<String, List<OrderPayment>> entry : byReceipt.entrySet()) {
            List<OrderPayment> group = entry.getValue();
            List<OrderPayment> originals = group.stream()
                    .filter(p -> p.getPaymentType() != PaymentType.REVERSION)
                    .toList();
            if (originals.isEmpty()) continue;
            Set<String> reversed = group.stream()
                    .filter(p -> p.getPaymentType() == PaymentType.REVERSION)
                    .map(OrderPayment::getReversedPaymentId)
                    .collect(Collectors.toSet());
            long reversedCount = originals.stream().filter(p -> reversed.contains(p.getOrderPaymentId())).count();
            String status = reversedCount == 0 ? "vigente" : reversedCount == originals.size() ? "anulado" : "anulado_parcial";
            OrderPayment head = originals.get(0);
            BigDecimal amount = originals.stream()
                    .map(p -> p.getAmount() == null ? BigDecimal.ZERO : p.getAmount())
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            List<String> orders = originals.stream()
                    .map(p -> orderNumber.apply(p.getProductionOrderId()))
                    .filter(n -> n != null && !n.isBlank())
                    .distinct()
                    .sorted()
                    .toList();
            result.add(new ReceiptSummary(
                    entry.getKey(),
                    head.getPaidAt(),
                    amount,
                    head.getPaymentMethod() == null ? null : head.getPaymentMethod().getDbValue(),
                    head.getReference(),
                    originals.size(),
                    orders,
                    status
            ));
        }
        result.sort(Comparator.comparingLong((ReceiptSummary r) -> receiptSequence(r.receiptNumber())).reversed());
        return result;
    }

    private static long receiptSequence(String receiptNumber) {
        try {
            return Long.parseLong(receiptNumber.substring(receiptNumber.indexOf('-') + 1));
        } catch (RuntimeException e) {
            return -1;
        }
    }

    public record ReceiptSummary(
            String receiptNumber,
            LocalDateTime paidAt,
            BigDecimal amount,
            String paymentMethod,
            String reference,
            int cxcCount,
            List<String> orderNumbers,
            /** vigente | anulado | anulado_parcial */
            String status
    ) {
    }
}
