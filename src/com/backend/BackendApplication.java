package com.backend;

import com.GA.GeneticAlgorithm;
import com.GA.ImageGenerator;
import com.GA.generation.RandomColorGeneration;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.utils.BitMapImage;
import com.utils.ImageUtils;
import com.utils.Util;
import com.application.GABuilder;
import com.GA.generation.RandomBitmapGeneration;
import com.GA.selection.RouletteWheelSelection;
import com.GA.selection.TournamentSelection;
import com.GA.crossover.*;
import com.GA.mutation.*;
import com.GA.fitness.*;
import com.GA.fitness.adjustment.NormalisationAdjustment;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class BackendApplication {

    public static void main(String[] args) throws IOException {
        int portNumber = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(portNumber), 0);

        // Assign handlers to endpoints
        server.createContext("/", new RootHandler());
        server.createContext("/generate", new GenerationHandler());
        server.createContext("/filter", new FilterHandler());

        // GA endpoints
        GAHandler gaHandler = new GAHandler();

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
                    image = (new RandomColorGeneration()).generate(height, width).getImage();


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

    public static class GAHandler implements HttpHandler{
        private GeneticAlgorithm ga;

        @Override
        public synchronized void handle(HttpExchange exchange) throws IOException {

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            try {
                if (path.equals("/ga/start") && method.equals("POST")) {
                    startGA(exchange);

                } else if (path.equals("/ga/step") && method.equals("POST")) {
                    stepGA(exchange);

                } else if (path.equals("/ga/best") && method.equals("GET")) {
                    getBest(exchange);

                } else if (path.equals("/ga/smooth") && method.equals("POST")) {
                    smoothGA(exchange);

                }else {
                    sendResponse(exchange, 404, "Unknown GA endpoint or method");
                }


            } catch (IllegalArgumentException e) {
                sendResponse(exchange, 400, e.getMessage());

            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "GA operation failed");
            }
        }
        //Smooth

        private void smoothGA(HttpExchange exchange) throws IOException {

            if (ga == null || ga.best.isEmpty()) {
                sendResponse(exchange, 409, "Run the GA first");
                return;
            }

            // Apply smoothing to all individuals in the current population
            ga.applyToAll(image ->
                    ImageUtils.smoothFilter(image, 0.8, 0.025)
            );

            // Find the best individual in the smoothed population
            var best = ga.population[0];

            for (int i = 1; i < ga.population.length; i++) {
                if (ga.population[i].getFitness() > best.getFitness()) {
                    best = ga.population[i];
                }
            }

            // Return the newly smoothed image
            String json = Util.arrayToJson(best.getImage().getRgb());
            byte[] response = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, response.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }

        // Start GA
        private void startGA(HttpExchange exchange) throws IOException {

            Map<String, String> params =
                    Util.queryToMap(exchange.getRequestURI().getQuery());

            int width = Integer.parseInt(params.getOrDefault("width", "100"));
            int height = Integer.parseInt(params.getOrDefault("height", "100"));
            int population = Integer.parseInt(params.getOrDefault("population", "100"));
            int elite = Integer.parseInt(params.getOrDefault("elite", "10"));
            int regeneration = Integer.parseInt(params.getOrDefault("regeneration", "10"));

            String generationType =
                    params.getOrDefault("generationFunction", "randomPixels");

            String selectionType =
                    params.getOrDefault("selectionFunction", "rouletteWheel");


            String crossoverType =
                    params.getOrDefault("crossoverFunction", "pixelwiseRGB");

            String mutationType =
                    params.getOrDefault("mutationFunction", "randomPixels");

            String fitnessType =
                    params.getOrDefault("fitnessFunction", "checkerboard");

            if (width <= 0 || height <= 0 || width > 500 || height > 500) {
                throw new IllegalArgumentException("Invalid image dimensions");
            }

            if (population < 4 || population > 1000 ||
                    elite < 0 || regeneration < 0 ||
                    elite + regeneration > population) {
                throw new IllegalArgumentException("Invalid GA configuration");
            }

            BitMapImage targetImage = null;

            if (!fitnessType.equals("checkerboard")) {

                String body = new String(
                        exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8
                );

                if (body.isBlank()) {
                    throw new IllegalArgumentException("Target image is required");
                }

                int[][][] rgb = Util.parse3DArray(body);

                targetImage = new BitMapImage(rgb);

                if (targetImage.getWidth() != width ||
                        targetImage.getHeight() != height) {
                    throw new IllegalArgumentException(
                            "Target image dimensions do not match GA dimensions"
                    );
                }
            }

            GABuilder builder = new GABuilder();

            builder.setImageWidth(width);
            builder.setImageHeight(height);
            builder.setPopulationSize(population);
            builder.setElite(elite);
            builder.setRegeneration(regeneration);


            FitnessFunction fitnessFunction;

            switch (fitnessType) {

                case "checkerboard":
                    fitnessFunction = new CheckerboardFitness();
                    break;

                case "simple":
                    fitnessFunction = new ImageLikenessFitness(
                            targetImage, height, width, false
                    );
                    break;

                case "hue":
                    fitnessFunction = new HueLikenessFitness(
                            targetImage, height, width
                    );
                    break;

                case "lightness":
                    fitnessFunction = new LightnessLikenessFitness(
                            targetImage, height, width
                    );
                    break;

                case "strong":
                    EnsembleFitnessFunction strong =
                            new EnsembleFitnessFunction();

                    strong.addFunction(
                            new HueLikenessFitness(targetImage, height, width),
                            0.5
                    );

                    strong.addFunction(
                            new LightnessLikenessFitness(targetImage, height, width),
                            0.5
                    );

                    strong.addFunction(
                            new ImageLikenessFitness(targetImage, height, width, true),
                            1.5
                    );

                    strong.addFunction(
                            new ImageLikenessFitness(targetImage, height, width, false),
                            1.5
                    );

                    strong.makeNormalised(height, width);

                    fitnessFunction = strong;
                    break;

                default:
                    throw new IllegalArgumentException("Unknown fitness function");
            }

            builder.setFitnessFunction(fitnessFunction);
            builder.setFitnessAdjustment(new NormalisationAdjustment());

            // Generation function
            switch (generationType) {
                case "randomPixels":
                    builder.setGenerationFunction(new RandomBitmapGeneration());
                    break;

                case "randomColour":
                    builder.setGenerationFunction(new RandomColorGeneration());
                    break;

                default:
                    throw new IllegalArgumentException("Unknown generation function");
            }

            // Selection function
            switch (selectionType) {
                case "rouletteWheel":
                    RouletteWheelSelection roulette = new RouletteWheelSelection();
                    roulette.makeRanked();
                    builder.setSelectionFunction(roulette);
                    break;

                case "tournament":
                    builder.setSelectionFunction(new TournamentSelection(5));
                    break;

                default:
                    throw new IllegalArgumentException("Unknown selection function");
            }
            // Crossover Function
            switch (crossoverType) {

                case "pixelwiseRGB":
                    builder.setCrossoverFunction(new PixelwiseRGBCrossover());
                    break;

                case "pixelwiseHSL":
                    builder.setCrossoverFunction(new PixelwiseHSLCrossover());
                    break;

                case "strong":
                    PixelwiseRGBCrossover rgb = new PixelwiseRGBCrossover();
                    rgb.makeWeighted();
                    rgb.makeGreedy(3, fitnessFunction);

                    BlendCrossover blend = new BlendCrossover();
                    blend.makeWeighted();

                    EnsembleCrossoverFunction strong = new EnsembleCrossoverFunction();
                    strong.addFunction(rgb, 1.0);
                    strong.addFunction(blend, 0.01);

                    builder.setCrossoverFunction(strong);
                    break;

                default:
                    throw new IllegalArgumentException("Unknown crossover function");
            }

            // Mutation Functions
            switch (mutationType) {

                case "randomPixels":
                    builder.setMutationFunction(
                            new RandomPixelsMutation(height, width)
                    );
                    break;

                case "pixelAdjustments":
                    builder.setMutationFunction(
                            new RandomPixelAdjustmentsMutation(0.3, 0.1, 5)
                    );
                    break;

                case "strong":
                    EnsembleMutation strong = new EnsembleMutation(1.0);

                    MutationFunction mutation1 =
                            new RandomPixelAdjustmentsMutation(1.0, 0.1, 3);

                    MutationFunction mutation2 = new SmoothMutation(1.0);

                    MutationFunction mutation3 =
                            new RandomPixelsMutation(1.0, 0.1);

                    mutation1.makeGreedy(5, fitnessFunction);
                    mutation1.makeNoHarm(fitnessFunction);

                    mutation2.makeNoHarm(fitnessFunction);

                    mutation3.makeGreedy(5, fitnessFunction);
                    mutation3.makeNoHarm(fitnessFunction);

                    strong.addFunction(mutation1, 1.0);
                    strong.addFunction(mutation2, 1.0);
                    strong.addFunction(mutation3, 1.0);

                    strong.makeNoHarm(fitnessFunction);

                    builder.setMutationFunction(strong);
                    break;

                default:
                    throw new IllegalArgumentException("Unknown mutation function");
            }
            ga = builder.build();

            //Test Logging
            System.out.println("Generation: " + generationType);
            System.out.println("Selection: " + selectionType);
            System.out.println("Crossover: " + crossoverType);
            System.out.println("Mutation: " + mutationType);
            System.out.println("Fitness: " + fitnessType);

            byte[] response = "GA initialised".getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(200, response.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
        private void stepGA(HttpExchange exchange) throws IOException {

            if (ga == null) {
                sendResponse(exchange, 409, "Start the GA first");
                return;
            }

            // Execute one generation
            ga.gaStep();

            // Retrieve the best individual from that generation
            var best = ga.best.get(ga.best.size() - 1);

            // Convert the image into JSON
            String json = Util.arrayToJson(best.getImage().getRgb());

            byte[] response = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, response.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
        private void sendResponse(HttpExchange exchange, int status, String message)
                throws IOException {

            byte[] response = message.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "text/plain; charset=UTF-8"
            );

            exchange.sendResponseHeaders(status, response.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
        private void getBest(HttpExchange exchange) throws IOException {

            if (ga == null) {
                sendResponse(exchange, 409, "Start the GA first");
                return;
            }

            if (ga.best.isEmpty()) {
                sendResponse(exchange, 409, "Run a GA step first");
                return;
            }

            // Retrieve the best image from the most recent completed step
            var best = ga.best.get(ga.best.size() - 1);

            String json = Util.arrayToJson(best.getImage().getRgb());
            byte[] response = json.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, response.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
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
