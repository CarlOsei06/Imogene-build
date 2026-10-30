package com.utils;

import com.GA.IndividualImage;
import com.application.Converter;

import javax.imageio.stream.FileImageOutputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class GifExporter {

    public static void saveAsGif(Iterable<IndividualImage> images) {
        saveAsGif(images, 1);
    }

    public static void saveAsGif(Iterable<IndividualImage> images, int scale) {
        try {
            java.nio.file.Files.createDirectories(
                    java.nio.file.Path.of("out")
            );
        } catch (IOException e) {
            throw new RuntimeException("Unable to create output directory", e);
        }
        if (images == null || scale <= 0) {
            throw new IllegalArgumentException("Images and export scale must be valid");
        }
        try {
            ImageOutputStream output = new FileImageOutputStream(
                    new File("out/" + System.currentTimeMillis() + ".gif")
            );

            Converter writer = new Converter(
                    output,
                    BufferedImage.TYPE_INT_RGB,
                    100,
                    true
            );

            for (IndividualImage frame : images) {
                if (frame == null || frame.getImage() == null) {
                    throw new IllegalArgumentException(
                            "GIF frames must contain images"
                    );
                }

                writer.writeToSequence(
                        ImageRW.toBufferedImage(frame.getImage(), scale)
                );
            }

            writer.close();

        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Unable to save GIF: " + e.getMessage(), e);
        }
    }
}
