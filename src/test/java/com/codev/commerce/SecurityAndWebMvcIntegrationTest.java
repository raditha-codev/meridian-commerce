package com.codev.commerce;

import com.codev.commerce.security.CustomUserDetailsService;
import com.codev.commerce.security.Role;
import com.codev.commerce.security.dto.LoginRequest;
import com.codev.commerce.security.dto.RegisterRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAndWebMvcIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Test
    void registersNewCustomerAndReturnsJwtToken() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice_buyer");
        req.setEmail("alice@example.com");
        req.setPassword("SecretPass123!");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("alice_buyer"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void loginsWithValidCredentialsAndRejectsInvalidPassword() throws Exception {
        userDetailsService.registerAccount("bob_buyer", "bob@example.com", "CorrectPass1!", Role.CUSTOMER);

        LoginRequest ok = new LoginRequest();
        ok.setUsername("bob_buyer");
        ok.setPassword("CorrectPass1!");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ok)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        LoginRequest bad = new LoginRequest();
        bad.setUsername("bob_buyer");
        bad.setPassword("WrongPass99!");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bearerJwtAuthenticatesMeEndpoint() throws Exception {
        String token = registerAndGetToken("carol_buyer", "carol@example.com", "CarolPass123!");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("carol_buyer"))
                .andExpect(jsonPath("$.email").value("carol@example.com"));
    }

    @Test
    void changePasswordRehashesAndAllowsLoginWithNewPassword() throws Exception {
        userDetailsService.registerAccount("dave_buyer", "dave@example.com", "OldPass123!", Role.CUSTOMER);
        userDetailsService.changePassword("dave_buyer", "OldPass123!", "NewPass456!");

        LoginRequest login = new LoginRequest();
        login.setUsername("dave_buyer");
        login.setPassword("NewPass456!");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void publicCatalogEndpointReturnsCorrelationHeaderWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-Id"));
    }

    @Test
    void invalidPaginationBoundsReturnBadRequest() throws Exception {
        mockMvc.perform(get("/api/products/page")
                        .param("page", "-1")
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Constraint violation"));
    }

    @Test
    void customerRoleIsForbiddenFromCreatingProducts() throws Exception {
        String customerToken = registerAndGetToken("eve_buyer", "eve@example.com", "EvePass123!");

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SEC-1\",\"name\":\"Blocked\",\"basePrice\":10.00}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminRoleCanAccessAdminRevenueReportWhileCustomerCannot() throws Exception {
        String customerToken = registerAndGetToken("frank_buyer", "frank@example.com", "FrankPass123!");

        mockMvc.perform(get("/api/admin/reports/revenue")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        userDetailsService.registerAccount("sec_admin", "sec_admin@meridian.local", "AdminPass123!", Role.ADMIN);
        LoginRequest adminLogin = new LoginRequest();
        adminLogin.setUsername("sec_admin");
        adminLogin.setPassword("AdminPass123!");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminLogin)))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/reports/revenue")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrders").exists());
    }

    @Test
    void validationErrorsReturnStructuredBadRequestApiError() throws Exception {
        RegisterRequest invalid = new RegisterRequest();
        invalid.setUsername("");
        invalid.setEmail("not-an-email");
        invalid.setPassword("short");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details").isNotEmpty());
    }

    @Test
    void springfoxSwaggerApiDocsEndpointIsAvailable() throws Exception {
        MvcResult result = mockMvc.perform(get("/v2/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(root.get("info").get("title").asText()).contains("Meridian Commerce");
    }

    private String registerAndGetToken(String username, String email, String password) throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername(username);
        req.setEmail(email);
        req.setPassword(password);
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
