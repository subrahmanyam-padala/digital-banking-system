package com.bankcore.beneficiary.controller;

import com.bankcore.beneficiary.domain.BeneficiaryStatus;
import com.bankcore.beneficiary.dto.BeneficiaryResponse;
import com.bankcore.beneficiary.service.BeneficiaryService;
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

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BeneficiaryController.class)
@Import(SecurityConfig.class)
class BeneficiaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BeneficiaryService beneficiaryService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getMyBeneficiaries_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/beneficiaries"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void addBeneficiary_validRequest_returns201() throws Exception {
        BeneficiaryResponse response = new BeneficiaryResponse(
                1L, "Bob Savings", "****7890", "USD",
                BeneficiaryStatus.ACTIVE, Instant.now(), Instant.now()
        );
        when(beneficiaryService.addBeneficiary(eq("alice@example.com"), any())).thenReturn(response);

        String body = """
                {
                  "destinationAccountNumber": "BC1234567890",
                  "nickname": "Bob Savings"
                }
                """;

        mockMvc.perform(post("/api/v1/beneficiaries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedDestinationAccountNumber").value("****7890"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getMyBeneficiaries_authenticated_returnsList() throws Exception {
        BeneficiaryResponse response = new BeneficiaryResponse(
                1L, "Bob Savings", "****7890", "USD",
                BeneficiaryStatus.ACTIVE, Instant.now(), Instant.now()
        );
        when(beneficiaryService.getMyBeneficiaries("alice@example.com")).thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/beneficiaries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nickname").value("Bob Savings"));
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getBeneficiaryById_notOwner_returns403() throws Exception {
        when(beneficiaryService.getBeneficiaryById("alice@example.com", 99L))
                .thenThrow(new AccessDeniedException("Forbidden"));

        mockMvc.perform(get("/api/v1/beneficiaries/99"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void deactivateBeneficiary_owner_returns204() throws Exception {
        doNothing().when(beneficiaryService).deactivateBeneficiary("alice@example.com", 1L);

        mockMvc.perform(delete("/api/v1/beneficiaries/1"))
                .andExpect(status().isNoContent());
    }
}
