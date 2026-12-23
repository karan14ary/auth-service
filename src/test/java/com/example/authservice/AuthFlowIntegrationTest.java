package com.example.authservice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.authservice.user.repository.UserRepository;
import com.example.authservice.refresh_token.repository.RefreshTokenRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.MSSQLServerContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class AuthFlowIntegrationTest {

    @Container
    static final MSSQLServerContainer<?> SQL_SERVER =
            new MSSQLServerContainer<>("mcr.microsoft.com/mssql/server:2022-latest").acceptLicense();

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SQL_SERVER::getJdbcUrl);
        registry.add("spring.datasource.username", SQL_SERVER::getUsername);
        registry.add("spring.datasource.password", SQL_SERVER::getPassword);
        registry.add("auth.jwt.secret-base64", () -> Base64.getEncoder().encodeToString(new byte[32]));
        registry.add("auth.jwt.issuer", () -> "auth-service-integration-test");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registersLogsInAndProtectsCurrentUserEndpoint() throws Exception {
        String request = registrationRequest("alex@example.com", "alex.student");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        String storedHash = userRepository.findByEmailOrUsername("alex@example.com", "alex@example.com")
                .orElseThrow()
                .getPassword();
        org.junit.jupiter.api.Assertions.assertNotEquals("Long!Passphrase42", storedHash);
        org.junit.jupiter.api.Assertions.assertTrue(storedHash.startsWith("$2"));

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        String login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"alex.student","password":"Long!Passphrase42"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String accessToken = objectMapper.readTree(login).get("accessToken").stringValue();

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.com"));

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesTokenAndLogoutRevokesIt() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        String email = suffix + "@example.com";
        String username = "student" + suffix.substring(0, 20);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationRequest(email, username)))
                .andExpect(status().isCreated());

        JsonNode login = objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("identifier", username, "password", "Long!Passphrase42"))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        String accessToken = login.get("accessToken").stringValue();
        String originalRefreshToken = login.get("refreshToken").stringValue();
        org.junit.jupiter.api.Assertions.assertTrue(refreshTokenRepository.findAll().stream()
                .noneMatch(token -> token.getTokenHash().equals(originalRefreshToken)));

        JsonNode refreshed = objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", originalRefreshToken))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
        String rotatedRefreshToken = refreshed.get("refreshToken").stringValue();
        org.junit.jupiter.api.Assertions.assertNotEquals(originalRefreshToken, rotatedRefreshToken);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", originalRefreshToken))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", rotatedRefreshToken))))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", rotatedRefreshToken))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginFailuresUseTheSameResponseForUnknownDisabledAndLockedAccounts() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        String disabledEmail = suffix + "@example.com";
        String disabledUsername = "disabled" + suffix.substring(0, 20);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationRequest(disabledEmail, disabledUsername)))
                .andExpect(status().isCreated());
        jdbcTemplate.update("UPDATE users SET enabled = 0 WHERE email = ?", disabledEmail);

        String disabledResponse = loginResponse(disabledUsername, "Long!Passphrase42");
        String unknownResponse = loginResponse("missing-" + suffix, "Long!Passphrase42");
        org.junit.jupiter.api.Assertions.assertEquals(
                objectMapper.readTree(unknownResponse).get("message").stringValue(),
                objectMapper.readTree(disabledResponse).get("message").stringValue());
        org.junit.jupiter.api.Assertions.assertEquals(
                objectMapper.readTree(unknownResponse).get("code").stringValue(),
                objectMapper.readTree(disabledResponse).get("code").stringValue());

        String lockedEmail = "locked-" + suffix + "@example.com";
        String lockedUsername = "locked" + suffix.substring(0, 20);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationRequest(lockedEmail, lockedUsername)))
                .andExpect(status().isCreated());
        jdbcTemplate.update("UPDATE users SET account_non_locked = 0 WHERE email = ?", lockedEmail);
        String lockedResponse = loginResponse(lockedUsername, "Long!Passphrase42");
        org.junit.jupiter.api.Assertions.assertEquals(
                objectMapper.readTree(unknownResponse).get("message").stringValue(),
                objectMapper.readTree(lockedResponse).get("message").stringValue());
    }

    private String loginResponse(String identifier, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", identifier,
                                "password", password))))
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private String registrationRequest(String email, String username) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "fullName", "Alex Student",
                "email", email,
                "username", username,
                "password", "Long!Passphrase42",
                "roles", java.util.List.of("ADMIN")));
    }
}
