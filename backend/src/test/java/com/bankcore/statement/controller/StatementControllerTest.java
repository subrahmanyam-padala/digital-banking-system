package com.bankcore.statement.controller;

import com.bankcore.identity.security.CustomUserDetailsService;
import com.bankcore.identity.security.JwtService;
import com.bankcore.identity.security.SecurityConfig;
import com.bankcore.statement.dto.TransactionDirection;
import com.bankcore.statement.dto.TransactionHistoryResponse;
import com.bankcore.statement.service.StatementService;
import com.bankcore.transfer.domain.TransferStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StatementController.class)
@Import(SecurityConfig.class)
class StatementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatementService statementService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getTransactions_owner_returnsPagedResponse() throws Exception {
        TransactionHistoryResponse item = new TransactionHistoryResponse(
                "TXN-123", TransactionDirection.OUTGOING, "****0001", "****0002",
                new BigDecimal("50.0000"), "USD", "Coffee", TransferStatus.COMPLETED, Instant.now()
        );
        when(statementService.getTransactions(eq("alice@example.com"), eq(10L), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(item)));

        mockMvc.perform(get("/api/v1/accounts/10/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].transferReference").value("TXN-123"));
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getTransactions_notOwner_returns403() throws Exception {
        when(statementService.getTransactions(eq("alice@example.com"), eq(99L), any(), any(), any(), any(), any()))
                .thenThrow(new AccessDeniedException("Forbidden"));

        mockMvc.perform(get("/api/v1/accounts/99/transactions"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void downloadCsvStatement_owner_returnsCsvAttachment() throws Exception {
        when(statementService.generateCsvStatement(eq("alice@example.com"), eq(10L), any(), any()))
                .thenReturn("TransferReference,Direction\nTXN-123,OUTGOING\n");

        mockMvc.perform(get("/api/v1/accounts/10/statements/csv")
                        .param("from", "2026-11-01T00:00:00Z")
                        .param("to", "2026-12-01T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"statement-10.csv\""))
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }
}
