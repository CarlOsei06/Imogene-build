package com.service;

import com.GA.GeneticAlgorithm;
import com.GA.crossover.BlendCrossover;
import com.GA.crossover.EnsembleCrossoverFunction;
import com.GA.crossover.PixelwiseHSLCrossover;
import com.GA.crossover.PixelwiseRGBCrossover;
import com.GA.fitness.*;
import com.GA.fitness.adjustment.NormalisationAdjustment;
import com.GA.generation.RandomBitmapGeneration;
import com.GA.generation.RandomColorGeneration;
import com.GA.mutation.*;
import com.GA.selection.RouletteWheelSelection;
import com.GA.selection.TournamentSelection;
import com.application.GABuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.utils.BitMapImage;
import com.utils.ImageUtils;
import com.utils.Util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class GAHandler implements HttpHandler {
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
                        new RandomPixelsMutation(1.0, 0.1)
                );
                break;

            case "targetGuided":
                if (targetImage == null) {
                    throw new IllegalArgumentException(
                            "Target Guided Mutation requires a target image"
                    );
                }

                builder.setMutationFunction(
                        new TargetGuidedMutation(
                                1.0,
                                0.1,
                                targetImage,
                                height,
                                width
                        )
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