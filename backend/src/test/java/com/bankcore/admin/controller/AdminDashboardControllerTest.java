package com.bankcore.admin.controller;

import com.bankcore.admin.dto.AdminDashboardResponse;
import com.bankcore.admin.service.RiskService;
import com.bankcore.identity.security.CustomUserDetailsService;
import com.bankcore.identity.security.JwtService;
import com.bankcore.identity.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminDashboardController.class)
@Import(SecurityConfig.class)
class AdminDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiskService riskService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getDashboard_customerRole_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void getDashboard_adminRole_returns200() throws Exception {
        AdminDashboardResponse response = new AdminDashboardResponse(
                10L, new BigDecimal("50000.0000"), 25L, new BigDecimal("12000.0000"),
                Map.of("COMPLETED", 25L, "PENDING", 0L, "FAILED", 0L), 2L
        );
        when(riskService.getDashboardMetrics("admin@example.com")).thenReturn(response);

        mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAccounts").value(10))
                .andExpect(jsonPath("$.openRiskFlags").value(2));
    }
}
