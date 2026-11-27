package com.utils;

import javax.imageio.stream.FileImageOutputStream;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;
public class GifExporter {


    public static void saveAsGif(Iterable<BitMapImage> images) {
        saveAsGif(images, 1);
    }

    public static void saveAsGif(Iterable<BitMapImage> images, int scale) {
        try {
            Path directory = Path.of("out");
            Files.createDirectories(directory);

            File output = directory.resolve(
                    System.currentTimeMillis() + ".gif"
            ).toFile();

            saveAsGif(images, output, 100, scale);

        } catch (IOException e) {
            throw new RuntimeException("Unable to create output directory", e);
        }
    }


    public static void saveAsGif(
            Iterable<BitMapImage> images,
            File output,
            int delay,
            int scale
    ) {
        if (output == null) {
            throw new IllegalArgumentException("Output file is required");
        }

        try {
            ImageOutputStream stream =
                    new FileImageOutputStream(output);

            writeGif(images, stream, delay, scale);

        } catch (IOException e) {
            throw new RuntimeException(
                    "Unable to save GIF: " + e.getMessage(), e
            );
        }
    }


    // New method for the web backend.

    public static byte[] encodeGif(
            Iterable<BitMapImage> images,
            int delay,
            int scale
    ) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        ImageOutputStream stream =
                new MemoryCacheImageOutputStream(bytes);

        try {
            // writeGif already closes the stream through Converter.
            writeGif(images, stream, delay, scale);

            return bytes.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Unable to encode GIF: " + e.getMessage(), e
            );
        }
    }


    // Shared encoding logic used by desktop and web.
    private static void writeGif(
            Iterable<BitMapImage> images,
            ImageOutputStream stream,
            int delay,
            int scale
    ) throws IOException {

        if (images == null || delay < 10 || scale <= 0) {
            throw new IllegalArgumentException(
                    "Invalid images, frame delay or scale"
            );
        }

        Iterator<BitMapImage> frames = images.iterator();

        if (!frames.hasNext()) {
            throw new IllegalArgumentException("No images to export");
        }

        Converter writer = new Converter(
                stream,
                BufferedImage.TYPE_INT_RGB,
                delay,
                true
        );

        int width = -1;
        int height = -1;

        try {
            while (frames.hasNext()) {
                BitMapImage frame = frames.next();

                if (frame == null) {
                    throw new IllegalArgumentException(
                            "GIF frames cannot be null"
                    );
                }

                if (width == -1) {
                    width = frame.getWidth();
                    height = frame.getHeight();
                }

                if (frame.getWidth() != width ||
                        frame.getHeight() != height) {
                    throw new IllegalArgumentException(
                            "GIF frames must have matching dimensions"
                    );
                }

                if ((long) width * scale > 65535 ||
                        (long) height * scale > 65535) {
                    throw new IllegalArgumentException(
                            "GIF dimensions exceed the supported limit"
                    );
                }

                writer.writeToSequence(
                        ImageRW.toBufferedImage(frame, scale)
                );
            }
        } finally {
            writer.close();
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