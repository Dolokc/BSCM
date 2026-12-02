package org.example.util;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.example.config.AiProperties;
import org.example.dto.NearbyShop;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiQueryUtilTest {
    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsOpenAiCompatibleRequestAndReturnsAnswer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            assertEquals("Bearer test-key", exchange.getRequestHeaders().getFirst("Authorization"));
            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(requestBody.contains("qwen-plus"));
            assertTrue(requestBody.contains("附近有什么咖啡店"));
            respond(exchange, 200, "{\"choices\":[{\"message\":{\"content\":\"可以查看附近饮品列表。\"}}]}");
        });
        server.start();

        AiProperties properties = propertiesForServer();
        AiQueryUtil util = new AiQueryUtil(properties);

        assertEquals("可以查看附近饮品列表。", util.query("附近有什么咖啡店"));
    }

    @Test
    void rejectsMissingApiKeyBeforeSendingRequest() {
        AiProperties properties = new AiProperties();
        properties.setApiKey(" ");
        AiQueryUtil util = new AiQueryUtil(properties);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> util.query("推荐美食")
        );

        assertTrue(exception.getMessage().contains("AI_API_KEY"));
    }

    @Test
    void rejectsEmptyProviderResponse() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", exchange -> respond(exchange, 200, "{\"choices\":[]}"));
        server.start();

        AiQueryUtil util = new AiQueryUtil(propertiesForServer());

        assertThrows(IllegalStateException.class, () -> util.query("推荐美食"));
    }

    @Test
    void includesNearbyShopContextInUserPrompt() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(requestBody.contains("测试咖啡馆"));
            assertTrue(requestBody.contains("大学城中路 10 号"));
            assertTrue(requestBody.contains("距离=280米"));
            respond(exchange, 200, "{\"choices\":[{\"message\":{\"content\":\"测试咖啡馆距离较近。\"}}]}");
        });
        server.start();

        NearbyShop shop = new NearbyShop(
                "amap-1", "测试咖啡馆", "咖啡厅", "咖啡", "050500",
                "大学城中路 10 号", "重庆市", "重庆市", "沙坪坝区",
                "106.3", "29.6", 280, "123456", "大学城", null, null
        );

        assertEquals("测试咖啡馆距离较近。", new AiQueryUtil(propertiesForServer())
                .query("推荐附近咖啡店", List.of(shop)));
    }

    private AiProperties propertiesForServer() {
        AiProperties properties = new AiProperties();
        properties.setBaseUrl("http://localhost:" + server.getAddress().getPort() + "/v1/");
        properties.setApiKey("test-key");
        properties.setModel("qwen-plus");
        return properties;
    }

    private void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json;charset=UTF-8");
        exchange.sendResponseHeaders(status, response.length);
        exchange.getResponseBody().write(response);
        exchange.close();
    }
}
