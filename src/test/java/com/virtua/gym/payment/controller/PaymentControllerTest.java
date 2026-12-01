package com.virtua.gym.payment.controller;

import com.virtua.gym.auth.entity.Role;
import com.virtua.gym.auth.entity.User;
import com.virtua.gym.auth.security.JwtService;
import com.virtua.gym.payment.entity.Payment;
import com.virtua.gym.payment.service.PaymentResult;
import com.virtua.gym.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// web layer only: auth interceptor, controller and error handler. PaymentService is mocked.
@WebMvcTest(PaymentController.class)
@Import(JwtService.class)
@TestPropertySource(properties = {
        "security.jwt.secret=dGVzdC1zZWNyZXQtdGhhdC1pcy1sb25nLWVub3VnaC0zMmI=",
        "security.jwt.expiration=15m"
})
class PaymentControllerTest {

    private static final String BODY = "{\"invoiceId\": 1}";
    private static final String IDEMPOTENCY_KEY = "key-0001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void shouldReturn401WithoutToken() throws Exception {
        mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", IDEMPOTENCY_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Missing access token."));
    }

    @Test
    void shouldReturn403ForAdmin() throws Exception {
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + tokenFor(3L, Role.ADMIN))
                        .header("Idempotency-Key", IDEMPOTENCY_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());

        verify(paymentService, never()).payInvoice(anyLong(), anyLong(), any());
    }

    @Test
    void shouldReturn200WithReplayHeaderForRepeatedRequest() throws Exception {
        Payment existing = Payment.completed(1L, 1L, 49_99L, "EUR", IDEMPOTENCY_KEY);
        when(paymentService.payInvoice(1L, 1L, IDEMPOTENCY_KEY)).thenReturn(new PaymentResult(existing, true));

        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + tokenFor(1L, Role.MEMBER))
                        .header("Idempotency-Key", IDEMPOTENCY_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.amount").value(49_99));
    }

    private String tokenFor(Long userId, Role role) {
        User user = User.create("user@example.com", "hash", role);
        ReflectionTestUtils.setField(user, "id", userId);
        return jwtService.generateToken(user);
    }
}
