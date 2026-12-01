package com.virtua.gym.payment.controller;

import com.virtua.gym.auth.entity.Role;
import com.virtua.gym.auth.security.AuthInterceptor;
import com.virtua.gym.auth.security.AuthenticatedUser;
import com.virtua.gym.payment.dto.CreatePaymentRequest;
import com.virtua.gym.payment.dto.PaymentResponse;
import com.virtua.gym.payment.service.PaymentResult;
import com.virtua.gym.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAYED_HEADER = "Idempotent-Replayed";

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthenticatedUser currentUser,
            @RequestHeader(IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request) {

        currentUser.requireRole(Role.MEMBER);

        PaymentResult result = paymentService.payInvoice(currentUser.id(), request.invoiceId(), idempotencyKey);
        PaymentResponse body = PaymentResponse.from(result.payment());

        if (result.replayed()) {
            return ResponseEntity.ok()
                    .header(IDEMPOTENT_REPLAYED_HEADER, "true")
                    .body(body);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}
