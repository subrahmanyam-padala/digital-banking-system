package com.bankcore.customer.controller;

import com.bankcore.customer.dto.CustomerProfileResponse;
import com.bankcore.customer.service.CustomerProfileService;
import com.bankcore.identity.security.CustomUserDetailsService;
import com.bankcore.identity.security.JwtService;
import com.bankcore.identity.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerProfileController.class)
@Import(SecurityConfig.class)
class CustomerProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerProfileService customerProfileService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getMyProfile_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/customers/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getMyProfile_authenticated_returnsOwnProfile() throws Exception {
        CustomerProfileResponse response = new CustomerProfileResponse(
                1L, 10L, "alice@example.com", "Alice", "+14155552671",
                null, null, null, null, null, Instant.now(), Instant.now()
        );
        when(customerProfileService.getMyProfile("alice@example.com")).thenReturn(response);

        mockMvc.perform(get("/api/v1/customers/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.fullName").value("Alice"));
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void updateMyProfile_invalidPhone_returns400() throws Exception {
        String invalidJson = """
                {
                  "fullName": "Alice",
                  "phone": "invalid-phone"
                }
                """;

        mockMvc.perform(put("/api/v1/customers/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phone").exists());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void updateMyProfile_validRequest_returns200() throws Exception {
        CustomerProfileResponse response = new CustomerProfileResponse(
                1L, 10L, "alice@example.com", "Alice Johnson", "+14155559999",
                "123 Market St", "San Francisco", "CA", "94105", "USA",
                Instant.now(), Instant.now()
        );
        when(customerProfileService.updateMyProfile(eq("alice@example.com"), any())).thenReturn(response);

        String validJson = """
                {
                  "fullName": "Alice Johnson",
                  "phone": "+14155559999",
                  "address": "123 Market St",
                  "city": "San Francisco",
                  "state": "CA",
                  "postalCode": "94105",
                  "country": "USA"
                }
                """;

        mockMvc.perform(put("/api/v1/customers/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alice Johnson"))
                .andExpect(jsonPath("$.city").value("San Francisco"));
    }
}
