package ru.nsu.community.adapter.in.security;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import ru.nsu.community.adapter.out.user.UserServiceClient;
import ru.nsu.community.adapter.out.user.UserServiceConfig;
import ru.nsu.community.adapter.out.user.UserServiceProperties;
import tools.jackson.databind.ObjectMapper;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthenticationFilterIntegrationTest {
    private HttpServer server;

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        if (server != null) server.stop(0);
    }

    @Test
    void introspectsTokenUsingServiceCredentials() throws Exception {
        UUID expectedUserId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/auth/introspect", exchange -> {
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            boolean validService = "Bearer test-service-token".equals(auth);
            boolean validUser = body.equals("{\"access_token\":\"valid-user-token\"}");
            String json = validUser ? "{\"active\":true,\"user_id\":\"" + expectedUserId + "\"}" : "{\"active\":false}";
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(validService ? 200 : 403, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();

        var config = new UserServiceConfig(new UserServiceProperties("http://127.0.0.1:" + server.getAddress().getPort()));
        var client = new UserServiceClient(config.userServiceRestClient("test-service-token"));
        var writer = new SecurityErrorWriter(new ObjectMapper());
        var filter = new JwtAuthenticationFilter(client, writer);

        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-user-token");
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertEquals(expectedUserId, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        assertNotNull(chain.getRequest());

        SecurityContextHolder.clearContext();
        var invalidRequest = new MockHttpServletRequest();
        invalidRequest.addHeader("Authorization", "Bearer invalid-user-token");
        var invalidResponse = new MockHttpServletResponse();
        var invalidChain = new MockFilterChain();
        filter.doFilter(invalidRequest, invalidResponse, invalidChain);
        assertEquals(HttpStatus.UNAUTHORIZED.value(), invalidResponse.getStatus());
        assertNull(invalidChain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
