package com.inkcore.application.order.usecase;

import com.inkcore.domain.order.model.OrderPayment;
import com.inkcore.domain.order.model.PaymentType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListClientPaymentReceiptsUseCaseTest {

    @Test
    void summarize_groupsByReceiptNewestFirstWithStatus() {
        List<OrderPayment> payments = List.of(
                payment("p1", "RC-2", "op-1", "50000", PaymentType.ABONO, null),
                payment("p2", "RC-2", "op-2", "30000", PaymentType.ABONO, null),
                payment("p3", "RC-10", "op-1", "20000", PaymentType.ABONO, null),
                payment("p4", "RC-10", "op-1", "-20000", PaymentType.REVERSION, "p3"),
                payment("p5", "RC-3", "op-1", "10000", PaymentType.ABONO, null),
                payment("p6", "RC-3", "op-2", "15000", PaymentType.ABONO, null),
                payment("p7", "RC-3", "op-2", "-15000", PaymentType.REVERSION, "p6")
        );
        Map<String, String> ops = Map.of("op-1", "OP-4", "op-2", "OP-5");

        var result = ListClientPaymentReceiptsUseCase.summarize(payments, ops::get);

        assertEquals(List.of("RC-10", "RC-3", "RC-2"), result.stream().map(r -> r.receiptNumber()).toList());
        assertEquals("anulado", result.get(0).status());
        assertEquals("anulado_parcial", result.get(1).status());
        var rc2 = result.get(2);
        assertEquals("vigente", rc2.status());
        assertEquals(new BigDecimal("80000.00"), rc2.amount());
        assertEquals(2, rc2.cxcCount());
        assertEquals(List.of("OP-4", "OP-5"), rc2.orderNumbers());
    }

    private static OrderPayment payment(String id, String rc, String op, String amount, PaymentType type, String reversedId) {
        OrderPayment payment = new OrderPayment();
        payment.setOrderPaymentId(id);
        payment.setReceiptNumber(rc);
        payment.setProductionOrderId(op);
        payment.setAmount(new BigDecimal(amount));
        payment.setPaymentType(type);
        payment.setReversedPaymentId(reversedId);
        return payment;
    }
}
