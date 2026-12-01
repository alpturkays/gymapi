package com.virtua.gym.payment.service;

import com.virtua.gym.payment.entity.Payment;

public record PaymentResult(Payment payment, boolean replayed) {
}
