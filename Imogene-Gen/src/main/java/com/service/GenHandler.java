package com.service;

import com.gen.ImageGenerator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.utils.BitMapImage;
import com.utils.ImageUtils;
import com.utils.Util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class GenHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if ("/generate".equals(path) && "GET".equals(method)) {
                generate(exchange);
            } else if ("/filter".equals(path) && "POST".equals(method)) {
                filter(exchange);
            } else {
                send(exchange, 404, "Unknown generation endpoint or method",
                        "text/plain; charset=UTF-8");
            }
        } catch (IllegalArgumentException e) {
            send(exchange, 400, e.getMessage(), "text/plain; charset=UTF-8");
        } catch (Exception e) {
            send(exchange, 500, "Image operation failed", "text/plain; charset=UTF-8");
        }
    }

    private void generate(HttpExchange exchange) throws IOException {
        Map<String, String> params =
                Util.queryToMap(exchange.getRequestURI().getQuery());
        int height = Integer.parseInt(params.getOrDefault("height", "0"));
        int width = Integer.parseInt(params.getOrDefault("width", "0"));
        String type = params.getOrDefault("type", "");

        BitMapImage image;
        if ("randomBitmap".equalsIgnoreCase(type)) {
            image = ImageGenerator.randomPixels(height, width);
        } else if ("randomColour".equalsIgnoreCase(type)) {
            image = ImageGenerator.randomColour(height, width);
        } else {
            throw new IllegalArgumentException("Unknown generation type");
        }
        sendImage(exchange, image);
    }

    private void filter(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8);
        String type = extractJsonValue(body, "type");
        String imageString = extractJsonValue(body, "image");
        if (type == null || imageString == null) {
            throw new IllegalArgumentException("Filter request must contain type and image");
        }

        BitMapImage image = new BitMapImage(Util.parse3DArray(imageString));
        image = switch (type.toLowerCase()) {
            case "grayscale" -> ImageUtils.grayscale(image);
            case "invert" -> ImageUtils.invert(image);
            case "smooth_soft" -> ImageUtils.smoothFilter(image, 0.8, 0.025);
            case "smooth_medium" -> ImageUtils.smoothFilter(image, 0.5, 0.0625);
            case "smooth_hard" -> ImageUtils.smoothFilter(image, 0.2, 0.1);
            case "rebalance_red" -> ImageUtils.rgbBalancing(image, 0.6, 0.2, 0.2);
            case "rebalance_green" -> ImageUtils.rgbBalancing(image, 0.2, 0.6, 0.2);
            case "rebalance_blue" -> ImageUtils.rgbBalancing(image, 0.2, 0.2, 0.6);
            case "red_green" -> ImageUtils.spectralProjection(image, "Red", "Green");
            case "green_blue" -> ImageUtils.spectralProjection(image, "Green", "Blue");
            case "blue_red" -> ImageUtils.spectralProjection(image, "Blue", "Red");
            case "hue_saturation" -> ImageUtils.spectralProjection(image, "Hue", "Saturation");
            case "saturation_lightness" -> ImageUtils.spectralProjection(image, "Saturation", "Lightness");
            case "lightness_hue" -> ImageUtils.spectralProjection(image, "Lightness", "Hue");
            default -> throw new IllegalArgumentException("Unknown filter type");
        };
        sendImage(exchange, image);
    }

    private static void sendImage(HttpExchange exchange, BitMapImage image)
            throws IOException {
        send(exchange, 200, Util.arrayToJson(image.getRgb()),
                "application/json; charset=UTF-8");
    }

    private static void send(HttpExchange exchange, int status, String body,
                             String contentType) throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, response.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    private static String extractJsonValue(String json, String key) {
        String search = "\"" + key + "\"";
        int start = json.indexOf(search);
        if (start < 0) {
            return null;
        }
        int colon = json.indexOf(':', start);
        int firstQuote = json.indexOf('"', colon + 1);
        int secondQuote = json.indexOf('"', firstQuote + 1);
        if (colon < 0 || firstQuote < 0 || secondQuote < 0) {
            return null;
        }

        StringBuilder value = new StringBuilder();
        boolean escaped = false;
        for (int i = firstQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                if (c == '"' || c == '\\') {
                    value.append(c);
                } else if (c == 'n') {
                    value.append('\n');
                } else if (c == 'r') {
                    value.append('\r');
                } else if (c == 't') {
                    value.append('\t');
                } else {
                    value.append(c);
                }
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                break;
            } else {
                value.append(c);
            }
        }
        return value.toString();
    }
}
