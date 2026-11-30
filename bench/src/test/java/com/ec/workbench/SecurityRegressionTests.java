package com.ec.workbench;

import com.ec.workbench.module.product.service.ProductService;
import com.ec.workbench.module.inventory.service.InventoryService;
import com.ec.workbench.module.auth.service.AuthService;
import com.ec.workbench.module.auth.vo.LoginVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.password=unused-test-password",
        "jwt.secret=test-only-signing-key-at-least-32-bytes-long"
})
@AutoConfigureMockMvc
class SecurityRegressionTests {
    @Autowired MockMvc mvc;
    @MockBean ProductService productService;
    @MockBean InventoryService inventoryService;
    @MockBean AuthService authService;

    @Test
    void anonymousAiCallsRequireLogin() throws Exception {
        mvc.perform(post("/api/ai/assistant/ask").contentType("application/json")
                .content("{\"question\":\"test\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "order:list")
    void unrelatedPermissionCannotReadOrModifyProducts() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/products/1")).andExpect(status().isForbidden());
        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser(authorities = "product:list")
    void authorizedProductQueryReachesService() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "product:list")
    void legacyProductPermissionAllowsReadButCannotCreate() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isOk());
        mvc.perform(post("/api/products").contentType("application/json")
                .content("{\"productNo\":\"P-1\",\"categoryId\":1,\"productName\":\"Test\",\"salePrice\":1,\"stockQuantity\":0,\"stockWarnThreshold\":10}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "inventory:record:list")
    void legacyInventoryPermissionCannotAdjustStock() throws Exception {
        mvc.perform(post("/api/inventory/records").contentType("application/json")
                .content("{\"productId\":1,\"bizType\":1,\"bizNo\":\"ORDER-1\",\"changeQty\":1}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(inventoryService);
    }

    @Test
    void refreshCredentialIsHttpOnlyCookieAndAbsentFromJson() throws Exception {
        LoginVO login = new LoginVO();
        login.setToken("short-lived-access");
        login.setRefreshToken("opaque-refresh-secret");
        login.setTokenType("Bearer");
        login.setExpiresIn(900L);
        when(authService.login(any())).thenReturn(login);
        when(authService.refreshTokenLifetimeSeconds()).thenReturn(2_592_000L);

        var response = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("{\"username\":\"operator\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        assertTrue(response.getHeader("Set-Cookie").contains("HttpOnly"));
        assertTrue(response.getHeader("Set-Cookie").contains("SameSite=Strict"));
        assertFalse(response.getContentAsString().contains("opaque-refresh-secret"));
        assertTrue(response.getContentAsString().contains("short-lived-access"));
    }
}
