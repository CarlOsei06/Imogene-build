package com.utils;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class ImageRW {

    public static BufferedImage toBufferedImage(BitMapImage image) {
        return toBufferedImage(image, 1);
    }

    public static BufferedImage toBufferedImage(BitMapImage image, int scale) {
        if (image == null || scale <= 0) {
            throw new IllegalArgumentException("Image and scale must be valid");
        }
        int[][][] pixels = image.getRgb();
        int height = image.getHeight();
        int width = image.getWidth();
        int scaledHeight = height * scale;
        int scaledWidth = width * scale;

        BufferedImage img = new BufferedImage(scaledWidth, scaledHeight, BufferedImage.TYPE_INT_RGB);

        // Fill in the pixels
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = pixels[y][x][0];
                int g = pixels[y][x][1];
                int b = pixels[y][x][2];
                int rgb = (r << 16) | (g << 8) | b;

                // Fill a scale×scale block with this color
                for (int dy = 0; dy < scale; dy++) {
                    for (int dx = 0; dx < scale; dx++) {
                        img.setRGB(x * scale + dx, y * scale + dy, rgb);
                    }
                }

                //img.setRGB(x, y, rgb);
            }
        }

        return img;
    }

    public static BitMapImage readImage(String path) throws IOException {
        BufferedImage img = ImageIO.read(new File(path));
        if (img == null) {
            throw new IOException("Unable to decode image: " + path);
        }
        int height = img.getHeight();
        int width = img.getWidth();
        int[][][] pixels = new int[height][width][3];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = img.getRGB(x, y);
                pixels[y][x][0] = (rgb >> 16) & 0xFF; // Red
                pixels[y][x][1] = (rgb >> 8) & 0xFF;  // Green
                pixels[y][x][2] = rgb & 0xFF;         // Blue
            }
        }

        return new BitMapImage(pixels);
    }

    public static BitMapImage readImage(String path, int height, int width) throws IOException {
        return ImageUtils.resize(readImage(path), height, width);
    }

    public static void writeImage(BitMapImage image, String format, String outputPath) throws IOException {
        if (image == null) {
            throw new IllegalArgumentException("Image must be valid");
        }
        writeImage(image, format, outputPath, image.getWidth(), image.getHeight());
    }

    public static void writeImage(BitMapImage image, String format, String outputPath,
                                  int width, int height) throws IOException {
        if (image == null || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Image and export dimensions must be valid");
        }
        BufferedImage output = toBufferedImage(ImageUtils.resize(image, height, width), 1);
        if (!ImageIO.write(output, format, new File(outputPath))) {
            throw new IOException("No image writer found for format: " + format);
        }
    }

}
