package com.virtua.gym.payment.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_id", nullable = false)
    private Long invoiceId;

    @Column(name = "payer_id", nullable = false)
    private Long payerId;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "payment_status", nullable = false, length = 20)
    @Enumerated(value = EnumType.STRING)
    private PaymentStatus paymentStatus;

    @Column(name = "idempotency_key", nullable = false, length = 64, updatable = false)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    protected Payment() {

    }

    // no payment provider in this project, so the payment completes immediately.
    // with a real provider it would start as PENDING and be updated by a webhook.
    public static Payment completed(Long invoiceId, Long payerId, long amount, String currency, String idempotencyKey) {
        Payment payment = new Payment();

        payment.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId is mandatory.");
        payment.payerId = Objects.requireNonNull(payerId, "payerId is mandatory.");

        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }

        payment.amount = amount;
        payment.currency = Objects.requireNonNull(currency, "currency is mandatory.");
        payment.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey is mandatory.");
        payment.paymentStatus = PaymentStatus.COMPLETED;

        return payment;
    }

    public Long getId() {
        return id;
    }

    public Long getInvoiceId() {
        return invoiceId;
    }

    public Long getPayerId() {
        return payerId;
    }

    public long getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
