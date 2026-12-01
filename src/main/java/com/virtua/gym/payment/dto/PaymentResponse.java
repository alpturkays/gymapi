package com.virtua.gym.payment.dto;

import com.virtua.gym.payment.entity.Payment;
import com.virtua.gym.payment.entity.PaymentStatus;

import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long invoiceId,
        long amount,
        String currency,
        PaymentStatus status,
        Instant createdAt
) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getInvoiceId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentStatus(),
                payment.getCreatedAt()
        );
    }
}
