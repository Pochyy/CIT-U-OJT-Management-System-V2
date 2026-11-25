package com.citu.ojt.integration;

import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.seed.enabled=false",
                "app.jwt.secret=integration-test-secret-that-is-long-enough-for-hs512-signing-and-verification-123456",
                "app.storage.provider=local",
                "app.storage.local-root=target/it-uploads",
                "spring.jpa.hibernate.ddl-auto=validate"
        }
)
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> MYSQL.getJdbcUrl() + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JsonMapper jsonMapper;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void seedAccount() {
        if (userRepository.findByEmailIgnoreCase("it-coordinator@citu.edu").isEmpty()) {
            User user = new User();
            user.setEmail("it-coordinator@citu.edu");
            user.setPasswordHash(passwordEncoder.encode("Password123!"));
            user.setRole(Role.COORDINATOR);
            user.setStatus(UserStatus.ACTIVE);
            user.setFirstName("Integration");
            user.setLastName("Coordinator");
            userRepository.save(user);
        }
    }

    @Test
    void loginRefreshRotationAndReuseDetection() throws Exception {
        HttpResponse<String> login = post("/api/v1/auth/login", """
                {"login":"it-coordinator@citu.edu","password":"Password123!"}
                """, null);

        assertThat(login.statusCode()).isEqualTo(200);
        String accessToken = jsonMapper.readTree(login.body()).get("accessToken").asText();
        String refreshCookie = login.headers().firstValue("set-cookie")
                .map(value -> value.split(";", 2)[0])
                .orElseThrow();

        HttpResponse<String> me = get("/api/v1/auth/me", accessToken);
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(jsonMapper.readTree(me.body()).get("role").asText()).isEqualTo("COORDINATOR");

        HttpResponse<String> refreshed = post("/api/v1/auth/refresh", "", refreshCookie);
        assertThat(refreshed.statusCode()).isEqualTo(200);
        String newCookie = refreshed.headers().firstValue("set-cookie")
                .map(value -> value.split(";", 2)[0])
                .orElseThrow();
        assertThat(newCookie).isNotEqualTo(refreshCookie);

        HttpResponse<String> reused = post("/api/v1/auth/refresh", "", refreshCookie);
        assertThat(reused.statusCode()).isEqualTo(401);

        HttpResponse<String> revokedFamily = post("/api/v1/auth/refresh", "", newCookie);
        assertThat(revokedFamily.statusCode()).isEqualTo(401);
    }

    @Test
    void profileAndSessionManagement() throws Exception {
        HttpResponse<String> login = post("/api/v1/auth/login", """
                {"login":"it-coordinator@citu.edu","password":"Password123!"}
                """, null);
        assertThat(login.statusCode()).isEqualTo(200);
        String accessToken = jsonMapper.readTree(login.body()).get("accessToken").asText();
        String refreshCookie = login.headers().firstValue("set-cookie")
                .map(value -> value.split(";", 2)[0])
                .orElseThrow();

        HttpResponse<String> profile = get("/api/v1/profile", accessToken);
        assertThat(profile.statusCode()).isEqualTo(200);
        assertThat(jsonMapper.readTree(profile.body()).get("role").asText()).isEqualTo("COORDINATOR");

        HttpResponse<String> updated = put("/api/v1/profile", """
                {"firstName":"Integration","lastName":"Lead"}
                """, accessToken);
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(jsonMapper.readTree(updated.body()).get("lastName").asText()).isEqualTo("Lead");

        HttpResponse<String> sessions = getWithCookie("/api/v1/auth/sessions", accessToken, refreshCookie);
        assertThat(sessions.statusCode()).isEqualTo(200);
        assertThat(sessions.body()).contains("\"current\":true");

        HttpResponse<String> revokedOthers = postWithAuth(
                "/api/v1/auth/sessions/revoke-others", "", accessToken, refreshCookie);
        assertThat(revokedOthers.statusCode()).isEqualTo(204);

        HttpResponse<String> revokedAll = postWithAuth(
                "/api/v1/auth/sessions/revoke-all", "", accessToken, refreshCookie);
        assertThat(revokedAll.statusCode()).isEqualTo(204);

        HttpResponse<String> afterRevoke = post("/api/v1/auth/refresh", "", refreshCookie);
        assertThat(afterRevoke.statusCode()).isEqualTo(401);
    }

    @Test
    void profileRequiresAuthentication() throws Exception {
        HttpResponse<String> response = get("/api/v1/profile", "");
        assertThat(response.statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> post(String path, String body, String cookie) throws Exception {
        return postWithAuth(path, body, null, cookie);
    }

    private HttpResponse<String> postWithAuth(String path, String body, String accessToken, String cookie)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (accessToken != null && !accessToken.isBlank()) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String path, String body, String accessToken) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + accessToken)
                .PUT(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String accessToken) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (accessToken != null && !accessToken.isBlank()) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        return http.send(builder.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getWithCookie(String path, String accessToken, String cookie) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Cookie", cookie)
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
