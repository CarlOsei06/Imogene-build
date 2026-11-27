package com.utils;

import com.GA.IndividualImage;
import com.application.Converter;

import javax.imageio.stream.FileImageOutputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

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

        saveAsGif(images, new File("out/" + System.currentTimeMillis() + ".gif"), 100, scale);
    }

    // writes images to given file as looping gif

    /// @param delay how long each frame is shown, in milliseconds
    /// @param scale upscaling factor (1 = original size)
    public static void saveAsGif(Iterable<IndividualImage> images, File output, int delay, int scale) {
        if (images == null || output == null || scale <= 0 || delay <= 0) {
            throw new IllegalArgumentException("Images, output file, delay and export scale must be valid");
        }

        if (output.exists() && !output.delete()) {
            throw new RuntimeException("Unable to overwrite " + output.getName());
        }

        try {
            ImageOutputStream stream = new FileImageOutputStream(output);

            Converter writer = new Converter(
                    stream,
                    BufferedImage.TYPE_INT_RGB,
                    delay,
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

    // get every nth item
    public static <T> List<T> getEveryNth(List<T> items, int n) {
        if (n <= 0)
            throw new IllegalArgumentException("n must be positive");

        List<T> result = new ArrayList<>();
        for (int i = 0; i < items.size(); i += n)
            result.add(items.get(i));

        return result;
    }

    // items at given 1-based position
    // duplicates are removed
    public static <T> List<T> pick(List<T> items, String spec) {
        TreeSet<Integer> indexes = new TreeSet<>();

        for (String part : spec.split(",")) {
            part = part.trim();

            if (part.isEmpty())
                continue;

            String[] range = part.split("-", 2);

            try {
                int from = Integer.parseInt(range[0].trim());

                int to;
                if (range.length == 2)
                    to = Integer.parseInt(range[1].trim());
                else
                    to = from;

                if (from < 1 || to > items.size() || from > to)
                    throw new IllegalArgumentException(part + " is out of range");

                for (int i = from; i <= to; i++)
                    indexes.add(i);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(part + " is out of range");
            }
        }

            if (indexes.isEmpty())
                throw new IllegalArgumentException("Enter at least one generation.");

            List<T> result = new ArrayList<>();
            for (int i : indexes)
                result.add(items.get(i - 1));

            return result;
        }
}