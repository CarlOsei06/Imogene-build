package com.backend;

import com.gen.ImageGenerator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.utils.BitMapImage;
import com.utils.ImageUtils;
import com.utils.Util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class BackendApplication {

    public static void main(String[] args) throws IOException {
        int portNumber = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(portNumber), 0);

        // Assign handlers to endpoints
        server.createContext("/", new RootHandler());
        GAProxyHandler.GenProxyHandler genHandler =
                new GAProxyHandler.GenProxyHandler();
        server.createContext("/generate", genHandler);
        server.createContext("/filter", genHandler);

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

            InputStream input = BackendApplication.class
                    .getResourceAsStream("/index.html");

            if (input == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            byte[] response = input.readAllBytes();
            input.close();

            exchange.getResponseHeaders().set(
                    "Content-Type", "text/html; charset=UTF-8"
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



    static class GenerationHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                if (!"GET".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1); // Method not allowed
                    return;
                }

                // Parse query parameters
                Map<String, String> params = Util.queryToMap(exchange.getRequestURI().getQuery());
                int height = Integer.parseInt(params.getOrDefault("height", "0"));
                int width = Integer.parseInt(params.getOrDefault("width", "0"));
                String type = params.getOrDefault("type", "");

                BitMapImage image = new BitMapImage(width, height);

                if(type.equalsIgnoreCase("randomBitmap"))
                    image = ImageGenerator.randomPixels(height, width);

                if(type.equalsIgnoreCase("randomColour"))
                    image = ImageGenerator.randomColour(height, width);


                String json = Util.arrayToJson(image.getRgb());
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, json.getBytes().length);

                OutputStream os = exchange.getResponseBody();
                os.write(json.getBytes());
                os.close();


            } catch (Exception e) {
                e.printStackTrace();
            }
        }

    }

    static class FilterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                if (!"POST".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1); // Method not allowed
                    return;
                }

                // Read request body
                InputStream is = exchange.getRequestBody();
                String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);

                String type = extractJsonValue(body, "type");

                String imageString = extractJsonValue(body, "image");

                int[][][] rgb = Util.parse3DArray(imageString);
                BitMapImage image = new BitMapImage(rgb);

                if(type.equalsIgnoreCase("grayscale"))
                    image = ImageUtils.grayscale(image);

                if(type.equalsIgnoreCase("invert"))
                    image = ImageUtils.invert(image);

                // Josh: Added calls for Filters
                if(type.equalsIgnoreCase("smooth_soft"))
                    image = ImageUtils.smoothFilter(image,0.8, 0.025);

                if(type.equalsIgnoreCase("smooth_medium"))
                    image = ImageUtils.smoothFilter(image,0.5, 0.0625);

                if(type.equalsIgnoreCase("smooth_hard"))
                    image = ImageUtils.smoothFilter(image,0.2, 0.1);

                if(type.equalsIgnoreCase("rebalance_red"))
                    image = ImageUtils.rgbBalancing(image, 0.6, 0.2, 0.2);

                if(type.equalsIgnoreCase("rebalance_green"))
                    image = ImageUtils.rgbBalancing(image, 0.2, 0.6, 0.2);

                if(type.equalsIgnoreCase("rebalance_blue"))
                    image = ImageUtils.rgbBalancing(image, 0.2, 0.2, 0.6);

                // Josh: Added calls for Spectrum Projections
                if(type.equalsIgnoreCase("red_green"))
                    image = ImageUtils.spectralProjection(image, "Red", "Green");

                if(type.equalsIgnoreCase("green_blue"))
                    image = ImageUtils.spectralProjection(image, "Green", "Blue");

                if(type.equalsIgnoreCase("blue_red"))
                    image = ImageUtils.spectralProjection(image, "Blue", "Red");

                if(type.equalsIgnoreCase("hue_saturation"))
                    image =ImageUtils.spectralProjection(image, "Hue", "Saturation");

                if(type.equalsIgnoreCase("saturation_lightness"))
                    image = ImageUtils.spectralProjection(image, "Saturation", "Lightness");

                if(type.equalsIgnoreCase("lightness_hue"))
                    image = ImageUtils.spectralProjection(image, "Lightness", "Hue");

                String json = Util.arrayToJson(image.getRgb());
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, json.getBytes().length);

                OutputStream os = exchange.getResponseBody();
                os.write(json.getBytes());
                os.close();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }


    private static String extractJsonValue(String json, String key) {
        String search = "\"" + key + "\"";
        int start = json.indexOf(search);
        if (start == -1) return null;
        int colon = json.indexOf(':', start);
        int firstQuote = json.indexOf('"', colon + 1);
        int secondQuote = json.indexOf('"', firstQuote + 1);
        return json.substring(firstQuote + 1, secondQuote);
    }

}
