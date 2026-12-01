package com.bankcore.audit.controller;

import com.bankcore.audit.domain.AuditLog;
import com.bankcore.audit.domain.AuditOutcome;
import com.bankcore.audit.service.AuditService;
import com.bankcore.identity.security.CustomUserDetailsService;
import com.bankcore.identity.security.JwtService;
import com.bankcore.identity.security.SecurityConfig;
import com.bankcore.ledger.service.LedgerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminAuditController.class)
@Import(SecurityConfig.class)
class AdminAuditControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditService auditService;

    @MockitoBean
    private LedgerService ledgerService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getAuditLogs_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/admin/audit-logs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = "CUSTOMER")
    void getAuditLogs_customerRole_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/audit-logs"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void getAuditLogs_adminRole_returns200() throws Exception {
        AuditLog log = new AuditLog("alice@example.com", "CREATE_ACCOUNT", "Account", "1", AuditOutcome.SUCCESS, "corr-1");
        when(auditService.getRecentLogs()).thenReturn(List.of(log));

        mockMvc.perform(get("/api/v1/admin/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("CREATE_ACCOUNT"));
    }
}
