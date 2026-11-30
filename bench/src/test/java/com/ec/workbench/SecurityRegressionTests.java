package com.ec.workbench;

import com.ec.workbench.module.product.service.ProductService;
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

@SpringBootTest(properties = {
        "spring.datasource.password=unused-test-password",
        "jwt.secret=test-only-signing-key-at-least-32-bytes-long"
})
@AutoConfigureMockMvc
class SecurityRegressionTests {
    @Autowired MockMvc mvc;
    @MockBean ProductService productService;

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
}
