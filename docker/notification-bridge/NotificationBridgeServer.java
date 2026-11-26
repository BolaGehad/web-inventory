import com.apex.inventory.notification.handler.NotificationApiHandler;
import com.apex.inventory.notification.handler.StockAlertEventHandler;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

public class NotificationBridgeServer {
    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();

    public static void main(String[] args) throws Exception {
        NotificationApiHandler apiHandler = new NotificationApiHandler();
        StockAlertEventHandler eventHandler = new StockAlertEventHandler();

        int port = Integer.parseInt(System.getenv().getOrDefault("NOTIFICATION_PORT", "3000"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.setExecutor(Executors.newFixedThreadPool(4));

        server.createContext("/api/notifications", exchange -> handleApi(exchange, apiHandler));
        server.createContext("/2015-03-31/functions/", exchange -> handleLambdaInvoke(exchange, eventHandler));

        server.start();
        System.out.println("NotificationBridgeServer listening on 0.0.0.0:" + port);
    }

    private static void handleApi(HttpExchange exchange, NotificationApiHandler handler) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            String auth = exchange.getRequestHeaders().getFirst("Authorization");

            Map<String, Object> claims = extractJwtClaims(auth);
            Map<String, Object> event = new HashMap<>();
            event.put("rawPath", path);
            event.put("queryStringParameters", parseQuery(query));

            Map<String, Object> http = Map.of("method", method, "path", path);
            Map<String, Object> authorizer = claims == null ? Map.of() : Map.of("jwt", Map.of("claims", claims));
            event.put("requestContext", Map.of("http", http, "authorizer", authorizer));

            Map<String, Object> result = handler.handleRequest(event, null);
            int status = ((Number) result.getOrDefault("statusCode", 500)).intValue();
            String body = String.valueOf(result.getOrDefault("body", "{}"));
            sendJson(exchange, status, body);
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, "{\"message\":\"Notification bridge error\"}");
        }
    }

    private static void handleLambdaInvoke(HttpExchange exchange, StockAlertEventHandler handler) throws IOException {
        try {
            byte[] reqBytes = exchange.getRequestBody().readAllBytes();
            Map<String, Object> payload = JSON.readValue(reqBytes, new TypeReference<>() {});
            Map<String, Object> result = handler.handleRequest(payload, null);
            sendJson(exchange, 202, JSON.writeValueAsString(result));
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, "{\"message\":\"Lambda invoke failed\"}");
        }
    }

    private static Map<String, Object> extractJwtClaims(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring(7).trim();
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            return JSON.readValue(decoded, new TypeReference<>() {});
        } catch (Exception e) {
            return null;
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return map;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
