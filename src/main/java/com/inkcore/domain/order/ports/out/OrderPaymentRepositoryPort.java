package com.inkcore.domain.order.ports.out;

import com.inkcore.domain.order.model.OrderPayment;

import java.util.List;
import java.util.Optional;

public interface OrderPaymentRepositoryPort {

    OrderPayment save(OrderPayment payment);

    Optional<OrderPayment> findById(String companyId, String orderPaymentId);

    Optional<OrderPayment> findByIdForUpdate(String companyId, String orderPaymentId);

    List<OrderPayment> findByProductionOrderId(String companyId, String productionOrderId);

    boolean existsReversionFor(String companyId, String reversedPaymentId);

    long allocateNextPaymentSequence(String companyId);

    /** Consecutivo RC-{n} por compañía (recibo de caja de cliente). */
    long allocateNextReceiptSequence(String companyId);

    /** Liquidaciones (incluidas reversiones) de un recibo de caja RC-{n}. */
    List<OrderPayment> findByReceiptNumber(String companyId, String receiptNumber);

    /** Liquidaciones (incluidas reversiones) de todos los recibos de caja RC del cliente. */
    List<OrderPayment> findReceiptPaymentsByClientId(String companyId, String clientId);
}
