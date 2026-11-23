package com.utils;

public class BitMapImage {
    private int width;
    private int height;
    private int[][][] rgb;

    public BitMapImage(int width, int height) {
        validateDimensions(width, height);
        this.width = width;
        this.height = height;
        rgb = new int[height][width][3];
    }

    public BitMapImage(int[][][] rgb) {
        validatePixels(rgb);
        this.width = rgb[0].length;
        this.height = rgb.length;
        this.rgb = rgb;
    }

    public BitMapImage copy() {
        int[][][] copiedRgb = new int[height][width][];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                copiedRgb[y][x] = rgb[y][x].clone();
            }
        }

        return new BitMapImage(copiedRgb);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /**
     * Resets the image to black
     */
    public void resetImage() {
        rgb = new int[rgb.length][rgb[0].length][3];
    }

    /**
     * Sets the image dimensions and resets the image to black
     */
    public void resetImage(int width, int height) {
        validateDimensions(width, height);
        this.width = width;
        this.height = height;
        rgb = new int[height][width][3];
    }

    /**
     * Sets the RGB values for a specified pixel
     */
    public void setPixel(int x, int y, int r, int g, int b) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IndexOutOfBoundsException("Pixel coordinates are outside the image");
        }
        validateChannel(r);
        validateChannel(g);
        validateChannel(b);
        rgb[y][x][0] = r;
        rgb[y][x][1] = g;
        rgb[y][x][2] = b;
    }

    public int[][][] getRgb() {
        return rgb;
    }

    public void setRgb(int[][][] rgb) {
        validatePixels(rgb);
        this.rgb = rgb;
        this.height = rgb.length;
        this.width = rgb[0].length;
    }

    private static void validateDimensions(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Image dimensions must be greater than zero");
        }
    }

    private static void validatePixels(int[][][] pixels) {
        if (pixels == null || pixels.length == 0 || pixels[0] == null || pixels[0].length == 0) {
            throw new IllegalArgumentException("Image pixels must not be empty");
        }
        int width = pixels[0].length;
        for (int y = 0; y < pixels.length; y++) {
            if (pixels[y] == null || pixels[y].length != width) {
                throw new IllegalArgumentException("Image pixels must be rectangular");
            }
            for (int x = 0; x < width; x++) {
                if (pixels[y][x] == null || pixels[y][x].length != 3) {
                    throw new IllegalArgumentException("Each pixel must contain exactly three channels");
                }
                for (int channel : pixels[y][x]) {
                    validateChannel(channel);
                }
            }
        }
    }

    private static void validateChannel(int channel) {
        if (channel < 0 || channel > 255) {
            throw new IllegalArgumentException("RGB channels must be between 0 and 255");
        }
    }

}
