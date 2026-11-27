package com.backend;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class BackendApplication {

    public static void main(String[] args) throws IOException {
        int portNumber = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(portNumber), 0);

        // Assign handlers to endpoints
        server.createContext("/", new RootHandler());
        server.createContext("/styles.css", new StylesHandler());;
        GAProxyHandler.GenProxyHandler genHandler =
                new GAProxyHandler.GenProxyHandler();
        server.createContext("/generate", genHandler);
        server.createContext("/filter", genHandler);
        server.createContext("/export/gif", new GifExportHandler());


        // GA endpoints
        GAProxyHandler gaHandler = new GAProxyHandler();

        server.createContext("/ga/start", gaHandler);
        server.createContext("/ga/step", gaHandler);
        server.createContext("/ga/best", gaHandler);
        server.createContext("/ga/smooth", gaHandler);

        server.setExecutor(null);
        server.start();

        System.out.println("Server started on http://localhost:" + portNumber);
    }



    static class RootHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            String requestPath = exchange.getRequestURI().getPath();

            // Only serve HTML for the website itself.
            if (!requestPath.equals("/") &&
                    !requestPath.equals("/index.html")) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }

            // Locate the current web interface.
            Path file = Path.of(
                    "web-interface", "resources", "index.html"
            );

            // Also support running from inside web-interface.
            if (!Files.isRegularFile(file)) {
                file = Path.of("resources", "index.html");
            }

            if (!Files.isRegularFile(file)) {
                System.err.println("Cannot find index.html");
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }

            System.out.println(
                    "Serving HTML from: " + file.toAbsolutePath()
            );

            byte[] response = Files.readAllBytes(file);

            exchange.getResponseHeaders().set(
                    "Content-Type", "text/html; charset=UTF-8"
            );

            exchange.getResponseHeaders().set(
                    "Cache-Control", "no-store"
            );

            exchange.sendResponseHeaders(200, response.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }


    static class GifEncHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            byte[] response = null;
            Path file = Path.of("resources", "gifenc.esm.js");
            if (!Files.isRegularFile(file)) {
                file = Path.of("web-interface", "resources", "gifenc.esm.js");
            }
            if (!Files.isRegularFile(file)) {
                file = Path.of("..", "resources", "gifenc.esm.js");
            }

            if (Files.isRegularFile(file)) {
                response = Files.readAllBytes(file);
            } else {
                try (InputStream input = BackendApplication.class
                        .getResourceAsStream("/gifenc.esm.js")) {
                    if (input != null) {
                        response = input.readAllBytes();
                    }
                }
            }

            if (response == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            exchange.getResponseHeaders().set(
                    "Content-Type", "text/javascript; charset=UTF-8"
            );
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }

    static class StylesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            byte[] response = null;
            Path file = Path.of("web-interface", "resources", "styles.css");

            if (!Files.isRegularFile(file)) {
                file = Path.of("resources", "styles.css");
            }

            System.out.println("Serving CSS from: " + file.toAbsolutePath());

            if (Files.isRegularFile(file)) {
                response = Files.readAllBytes(file);
            } else {
                try (InputStream input = BackendApplication.class
                        .getResourceAsStream("/styles.css")) {
                    if (input != null) {
                        response = input.readAllBytes();
                    }
                }
            }

            if (response == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            exchange.getResponseHeaders().set(
                    "Content-Type", "text/css; charset=UTF-8"
            );
            exchange.getResponseHeaders().set(
                    "Cache-Control", "no-store"
            );
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }


    static class GAProxyHandler implements HttpHandler {

        private final String gaService;

        GAProxyHandler() {
            this("http://localhost:8081");
        }

        static class GenProxyHandler implements HttpHandler {
            private final String genService;
            private final HttpClient client = HttpClient.newHttpClient();

            GenProxyHandler() {
                this("http://localhost:8082");
            }

            GenProxyHandler(String genService) {
                this.genService = genService;
            }

            @Override
            public void handle(HttpExchange exchange) throws IOException {
                URI incomingUri = exchange.getRequestURI();
                String url = genService + incomingUri.getRawPath();
                if (incomingUri.getRawQuery() != null) {
                    url += "?" + incomingUri.getRawQuery();
                }

                byte[] requestBody = exchange.getRequestBody().readAllBytes();
                String method = exchange.getRequestMethod();
                HttpRequest.BodyPublisher body = "GET".equals(method)
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(requestBody);
                HttpRequest.Builder request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .method(method, body);
                String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
                if (contentType != null) {
                    request.header("Content-Type", contentType);
                }

                try {
                    HttpResponse<byte[]> response = client.send(
                            request.build(), HttpResponse.BodyHandlers.ofByteArray());
                    response.headers().firstValue("Content-Type")
                            .ifPresent(value -> exchange.getResponseHeaders()
                                    .set("Content-Type", value));
                    exchange.sendResponseHeaders(response.statusCode(), response.body().length);
                    try (OutputStream output = exchange.getResponseBody()) {
                        output.write(response.body());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    sendError(exchange, "Generation service request interrupted");
                } catch (IOException e) {
                    sendError(exchange, "Generation service unavailable on port 8082");
                }
            }

            private void sendError(HttpExchange exchange, String message) throws IOException {
                byte[] response = message.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(502, response.length);
                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(response);
                }
            }
        }

        GAProxyHandler(String gaService) {
            this.gaService = gaService;
        }

        private final HttpClient client = HttpClient.newHttpClient();

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            // Preserve the original request path and parameters
            URI incomingUri = exchange.getRequestURI();

            String path = incomingUri.getRawPath();
            String query = incomingUri.getRawQuery();

            String url = gaService + path;

            if (query != null) {
                url += "?" + query;
            }

            // Forward the request body, including target image data
            byte[] requestBody = exchange.getRequestBody().readAllBytes();
            String method = exchange.getRequestMethod();

            HttpRequest.BodyPublisher publisher =
                    method.equals("GET")
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofByteArray(requestBody);

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .method(method, publisher);

            String contentType =
                    exchange.getRequestHeaders().getFirst("Content-Type");

            if (contentType != null) {
                requestBuilder.header("Content-Type", contentType);
            }

            HttpResponse<byte[]> response;

            try {
                // Send the request to the standalone GA service
                response = client.send(
                        requestBuilder.build(),
                        HttpResponse.BodyHandlers.ofByteArray()
                );

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                sendError(exchange, "GA service request interrupted");
                return;

            } catch (IOException e) {
                sendError(exchange, "GA service unavailable on port 8081");
                return;
            }

            // Send the GA service's response back to the desktop client
            response.headers().firstValue("Content-Type")
                    .ifPresent(value ->
                            exchange.getResponseHeaders()
                                    .set("Content-Type", value)
                    );

            byte[] responseBody = response.body();

            exchange.sendResponseHeaders(
                    response.statusCode(),
                    responseBody.length == 0 ? -1 : responseBody.length
            );

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBody);
            }
        }

        private void sendError(HttpExchange exchange, String message)
                throws IOException {

            byte[] response = message.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "text/plain; charset=UTF-8"
            );

            exchange.sendResponseHeaders(502, response.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }

}
