package com.bankcore.account.controller;

import com.bankcore.account.domain.AccountStatus;
import com.bankcore.account.domain.AccountType;
import com.bankcore.account.dto.AccountResponse;
import com.bankcore.account.service.AccountService;
import com.bankcore.identity.security.CustomUserDetailsService;
import com.bankcore.identity.security.JwtService;
import com.bankcore.identity.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import(SecurityConfig.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getMyAccounts_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void createAccount_validRequest_returns201() throws Exception {
        AccountResponse response = new AccountResponse(
                1L, "****5678", AccountType.SAVINGS, "USD",
                new BigDecimal("250.0000"), AccountStatus.ACTIVE, Instant.now(), Instant.now()
        );
        when(accountService.createAccount(eq("alice@example.com"), any())).thenReturn(response);

        String body = """
                {
                  "accountType": "SAVINGS",
                  "currency": "USD",
                  "openingBalance": 250.00
                }
                """;

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedAccountNumber").value("****5678"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void createAccount_negativeOpeningBalance_returns400() throws Exception {
        String body = """
                {
                  "accountType": "SAVINGS",
                  "currency": "USD",
                  "openingBalance": -10.00
                }
                """;

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.openingBalance").exists());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getAccountById_notOwner_returns403() throws Exception {
        when(accountService.getAccountById("alice@example.com", 99L))
                .thenThrow(new AccessDeniedException("Forbidden"));

        mockMvc.perform(get("/api/v1/accounts/99"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getMyAccounts_authenticated_returnsList() throws Exception {
        AccountResponse response = new AccountResponse(
                1L, "****5678", AccountType.CURRENT, "USD",
                new BigDecimal("100.0000"), AccountStatus.ACTIVE, Instant.now(), Instant.now()
        );
        when(accountService.getMyAccounts("alice@example.com")).thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].maskedAccountNumber").value("****5678"));
    }
}
