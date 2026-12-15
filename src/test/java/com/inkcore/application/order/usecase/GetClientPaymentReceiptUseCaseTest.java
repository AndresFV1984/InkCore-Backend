package com.inkcore.application.order.usecase;

import com.inkcore.domain.order.model.OrderPayment;
import com.inkcore.domain.order.model.OrderPaymentApplication;
import com.inkcore.domain.order.model.PaymentApplicationStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GetClientPaymentReceiptUseCaseTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 10, 9, 0);

    @Test
    void balanceBefore_ignoresLaterPaymentsAndCountsEarlierOnes() {
        OrderPayment receiptPayment = payment("pay-rc");
        List<OrderPaymentApplication> apps = List.of(
                app("pay-old", "30000", T0, PaymentApplicationStatus.ACTIVO),
                app("pay-rc", "50000", T0.plusHours(1), PaymentApplicationStatus.ACTIVO),
                app("pay-later", "20000", T0.plusHours(2), PaymentApplicationStatus.ACTIVO)
        );

        BigDecimal before = GetClientPaymentReceiptUseCase.balanceBefore(
                new BigDecimal("100000"), apps, receiptPayment, Map.of());

        assertEquals(new BigDecimal("70000.00"), before);
    }

    @Test
    void balanceBefore_countsPaymentReversedAfterTheReceiptButNotOneReversedBefore() {
        OrderPayment receiptPayment = payment("pay-rc");
        List<OrderPaymentApplication> apps = List.of(
                app("pay-reversed-before", "10000", T0, PaymentApplicationStatus.REVERSADO),
                app("pay-reversed-after", "25000", T0.plusMinutes(10), PaymentApplicationStatus.REVERSADO),
                app("pay-rc", "40000", T0.plusHours(1), PaymentApplicationStatus.REVERSADO)
        );
        Map<String, LocalDateTime> reversals = Map.of(
                "pay-reversed-before", T0.plusMinutes(30),
                "pay-reversed-after", T0.plusHours(3),
                "pay-rc", T0.plusHours(4)
        );

        BigDecimal before = GetClientPaymentReceiptUseCase.balanceBefore(
                new BigDecimal("100000"), apps, receiptPayment, reversals);

        assertEquals(new BigDecimal("75000.00"), before);
    }

    @Test
    void stripReceiptPrefix_returnsOnlyUserNotes() {
        assertEquals("Pago noviembre", GetClientPaymentReceiptUseCase.stripReceiptPrefix("RC-4 · Pago noviembre", "RC-4"));
        assertNull(GetClientPaymentReceiptUseCase.stripReceiptPrefix("Recibo RC-4", "RC-4"));
        assertNull(GetClientPaymentReceiptUseCase.stripReceiptPrefix(null, "RC-4"));
    }

    private static OrderPayment payment(String id) {
        OrderPayment payment = new OrderPayment();
        payment.setOrderPaymentId(id);
        return payment;
    }

    private static OrderPaymentApplication app(String paymentId, String amount, LocalDateTime at, PaymentApplicationStatus status) {
        OrderPaymentApplication app = new OrderPaymentApplication();
        app.setPaymentId(paymentId);
        app.setCxcDocumentId("cxc-1");
        app.setAmount(new BigDecimal(amount));
        app.setCreatedAt(at);
        app.setAppliedAt(at);
        app.setStatus(status);
        return app;
    }
}
