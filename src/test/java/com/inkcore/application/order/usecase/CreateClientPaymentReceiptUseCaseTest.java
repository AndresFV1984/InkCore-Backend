package com.inkcore.application.order.usecase;

import com.inkcore.application.order.OrderSupport;
import com.inkcore.domain.order.exception.OrderBusinessRuleException;
import com.inkcore.domain.order.model.CxcDocumentConcept;
import com.inkcore.domain.order.model.CxcDocumentStatus;
import com.inkcore.domain.order.model.OrderCxcDocument;
import com.inkcore.domain.order.model.OrderPayment;
import com.inkcore.domain.order.ports.out.OrderCxcDocumentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CreateClientPaymentReceiptUseCaseTest {

    @Mock OrderSupport support;
    @Mock OrderCxcDocumentRepositoryPort cxcRepository;
    @Mock CreateOrderPaymentUseCase createPaymentUseCase;
    @Mock Authentication authentication;

    private CreateClientPaymentReceiptUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CreateClientPaymentReceiptUseCase(support, cxcRepository, createPaymentUseCase);
        when(support.companyId(authentication)).thenReturn("company-1");
        when(support.nextReceiptNumber("company-1")).thenReturn("RC-7");
        when(createPaymentUseCase.execute(any(), eq(authentication))).thenAnswer(invocation -> {
            CreateOrderPaymentUseCase.CreateOrderPaymentCommand cmd = invocation.getArgument(0);
            OrderPayment payment = new OrderPayment();
            payment.setAmount(cmd.amount());
            payment.setReceiptNumber(cmd.receiptNumber());
            return new CreateOrderPaymentUseCase.CreatePaymentResult(payment, null, null);
        });
    }

    @Test
    void execute_registersOneAbonoPerCxcWithTheSameReceipt() {
        stubCxc("cxc-a", "CXC-1", "op-1", "client-1", "100000.00", "0.00", CxcDocumentStatus.PENDIENTE);
        stubCxc("cxc-b", "CXC-2", "op-2", "client-1", "80000.00", "30000.00", CxcDocumentStatus.PARCIAL);

        var result = useCase.execute(command("130000", allocation("cxc-a", "100000"), allocation("cxc-b", "30000")),
                authentication);

        assertEquals("RC-7", result.receiptNumber());
        assertEquals(2, result.lines().size());
        ArgumentCaptor<CreateOrderPaymentUseCase.CreateOrderPaymentCommand> captor =
                ArgumentCaptor.forClass(CreateOrderPaymentUseCase.CreateOrderPaymentCommand.class);
        verify(createPaymentUseCase, times(2)).execute(captor.capture(), eq(authentication));
        List<CreateOrderPaymentUseCase.CreateOrderPaymentCommand> commands = captor.getAllValues();
        assertEquals("op-1", commands.get(0).productionOrderId());
        assertEquals("cxc-a", commands.get(0).cxcDocumentId());
        assertEquals(new BigDecimal("100000.00"), commands.get(0).amount());
        assertEquals("op-2", commands.get(1).productionOrderId());
        assertEquals("cxc-b", commands.get(1).cxcDocumentId());
        assertTrue(commands.stream().allMatch(c -> "RC-7".equals(c.receiptNumber())));
        assertTrue(commands.stream().allMatch(c -> "abono".equals(c.paymentType())));
        assertTrue(commands.stream().allMatch(c -> "entrega".equals(c.paymentConcept())));
    }

    @Test
    void execute_rejectsWhenAllocationsDoNotMatchReceivedAmount() {
        stubCxc("cxc-a", "CXC-1", "op-1", "client-1", "100000.00", "0.00", CxcDocumentStatus.PENDIENTE);

        var error = assertThrows(OrderBusinessRuleException.class,
                () -> useCase.execute(command("120000", allocation("cxc-a", "100000")), authentication));

        assertTrue(error.getMessage().contains("debe ser igual al valor recibido"));
        verify(createPaymentUseCase, never()).execute(any(), any());
    }

    @Test
    void execute_rejectsAllocationAboveCxcBalance() {
        stubCxc("cxc-a", "CXC-1", "op-1", "client-1", "100000.00", "60000.00", CxcDocumentStatus.PARCIAL);

        var error = assertThrows(OrderBusinessRuleException.class,
                () -> useCase.execute(command("50000", allocation("cxc-a", "50000")), authentication));

        assertTrue(error.getMessage().contains("supera su saldo"));
        verify(createPaymentUseCase, never()).execute(any(), any());
    }

    @Test
    void execute_rejectsCxcOfAnotherClient() {
        stubCxc("cxc-a", "CXC-1", "op-1", "client-2", "100000.00", "0.00", CxcDocumentStatus.PENDIENTE);

        var error = assertThrows(OrderBusinessRuleException.class,
                () -> useCase.execute(command("100000", allocation("cxc-a", "100000")), authentication));

        assertTrue(error.getMessage().contains("no pertenece al cliente"));
    }

    @Test
    void execute_rejectsPaidCxcAndRepeatedCxc() {
        stubCxc("cxc-a", "CXC-1", "op-1", "client-1", "100000.00", "100000.00", CxcDocumentStatus.PAGADA);

        assertThrows(OrderBusinessRuleException.class,
                () -> useCase.execute(command("100", allocation("cxc-a", "100")), authentication));
        assertThrows(OrderBusinessRuleException.class,
                () -> useCase.execute(command("200", allocation("cxc-a", "100"), allocation("cxc-a", "100")),
                        authentication));
    }

    @Test
    void execute_rejectsWithholdingAsReceiptMethod() {
        stubCxc("cxc-a", "CXC-1", "op-1", "client-1", "100000.00", "0.00", CxcDocumentStatus.PENDIENTE);

        assertThrows(OrderBusinessRuleException.class, () -> useCase.execute(
                new CreateClientPaymentReceiptUseCase.CreateReceiptCommand(
                        "client-1", new BigDecimal("100"), "retencion", null, null, null,
                        List.of(allocation("cxc-a", "100"))),
                authentication));
    }

    private void stubCxc(
            String id, String number, String opId, String clientId,
            String total, String applied, CxcDocumentStatus status
    ) {
        OrderCxcDocument doc = new OrderCxcDocument();
        doc.setCxcDocumentId(id);
        doc.setCxcNumber(number);
        doc.setProductionOrderId(opId);
        doc.setClientId(clientId);
        doc.setConcept(CxcDocumentConcept.ENTREGA);
        doc.setTotal(new BigDecimal(total));
        doc.setStatus(status);
        when(cxcRepository.findByIdForUpdate("company-1", id)).thenReturn(Optional.of(doc));
        when(cxcRepository.findById("company-1", id)).thenReturn(Optional.of(doc));
        when(cxcRepository.sumApplied("company-1", id)).thenReturn(new BigDecimal(applied));
    }

    private static CreateClientPaymentReceiptUseCase.Allocation allocation(String id, String amount) {
        return new CreateClientPaymentReceiptUseCase.Allocation(id, new BigDecimal(amount));
    }

    private static CreateClientPaymentReceiptUseCase.CreateReceiptCommand command(
            String amount, CreateClientPaymentReceiptUseCase.Allocation... allocations
    ) {
        return new CreateClientPaymentReceiptUseCase.CreateReceiptCommand(
                "client-1", new BigDecimal(amount), "transferencia", "TRF-1", null, null, List.of(allocations));
    }
}
