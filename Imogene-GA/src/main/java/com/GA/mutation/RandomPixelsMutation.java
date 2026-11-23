package com.GA.mutation;

import com.GA.IndividualImage;
import com.utils.BitMapImage;
import com.utils.Util;

/**
 * A simple mutation function that replaces some of the pixels
 * with completely random colours.
 *
 * An additional parameter is added: the probability for each
 * pixel to be altered.
 *
 * For example, if the probability is 0.1 then around 10% of the
 * pixels of the image will have their rgb values randomised.
 *
 */
public class RandomPixelsMutation extends MutationFunction {

    // Probability for each individual pixel to be altered
    private double mutationPixelProbability;

    /**
     * Constructor
     *
     * @param mutationProbability The probability of the mutation function being applied
     * @param mutationPixelProbability Probability for each individual pixel to be altered
     */
    public RandomPixelsMutation(double mutationProbability, double mutationPixelProbability) {
        super(mutationProbability);
        this.mutationPixelProbability = mutationPixelProbability;
    }


    public IndividualImage mutateFreshChild(IndividualImage child) {

        // Use the original implementation for advanced mutations
        if (greedy || doNoHarm) {
            return mutate(child);
        }

        // Mutation is optional
        if (Util.rng.nextDouble() >= mutationProbability) {
            return child;
        }

        // Modify the existing child rather than copying it
        int[][][] rgb = child.getImage().getRgb();

        for (int y = 0; y < rgb.length; y++) {
            for (int x = 0; x < rgb[y].length; x++) {

                if (Util.rng.nextDouble() < mutationPixelProbability) {
                    int[] pixel = rgb[y][x];

                    pixel[0] = Util.rng.nextInt(256);
                    pixel[1] = Util.rng.nextInt(256);
                    pixel[2] = Util.rng.nextInt(256);
                }
            }
        }

        return child;
    }




    @Override
    protected IndividualImage mutationAttempt(IndividualImage individualImage) {

        int[][][] original = individualImage.getImage().getRgb();

        int height = original.length;
        int width = original[0].length;

        int[][][] mutated = new int[height][width][3];

        boolean shouldMutate =
                Util.rng.nextDouble() <= mutationProbability;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int[] source = original[y][x];
                int[] target = mutated[y][x];

                if (shouldMutate &&
                        Util.rng.nextDouble() < mutationPixelProbability) {

                    target[0] = Util.rng.nextInt(256);
                    target[1] = Util.rng.nextInt(256);
                    target[2] = Util.rng.nextInt(256);

                } else {

                    target[0] = source[0];
                    target[1] = source[1];
                    target[2] = source[2];
                }
            }
        }

        return new IndividualImage(new BitMapImage(mutated));
    }

}
