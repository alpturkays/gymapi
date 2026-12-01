package com.virtua.gym.payment.repository;

import com.virtua.gym.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPayerIdAndIdempotencyKey(Long payerId, String idempotencyKey);
}
