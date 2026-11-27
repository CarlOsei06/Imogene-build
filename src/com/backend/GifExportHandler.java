
package com.backend;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.utils.BitMapImage;
import com.utils.GifExporter;
import com.utils.Util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GifExportHandler implements HttpHandler {

    private static final int MAX_BODY_BYTES = 20 * 1024 * 1024;
    private static final int MAX_FRAMES = 200;
    private static final long MAX_PIXELS = 2_000_000;

    @Override
    public void handle(HttpExchange exchange) throws IOException {

            System.out.println("GIF EXPORT REQUEST RECEIVED");
            System.out.println("Method: " + exchange.getRequestMethod());
            System.out.println("Path: " + exchange.getRequestURI());

        if (!"POST".equals(exchange.getRequestMethod())) {
            sendError(exchange, 405, "POST required");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();

            Map<String, String> params = query == null
                    ? Map.of()
                    : Util.queryToMap(query);

            int delay = Integer.parseInt(
                    params.getOrDefault("delayMs", "100")
            );

            int scale = Integer.parseInt(
                    params.getOrDefault("scale", "1")
            );

            if (delay < 10 || delay > 10000 ||
                    scale < 1 || scale > 8) {
                throw new IllegalArgumentException(
                        "Invalid GIF export settings"
                );
            }

            byte[] request = exchange.getRequestBody()
                    .readNBytes(MAX_BODY_BYTES + 1);

            if (request.length > MAX_BODY_BYTES) {
                sendError(exchange, 413, "GIF request too large");
                return;
            }

            String body = new String(
                    request, StandardCharsets.UTF_8
            );

            List<BitMapImage> frames = new ArrayList<>();
            long totalPixels = 0;
            int expectedWidth = -1;
            int expectedHeight = -1;

            for (String line : body.split("\\R")) {
                if (line.isBlank()) continue;

                if (frames.size() >= MAX_FRAMES) {
                    throw new IllegalArgumentException(
                            "Too many GIF frames"
                    );
                }

                int[][][] rgb = Util.parse3DArray(line);
                BitMapImage image = new BitMapImage(rgb);

                if (expectedWidth == -1) {
                    expectedWidth = image.getWidth();
                    expectedHeight = image.getHeight();
                }

                if (image.getWidth() != expectedWidth ||
                        image.getHeight() != expectedHeight) {
                    throw new IllegalArgumentException(
                            "All frames must have the same dimensions"
                    );
                }

                totalPixels +=
                        (long) image.getWidth() * image.getHeight();

                if (totalPixels > MAX_PIXELS) {
                    throw new IllegalArgumentException(
                            "Too many image pixels to export"
                    );
                }

                if ((long) image.getWidth() * scale *
                        image.getHeight() * scale > 4_000_000) {
                    throw new IllegalArgumentException(
                            "Scaled frames are too large"
                    );
                }

                frames.add(image);
            }

            if (frames.isEmpty()) {
                throw new IllegalArgumentException(
                        "No generations supplied"
                );
            }

            System.out.println("Frames received: " + frames.size());
            System.out.println("Starting GIF encoding...");

            byte[] gif = GifExporter.encodeGif(frames, delay, scale);

            System.out.println("GIF encoding completed");
            System.out.println("GIF size: " + gif.length + " bytes");

            exchange.getResponseHeaders().set(
                    "Content-Type", "image/gif"
            );

            exchange.getResponseHeaders().set(
                    "Content-Disposition",
                    "attachment; filename=\"imogene-evolution.gif\""
            );

            exchange.sendResponseHeaders(200, gif.length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(gif);
            }

        } catch (IllegalArgumentException e) {
            sendError(exchange, 400, e.getMessage());

        } catch (Exception e) {
            e.printStackTrace();
            sendError(exchange, 500, "GIF export failed");
        }
    }

    private static void sendError(
            HttpExchange exchange,
            int status,
            String message
    ) throws IOException {

        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "text/plain; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
