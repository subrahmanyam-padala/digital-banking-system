package com.bankcore.transfer.controller;

import com.bankcore.identity.security.CustomUserDetailsService;
import com.bankcore.identity.security.JwtService;
import com.bankcore.identity.security.SecurityConfig;
import com.bankcore.transfer.domain.TransferStatus;
import com.bankcore.transfer.dto.TransferReceiptResponse;
import com.bankcore.transfer.exception.IdempotencyConflictException;
import com.bankcore.transfer.service.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransferController.class)
@Import(SecurityConfig.class)
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferService transferService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void createTransfer_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/transfers")
                        .header("Idempotency-Key", "k1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void createTransfer_validRequest_returns201() throws Exception {
        TransferReceiptResponse receipt = new TransferReceiptResponse(
                "TXN-1234567890AB", "****0001", "****0002", "Bob Savings",
                new BigDecimal("100.0000"), "USD", "Rent", TransferStatus.COMPLETED, Instant.now()
        );
        when(transferService.executeTransfer(eq("alice@example.com"), eq("k1"), any())).thenReturn(receipt);

        String body = """
                {
                  "sourceAccountId": 10,
                  "beneficiaryId": 100,
                  "amount": 100.00,
                  "currency": "USD",
                  "description": "Rent"
                }
                """;

        mockMvc.perform(post("/api/v1/transfers")
                        .header("Idempotency-Key", "k1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transferReference").value("TXN-1234567890AB"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void createTransfer_idempotencyConflict_returns409() throws Exception {
        when(transferService.executeTransfer(eq("alice@example.com"), eq("k-dup"), any()))
                .thenThrow(new IdempotencyConflictException("Conflict"));

        String body = """
                {
                  "sourceAccountId": 10,
                  "beneficiaryId": 100,
                  "amount": 100.00,
                  "currency": "USD",
                  "description": "Rent"
                }
                """;

        mockMvc.perform(post("/api/v1/transfers")
                        .header("Idempotency-Key", "k-dup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void createTransfer_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/transfers")
                        .header("Idempotency-Key", "k-bad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest());
    }
}
