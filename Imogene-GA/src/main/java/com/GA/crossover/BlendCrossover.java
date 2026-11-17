package com.GA.crossover;

import com.GA.IndividualImage;
import com.utils.BitMapImage;

// crossover function that blends two images together by averaging values of their pixel colours
public class BlendCrossover extends CrossoverFunction {
    @Override
    protected IndividualImage crossoverAttempt(IndividualImage first, IndividualImage second) {
        return weightedCrossoverAttempt(first, second, 0.5, 0.5);
    }

    @Override
    protected IndividualImage weightedCrossoverAttempt(IndividualImage first, IndividualImage second) {
        double firstFitness =  first.getFitness();
        double secondFitness = second.getFitness();

        double firstWeight = firstFitness / (firstFitness + secondFitness);
        double secondWeight = secondFitness / (secondFitness + firstFitness);

        return weightedCrossoverAttempt(first, second, firstWeight, secondWeight);
    }

    protected IndividualImage weightedCrossoverAttempt(IndividualImage first, IndividualImage second, double firstWeight, double secondWeight) {
        int[][][] firstRgb = first.getImage().getRgb();
        int[][][] secondRgb = second.getImage().getRgb();

        int[][][] rgbOut = new int[firstRgb.length][firstRgb[0].length][3];
        for(int i = 0; i < firstRgb.length; i++){
            for(int j = 0; j < firstRgb[0].length; j++){
                for(int k = 0; k < 3; k++) {
                    rgbOut[i][j][k] = (int)Math.round(firstRgb[i][j][k] * firstWeight + secondRgb[i][j][k] * secondWeight);
                }
            }
        }

        return new IndividualImage(new BitMapImage(rgbOut));
    }
}
