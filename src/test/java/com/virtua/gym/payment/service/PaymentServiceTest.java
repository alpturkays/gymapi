package com.virtua.gym.payment.service;

import com.virtua.gym.common.exception.ConflictException;
import com.virtua.gym.invoice.entity.Invoice;
import com.virtua.gym.invoice.repository.InvoiceRepository;
import com.virtua.gym.payment.entity.Payment;
import com.virtua.gym.payment.entity.PaymentStatus;
import com.virtua.gym.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private static final Long PAYER_ID = 7L;
    private static final Long INVOICE_ID = 1L;
    private static final Long OTHER_INVOICE_ID = 2L;
    private static final long AMOUNT = 49_99L;
    private static final String IDEMPOTENCY_KEY = "key-0001";

    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);
    private final PaymentService paymentService = new PaymentService(paymentRepository, invoiceRepository);

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        invoice = Invoice.createDraft(PAYER_ID, AMOUNT, "EUR", LocalDate.now().plusDays(14));
        ReflectionTestUtils.setField(invoice, "id", INVOICE_ID);
        when(invoiceRepository.findByIdAndMemberIdForUpdate(INVOICE_ID, PAYER_ID)).thenReturn(Optional.of(invoice));
    }

    @Test
    void shouldCreatePaymentAndMarkInvoicePaid() {
        when(paymentRepository.findByPayerIdAndIdempotencyKey(PAYER_ID, IDEMPOTENCY_KEY)).thenReturn(Optional.empty());

        PaymentResult result = paymentService.payInvoice(PAYER_ID, INVOICE_ID, IDEMPOTENCY_KEY);

        assertFalse(result.replayed());
        assertEquals(AMOUNT, result.payment().getAmount());
        assertEquals(PaymentStatus.COMPLETED, result.payment().getPaymentStatus());
        assertTrue(invoice.isPaid());
        verify(paymentRepository).save(result.payment());
        verify(invoiceRepository).save(invoice);
    }

    @Test
    void shouldReturnExistingPaymentWhenKeyIsReused() {
        Payment existing = Payment.completed(INVOICE_ID, PAYER_ID, AMOUNT, "EUR", IDEMPOTENCY_KEY);
        when(paymentRepository.findByPayerIdAndIdempotencyKey(PAYER_ID, IDEMPOTENCY_KEY)).thenReturn(Optional.of(existing));

        PaymentResult result = paymentService.payInvoice(PAYER_ID, INVOICE_ID, IDEMPOTENCY_KEY);

        assertTrue(result.replayed());
        assertSame(existing, result.payment());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void shouldRejectKeyReusedForDifferentInvoice() {
        Payment paymentForOtherInvoice = Payment.completed(OTHER_INVOICE_ID, PAYER_ID, AMOUNT, "EUR", IDEMPOTENCY_KEY);
        when(paymentRepository.findByPayerIdAndIdempotencyKey(PAYER_ID, IDEMPOTENCY_KEY)).thenReturn(Optional.of(paymentForOtherInvoice));

        assertThrows(ConflictException.class, () -> paymentService.payInvoice(PAYER_ID, INVOICE_ID, IDEMPOTENCY_KEY));
        verify(paymentRepository, never()).save(any());
    }
}
