package com.gen;

import com.utils.BitMapImage;

import java.util.Random;

public final class ImageGenerator {

    private static final Random RNG = new Random();

    private ImageGenerator() {
    }

    public static BitMapImage randomPixels(int height, int width) {
        long start = System.currentTimeMillis();
        validateDimensions(height, width);
        int[][][] rgb = new int[height][width][3];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                rgb[y][x][0] = RNG.nextInt(256);
                rgb[y][x][1] = RNG.nextInt(256);
                rgb[y][x][2] = RNG.nextInt(256);
            }
        }
        long end = System.currentTimeMillis();
        System.out.println("Generation took " + (end - start) + " ms");
        return new BitMapImage(rgb);
    }

    public static BitMapImage randomPixelsWithCenter(int width, int height,
                                                      int r, int g, int b) {
        validateDimensions(height, width);
        int[][][] rgb = new int[height][width][3];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                rgb[y][x][0] = (RNG.nextInt(256) + r) / 2;
                rgb[y][x][1] = (RNG.nextInt(256) + g) / 2;
                rgb[y][x][2] = (RNG.nextInt(256) + b) / 2;
            }
        }
        return new BitMapImage(rgb);
    }

    public static BitMapImage randomColour(int height, int width) {
        validateDimensions(height, width);
        int[][][] rgb = new int[height][width][3];
        int r = RNG.nextInt(256);
        int g = RNG.nextInt(256);
        int b = RNG.nextInt(256);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                rgb[y][x][0] = r;
                rgb[y][x][1] = g;
                rgb[y][x][2] = b;
            }
        }
        return new BitMapImage(rgb);
    }

    private static void validateDimensions(int height, int width) {
        if (height <= 0 || width <= 0) {
            throw new IllegalArgumentException("Image dimensions must be positive");
        }
    }
}
