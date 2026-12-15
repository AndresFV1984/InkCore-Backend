package com.inkcore.application.order.usecase;

import com.inkcore.application.order.OrderSupport;
import com.inkcore.domain.order.exception.OrderConflictException;
import com.inkcore.domain.order.model.OrderPayment;
import com.inkcore.domain.order.model.PaymentType;
import com.inkcore.domain.order.ports.out.OrderPaymentRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Anula un recibo de caja RC-{n}: anula (append-only) cada liquidación vigente del recibo, lo que
 * revierte sus aplicaciones y devuelve el saldo a cada CxC. Las liquidaciones ya anuladas una a una
 * se omiten; si no queda ninguna vigente, el recibo ya estaba anulado (409).
 */
@Service
public class ReverseClientPaymentReceiptUseCase {

    private final OrderSupport support;
    private final OrderPaymentRepositoryPort paymentRepository;
    private final ReverseOrderPaymentUseCase reversePaymentUseCase;

    public ReverseClientPaymentReceiptUseCase(
            OrderSupport support,
            OrderPaymentRepositoryPort paymentRepository,
            ReverseOrderPaymentUseCase reversePaymentUseCase
    ) {
        this.support = support;
        this.paymentRepository = paymentRepository;
        this.reversePaymentUseCase = reversePaymentUseCase;
    }

    @Transactional
    public ReverseReceiptResult execute(
            String clientId,
            String receiptNumber,
            String reason,
            Authentication authentication
    ) {
        String companyId = support.companyId(authentication);
        String number = receiptNumber == null ? "" : receiptNumber.trim().toUpperCase();
        List<OrderPayment> payments = paymentRepository.findByReceiptNumber(companyId, number).stream()
                .filter(p -> clientId != null && clientId.equals(p.getClientId()))
                .toList();
        if (payments.isEmpty()) {
            throw new ResourceNotFoundException("CLIENT_PAYMENT_RECEIPT_NOT_FOUND", "Recibo de caja no encontrado");
        }

        Set<String> reversedIds = payments.stream()
                .filter(p -> p.getPaymentType() == PaymentType.REVERSION)
                .map(OrderPayment::getReversedPaymentId)
                .collect(Collectors.toSet());
        List<OrderPayment> active = payments.stream()
                .filter(p -> p.getPaymentType() != PaymentType.REVERSION)
                .filter(p -> !reversedIds.contains(p.getOrderPaymentId()))
                .toList();
        if (active.isEmpty()) {
            throw new OrderConflictException("Este recibo de caja ya fue anulado");
        }

        String note = reason == null || reason.isBlank()
                ? "Recibo " + number + " anulado"
                : "Recibo " + number + " anulado: " + reason.trim();
        List<CreateOrderPaymentUseCase.CreatePaymentResult> reversals = active.stream()
                .map(p -> reversePaymentUseCase.execute(p.getProductionOrderId(), p.getOrderPaymentId(), note, authentication))
                .toList();
        return new ReverseReceiptResult(number, clientId, reversals);
    }

    public record ReverseReceiptResult(
            String receiptNumber,
            String clientId,
            List<CreateOrderPaymentUseCase.CreatePaymentResult> reversals
    ) {
    }
}
