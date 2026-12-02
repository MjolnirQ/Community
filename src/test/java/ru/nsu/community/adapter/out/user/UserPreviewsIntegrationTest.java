package ru.nsu.community.adapter.out.user;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class UserPreviewsIntegrationTest {
    @Test
    void sendsUniqueIdsInOneBatchAndReadsWrappedResponse() throws Exception {
        UUID first = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        var calls = new AtomicInteger();
        var body = new AtomicReference<String>();
        var authorization = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/users/previews", exchange -> {
            calls.incrementAndGet();
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String json = """
                    {"items":[{"id":"%s","username":"reader","avatar_url":"https://example.org/avatar.png"}],
                     "not_found_ids":["%s"]}
                    """.formatted(first, missing);
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
        try {
            var config = new UserServiceConfig(new UserServiceProperties(
                    "http://127.0.0.1:" + server.getAddress().getPort()));
            var client = new UserServiceClient(config.userServiceRestClient("test-service-token"));
            assertTrue(client.getUserPreviews(Set.of()).isEmpty());
            assertEquals(0, calls.get());

            var users = client.getUserPreviews(Set.of(first, missing));
            assertEquals(1, calls.get());
            var request = new ObjectMapper().readTree(body.get()).get("user_ids");
            assertEquals(2, request.size());
            assertEquals("Bearer test-service-token", authorization.get());
            assertEquals("reader", users.get(first).username());
            assertEquals("https://example.org/avatar.png", users.get(first).avatarUrl());
            assertFalse(users.containsKey(missing));
        } finally {
            server.stop(0);
        }
    }
}
