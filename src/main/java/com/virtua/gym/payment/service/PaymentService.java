package com.virtua.gym.payment.service;

import com.virtua.gym.common.exception.ConflictException;
import com.virtua.gym.common.exception.NotFoundException;
import com.virtua.gym.invoice.entity.Invoice;
import com.virtua.gym.invoice.repository.InvoiceRepository;
import com.virtua.gym.payment.entity.Payment;
import com.virtua.gym.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;

    public PaymentService(PaymentRepository paymentRepository, InvoiceRepository invoiceRepository) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional
    public PaymentResult payInvoice(Long payerId, Long invoiceId, String idempotencyKey) {
        // row lock until commit, concurrent retries of the same request wait here.

        Invoice invoice = invoiceRepository.findByIdAndMemberIdForUpdate(invoiceId, payerId)
                .orElseThrow(() -> new NotFoundException("Invoice not found."));

        // key already used: return the stored payment instead of paying again
        Optional<Payment> existing = paymentRepository.findByPayerIdAndIdempotencyKey(payerId, idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), invoiceId);
        }

        if (invoice.isPaid()) {
            throw new ConflictException("Invoice is already paid.");
        }

        // amount comes from the invoice, not from the client
        Payment payment = Payment.completed(invoice.getId(), payerId, invoice.getAmount(), invoice.getCurrency(), idempotencyKey);
        paymentRepository.save(payment);

        invoice.markPaid(Instant.now());
        invoiceRepository.save(invoice);

        log.info("Payment {} completed for invoiceId={} payerId={}", payment.getId(), invoiceId, payerId);
        return new PaymentResult(payment, false);
    }

    private PaymentResult replay(Payment existing, Long requestedInvoiceId) {
        if (!existing.getInvoiceId().equals(requestedInvoiceId)) {
            throw new ConflictException("Idempotency-Key was already used for a different request.");
        }

        log.info("Idempotent replay of payment {} for invoiceId={}", existing.getId(), requestedInvoiceId);
        return new PaymentResult(existing, true);
    }
}
