
package com.backend;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GAProxyHandlerTest {

    private HttpServer gaService;
    private HttpServer gateway;
    private HttpClient client;
    private String baseUrl;

    private final AtomicReference<String> receivedUri =
            new AtomicReference<>();

    private final AtomicReference<String> receivedBody =
            new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {

        // Temporary replacement for the real GA service
        gaService = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        gaService.createContext("/ga/", exchange -> {

            receivedUri.set(exchange.getRequestURI().toString());

            receivedBody.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            ));

            String path = exchange.getRequestURI().getPath();

            String response = path.equals("/ga/start")
                    ? "GA initialised"
                    : "[[[255,0,0]]]";

            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(200, bytes.length);

            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });

        gaService.start();

        // Temporary backend gateway
        gateway = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        String serviceUrl = "http://127.0.0.1:"
                + gaService.getAddress().getPort();

        BackendApplication.GAProxyHandler handler =
                new BackendApplication.GAProxyHandler(serviceUrl);

        gateway.createContext("/ga/start", handler);
        gateway.createContext("/ga/step", handler);
        gateway.createContext("/ga/best", handler);
        gateway.createContext("/ga/smooth", handler);

        gateway.start();

        client = HttpClient.newHttpClient();

        baseUrl = "http://127.0.0.1:"
                + gateway.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (gateway != null) gateway.stop(0);
        if (gaService != null) gaService.stop(0);
    }

    private HttpResponse<String> send(
            String path, String method, String body
    ) throws Exception {

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(5));

        if (method.equals("POST")) {
            builder.POST(
                    HttpRequest.BodyPublishers.ofString(body)
            );
        } else {
            builder.GET();
        }

        return client.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    @Test
    void forwardsGAInitialisation() throws Exception {

        String path = "/ga/start?width=20&height=20";

        HttpResponse<String> response = send(
                path, "POST", ""
        );

        assertEquals(200, response.statusCode());
        assertEquals("GA initialised", response.body());
        assertEquals(path, receivedUri.get());
    }

    @Test
    void forwardsImageData() throws Exception {

        String image = "[[[255,0,0]]]";

        HttpResponse<String> response = send(
                "/ga/step", "POST", image
        );

        assertEquals(200, response.statusCode());
        assertEquals(image, receivedBody.get());
        assertEquals(image, response.body());
    }

    @Test
    void forwardsBestImageRequest() throws Exception {

        HttpResponse<String> response = send(
                "/ga/best", "GET", ""
        );

        assertEquals(200, response.statusCode());
        assertEquals("/ga/best", receivedUri.get());
        assertEquals("[[[255,0,0]]]", response.body());
    }

    @Test
    void returns502WhenGAServiceUnavailable() throws Exception {

        // Simulate the GA service going offline
        gaService.stop(0);

        HttpResponse<String> response = send(
                "/ga/step", "POST", ""
        );

        assertEquals(502, response.statusCode());
        assertTrue(
                response.body().contains("GA service unavailable")
        );
    }
}
