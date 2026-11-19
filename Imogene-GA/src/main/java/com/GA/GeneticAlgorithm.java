package com.GA;

import com.GA.crossover.CrossoverFunction;
import com.GA.fitness.FitnessFunction;
import com.GA.fitness.adjustment.FitnessAdjustment;
import com.GA.generation.GenerationFunction;
import com.GA.mutation.MutationFunction;
import com.GA.selection.SelectionFunction;
import com.utils.BitMapImage;
import com.utils.Util;

import java.util.Arrays;
import java.util.Comparator;

import com.GA.crossover.PixelwiseRGBCrossover;
import com.GA.mutation.RandomPixelsMutation;

import java.util.ArrayList;
import java.util.function.Function;

public class GeneticAlgorithm {


    private long totalGenerationTimeNs = 0;
    private int completedGenerations = 0;

    // TODO: fix encapsulation in this class
    public GenerationFunction generationFunction;
    public FitnessFunction fitnessFunction;
    public SelectionFunction selectionFunction;
    public CrossoverFunction crossOverFunction;
    public MutationFunction mutationFunction;
    public FitnessAdjustment fitnessAdjustment;

    public int width = 100;
    public int height = 100;

    public int populationSize = 1000;
    public int elite = 30;
    int additionalEDA = 50;
    public int regeneration = 100;
    public IndividualImage[] population;
    public boolean finished = false;

    public boolean eda;
    public double[][][] edaMeans;

    public ArrayList<IndividualImage> best = new ArrayList<IndividualImage>();

    public GeneticAlgorithm(
            int height,
            int width,
            int populationSize,
            int elite,
            int additionalEDA,
            int regeneration,
            GenerationFunction generationFunction,
            FitnessFunction fitnessFunction,
            SelectionFunction selectionFunction,
            CrossoverFunction crossOverFunction,
            MutationFunction mutationFunction,
            FitnessAdjustment fitnessAdjustment) {

        if (height <= 0 || width <= 0) {
            throw new IllegalArgumentException("GA image dimensions must be greater than zero");
        }
        if (populationSize <= 0) {
            throw new IllegalArgumentException("GA population size must be greater than zero");
        }

        // Initialise parameters
        this.width = width;
        this.height = height;
        this.populationSize = populationSize;
        this.elite = elite;
        this.additionalEDA = additionalEDA;
        this.regeneration = regeneration;
        this.generationFunction = generationFunction;
        this.fitnessFunction = fitnessFunction;
        this.selectionFunction = selectionFunction;
        this.crossOverFunction = crossOverFunction;
        this.mutationFunction = mutationFunction;
        this.fitnessAdjustment = fitnessAdjustment;

        // Initialise population
        population = new IndividualImage[populationSize];
        for(int i = 0; i < populationSize; i++) {
            population[i] = generationFunction.generate(height, width);
            validateImageDimensions(population[i]);
            population[i].assignFitness(fitnessFunction.fitness(population[i]));
        }
    }

    public void edaStep() {

        // Calculate means from the top quarter of the previous population
        edaMeans = new double[height][width][3];
        for(int y = 0; y < height; y++) {
            for(int x = 0; x < width; x++) {
                for(int c = 0; c < 3; c++) {
                    for (int i = 0; i < populationSize / 4; i++) {
                        edaMeans[y][x][c] += 0.0 + population[i].getImage().getRgb()[y][x][c];
                    }
                    edaMeans[y][x][c] /= 0.0 + (populationSize / 4); // TODO: parametrise the 2 here
                }
            }
        }

        // Create a new population from the distribution
        IndividualImage[] newPopulation = new IndividualImage[populationSize];

        // Elite stays the same
        for(int i = 0; i < elite; i++) {
            newPopulation[i] = population[i];
        }

        // Main population gets sampled from the means
        for(int i = elite; i < populationSize - regeneration; i++) {
            newPopulation[i] = sampleEDA();
            newPopulation[i] = mutationFunction.mutate(newPopulation[i]);
            newPopulation[i] = mutationFunction.mutate(newPopulation[i]);
            newPopulation[i] = mutationFunction.mutate(newPopulation[i]);
        }

        // Some individuals get re-generated
        for(int i = regeneration; i < populationSize; i++) {
            newPopulation[i] = generationFunction.generate(height, width);
        }

        // Recalculate fitnesses of all individuals
        for(int i = 0; i < populationSize; i++) {
            newPopulation[i].assignFitness(fitnessFunction.fitness(newPopulation[i]));
        }

        fitnessAdjustment.adjust(newPopulation);

        population = newPopulation;

        // Sort population by fitness
        for(int i = 0; i < populationSize - 1; i++) { // TODO: rewrite sorting
            for(int j = i; j < populationSize; j++) {
                if(population[i].getFitness() < population[j].getFitness()) {
                    IndividualImage temp = population[i];
                    population[i] = population[j];
                    population[j] = temp;
                }
            }
        }

        // Store the best in population
        best.add(population[0]);

//        double totalFitness = 0.0;
//        for(int i = 0; i < populationSize; i++) {
//            totalFitness += population[i].getFitness();
//        }
//
//        double meanFitness =  totalFitness / populationSize;
//        System.out.println("Mean Fitness = " + meanFitness);

    }

    // TODO: Old implementation, delete
    private IndividualImage sampleEDA() {
        int[][][] rgb = new int[height][width][3];

        for(int y = 0; y < height; y++) {
            for(int x = 0; x < width; x++) {
                for(int c = 0; c < 3; c++) {
                    rgb[y][x][c] = sampleAroundMean(edaMeans[y][x][c]);
                }
            }
        }

        IndividualImage image = new IndividualImage(new BitMapImage(rgb));

        return image;
    }

    // TODO: AI-generated method, untested
    private static int sampleAroundMean(double mean) {
        double stdDev = 3.0; // tune this! larger = more spread, smaller = more concentrated
        double value;
        do {
            // Box-Muller transform
            double u1 = Util.rng.nextDouble();
            double u2 = Util.rng.nextDouble();
            double z = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
            value = mean + z * stdDev;
        } while (value < 0.0 || value > 255.0);
        return (int) Math.round(value);
    }

    public void gaStep() {
        long startTime = System.nanoTime();

        // Sort population by fitness (highest first)
        Arrays.sort(
                population,
                Comparator.comparingDouble(
                        IndividualImage::getFitness
                ).reversed()
        );

        // Save the best individual in this generation
        best.add(population[0]);

        // Initialise population for the next generation
        IndividualImage[] nextPopulation = new IndividualImage[populationSize];

        // Copy over the elite
        for(int i = 0; i < elite; i++) {
            nextPopulation[i] = population[i];
        }

        // Use selection, crossover and mutation to create the next generation

        long reproductionStart = System.nanoTime();


        long selectionNs = 0;
        long crossoverNs = 0;
        long mutationNs = 0;

        for (int i = elite;
             i < populationSize - (regeneration + additionalEDA);
             i++) {

            // Measure parent selection
            long start = System.nanoTime();

            IndividualImage[] parents = selectionFunction.select(population);

            selectionNs += System.nanoTime() - start;

            // Measure crossover
            start = System.nanoTime();

            IndividualImage child =
                    crossOverFunction.crossover(parents[0], parents[1]);

            crossoverNs += System.nanoTime() - start;


            // Measure mutation
            start = System.nanoTime();

            if (crossOverFunction.getClass() == PixelwiseRGBCrossover.class
                    && mutationFunction.getClass() == RandomPixelsMutation.class) {

                child = ((RandomPixelsMutation) mutationFunction)
                        .mutateFreshChild(child);

            } else {
                child = mutationFunction.mutate(child);
            }

            mutationNs += System.nanoTime() - start;

            nextPopulation[i] = child;
            validateImageDimensions(nextPopulation[i]);

        }

        System.out.printf(
                "Selection: %.2f ms | Crossover: %.2f ms | Mutation: %.2f ms%n",
                selectionNs / 1_000_000.0,
                crossoverNs / 1_000_000.0,
                mutationNs / 1_000_000.0
        );


        double reproductionMs =
                (System.nanoTime() - reproductionStart) / 1_000_000.0;

        System.out.printf(
                "Selection + Crossover + Mutation: %.2f ms%n",
                reproductionMs
        );

        // Use EDA approach to generate some individuals using averages of top 50% of the population

        if (additionalEDA > 0) {
            // Only calculate EDA averages when actually required
            double[][][] edaArray =
                    generateEdaArray((int) Math.round(populationSize * 0.5));

            for (int i = populationSize - additionalEDA - regeneration;
                 i < populationSize - regeneration; i++) {

                nextPopulation[i] = sampleEDA(edaArray);
            }
        }


        // Re-generate some individuals
        for(int i = populationSize - regeneration; i < populationSize; i++) {
            nextPopulation[i] = generationFunction.generate(height, width);
            validateImageDimensions(nextPopulation[i]);
        }


        long fitnessStart = System.nanoTime();

        // Recalculate fitnesses of all individuals
        for (int i = 0; i < populationSize; i++) {
            nextPopulation[i].assignFitness(
                    fitnessFunction.fitness(nextPopulation[i])
            );
        }

        double fitnessMs =
                (System.nanoTime() - fitnessStart) / 1_000_000.0;

        System.out.printf("Fitness calculation: %.2f ms%n", fitnessMs);


        // Update the population
        population = nextPopulation;

        long endTime = System.nanoTime();

        long elapsedTime = endTime - startTime;

        totalGenerationTimeNs += elapsedTime;
        completedGenerations++;

        double currentMs = elapsedTime / 1_000_000.0;
        double averageMs = (totalGenerationTimeNs / (double) completedGenerations) / 1_000_000.0;

        System.out.printf(
                "Generation %d: %.2f ms | Average: %.2f ms%n",
                completedGenerations,
                currentMs,
                averageMs
        );

//        double totalFitness = 0.0;
//        for(int i = 0; i < populationSize; i++) {
//            totalFitness += population[i].getFitness();
//        }
//
//        double meanFitness =  totalFitness / populationSize;
//        System.out.println("Mean Fitness = " + meanFitness);

    }

    public double[][][] generateEdaArray(int numberOfIndividuals) {
        double[][][] averageRGB = new double[height][width][3];
        for(int i = 0; i < numberOfIndividuals; i++) {
            int[][][] rgb = population[i].getImage().getRgb();
            for(int y = 0; y < height; y++) {
                for(int x = 0; x < width; x++) {
                    for(int c = 0; c < 3; c++) {
                        averageRGB[y][x][c] += rgb[y][x][c];
                    }
                }
            }
        }

        for(int y = 0; y < height; y++) {
            for(int x = 0; x < width; x++) {
                for(int c = 0; c < 3; c++) {
                    averageRGB[y][x][c] /= 0.0 + numberOfIndividuals;
                }
            }
        }

        return averageRGB;
    }

    private IndividualImage sampleEDA(double[][][] edaArray) {
        int[][][] rgb = new int[height][width][3];

        for(int y = 0; y < height; y++) {
            for(int x = 0; x < width; x++) {
                for(int c = 0; c < 3; c++) {
                    rgb[y][x][c] = sampleAroundMean(edaArray[y][x][c]);
                }
            }
        }

        IndividualImage image = new IndividualImage(new BitMapImage(rgb));

        return image;
    }

    // For use in manual adjustments between GA steps
    public void applyToAll(Function<BitMapImage, BitMapImage> function) {
        for(int i = 0; i < populationSize; i++) {
            BitMapImage image = function.apply(population[i].getImage());
            if (image == null) {
                throw new IllegalArgumentException("Image transformation must return an image");
            }
            validateImageDimensions(image);
            population[i] = new IndividualImage(image);
            population[i].assignFitness(fitnessFunction.fitness(population[i]));
        }

    }

    private void validateImageDimensions(IndividualImage individual) {
        if (individual == null) {
            throw new IllegalArgumentException("GA image must not be null");
        }
        validateImageDimensions(individual.getImage());
    }

    private void validateImageDimensions(BitMapImage image) {
        if (image == null || image.getHeight() != height || image.getWidth() != width) {
            throw new IllegalArgumentException(
                    "GA images must have dimensions " + width + "x" + height);
        }
    }

}
