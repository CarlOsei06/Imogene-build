package com.GA.crossover;

import com.GA.IndividualImage;
import com.utils.BitMapImage;
import com.utils.Util;

/**
 * Pixel-wise crossover function mixes pixels from both parent images.
 * Each pixel has a 50% to be selected from the first image and 50%
 * from the second.
 *
 * Weighted option changes these probabilities to be proportional to
 * the fitnesses of the images, so that the child image inherits
 * more pixels from the fitter parent.
 *
 */

public class PixelwiseRGBCrossover extends CrossoverFunction {

    protected IndividualImage crossoverAttempt(IndividualImage image1, IndividualImage image2) {
        return weightedCrossoverAttempt(image1, image2, 0.5, 0.5);
    }

    protected IndividualImage weightedCrossoverAttempt(IndividualImage image1, IndividualImage image2) {
        double p1 = image1.getFitness() / (image1.getFitness() + image2.getFitness());
        double p2 = image2.getFitness() / (image1.getFitness() + image2.getFitness());
        return weightedCrossoverAttempt(image1, image2, p1, p2);
    }


    private IndividualImage weightedCrossoverAttempt(
            IndividualImage image1,
            IndividualImage image2,
            double p1,
            double p2) {

        int[][][] rgb1 = image1.getImage().getRgb();
        int[][][] rgb2 = image2.getImage().getRgb();

        int height = rgb1.length;
        int width = rgb1[0].length;

        // Allocate outer arrays without creating unused pixel arrays
        int[][][] rgbChild = new int[height][width][];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                // Choose which parent contributes this pixel
                int[] selectedPixel =
                        Util.rng.nextDouble(p1 + p2) < p1
                                ? rgb1[y][x]
                                : rgb2[y][x];

                // Clone ensures the child doesn't share pixel arrays
                // with either parent
                rgbChild[y][x] = selectedPixel.clone();
            }
        }

        return new IndividualImage(new BitMapImage(rgbChild));
    }


}
