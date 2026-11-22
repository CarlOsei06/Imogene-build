
package com.GA.mutation;

import com.GA.IndividualImage;
import com.utils.BitMapImage;
import com.utils.ImageUtils;
import com.utils.Util;

public class TargetGuidedMutation extends MutationFunction {

    private final int[][][] targetRgb;
    private final double mutationPixelProbability;

    public TargetGuidedMutation(
            double mutationProbability,
            double mutationPixelProbability,
            BitMapImage targetImage,
            int height,
            int width) {

        super(mutationProbability);

        if (targetImage == null) {
            throw new IllegalArgumentException(
                    "Target-guided mutation requires a target image");
        }

        if (mutationProbability < 0 || mutationProbability > 1
                || mutationPixelProbability < 0
                || mutationPixelProbability > 1) {
            throw new IllegalArgumentException(
                    "Mutation probabilities must be between 0 and 1");
        }

        this.mutationPixelProbability = mutationPixelProbability;

        // Match the dimensions used by ImageLikenessFitness
        BitMapImage resizedTarget =
                ImageUtils.resize(targetImage, height, width);

        this.targetRgb = resizedTarget.copy().getRgb();
    }

    @Override
    protected IndividualImage mutationAttempt(IndividualImage image) {

        // Preserve original for standard, greedy and no-harm modes
        IndividualImage result = image.copy();

        applyGuidedMutation(result);

        return result;
    }

    // Fast path for children with independent pixel arrays
    public IndividualImage mutateFreshChild(IndividualImage child) {

        if (greedy || doNoHarm) {
            return mutate(child);
        }

        if (Util.rng.nextDouble() >= mutationProbability) {
            return child;
        }

        applyGuidedMutation(child);

        return child;
    }

    private void applyGuidedMutation(IndividualImage individual) {

        int[][][] rgb = individual.getImage().getRgb();

        if (rgb.length != targetRgb.length
                || rgb[0].length != targetRgb[0].length) {
            throw new IllegalArgumentException(
                    "Image dimensions do not match target");
        }

        for (int y = 0; y < rgb.length; y++) {
            for (int x = 0; x < rgb[y].length; x++) {

                int[] pixel = rgb[y][x];
                int[] target = targetRgb[y][x];

                // Measure how incorrect this pixel is
                int error =
                        Math.abs(pixel[0] - target[0])
                                + Math.abs(pixel[1] - target[1])
                                + Math.abs(pixel[2] - target[2]);

                // Never modify an exact match
                if (error == 0) {
                    continue;
                }

                // Higher-error pixels get a greater
                // probability of mutation
                double errorRatio = error / 765.0;

                double probability = Math.min(
                        1.0,
                        mutationPixelProbability
                                * (0.25 + 1.75 * errorRatio)
                );

                if (Util.rng.nextDouble() >= probability) {
                    continue;
                }

                // Move 25%-65% towards the target colour
                double strength =
                        0.25 + Util.rng.nextDouble() * 0.40;

                for (int c = 0; c < 3; c++) {
                    int difference = target[c] - pixel[c];

                    pixel[c] = (int) Math.round(
                            pixel[c] + difference * strength
                    );
                }
            }
        }
    }
}
