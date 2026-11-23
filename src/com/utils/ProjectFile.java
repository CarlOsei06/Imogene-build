package com.utils;

import com.application.panels.ImageScreen;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes Imogene project files.
 *
 * Project files use a versioned binary format so image history is preserved
 * without depending on an external JSON library.
 *
 * File layout:
 * magic number, format version, upscale factor, current image,
 * undo image list, and redo image list.
 */
public final class ProjectFile {

    // Identifies an Imogene project before we try to read its contents.
    private static final int MAGIC = 0x494D504A; // IMPJ
    // Increment this when the file layout changes incompatibly.
    private static final int VERSION = 1;
    // Limits protect the application from corrupt files declaring huge data sizes.
    private static final int MAX_IMAGES = 1000;
    private static final int MAX_DIMENSION = 10000;

    private ProjectFile() {
    }

    public static void save(Path path) throws IOException {
        // A project must have a destination file.
        if (path == null) {
            throw new IllegalArgumentException("Project path must not be null");
        }

        // Running GA state is not persisted, so require it to be reset first.
        if (ImageScreen.currentGA != null) {
            throw new IllegalStateException(
                    "Reset the genetic algorithm before saving a project");
        }

        // Capture independent copies so later edits cannot change the saved state.
        ImageScreen.ProjectState state = ImageScreen.captureProjectState();

        // Use a buffered binary stream to write the project data efficiently.
        try (DataOutputStream output = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(path)))) {
            // Write the file header so the loader can identify and validate it.
            output.writeInt(MAGIC);
            output.writeInt(VERSION);

            // Preserve how the image was displayed in the editor.
            output.writeInt(state.upscaleFactor());

            // Store the current image and both history stacks.
            writeImage(output, state.currentImage());
            writeImages(output, state.undoHistory());
            writeImages(output, state.redoHistory());
        }
    }

    public static void load(Path path) throws IOException {
        // A project must be loaded from a specific file.
        if (path == null) {
            throw new IllegalArgumentException("Project path must not be null");
        }

        ImageScreen.ProjectState state;
        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(path)))) {
            // Confirm that the file was created by Imogene.
            if (input.readInt() != MAGIC) {
                throw new IOException("Not an Imogene project file");
            }

            // Reject file layouts that this version of Imogene does not support.
            int version = input.readInt();
            if (version != VERSION) {
                throw new IOException("Unsupported Imogene project version: " + version);
            }

            // Restore and validate the display scale saved with the project.
            int upscaleFactor = input.readInt();
            if (upscaleFactor <= 0) {
                throw new IOException("Project contains an invalid upscale factor");
            }

            // Read all project data into temporary objects. The live editor is
            // changed only after the complete file has been validated.
            BitMapImage currentImage = readImage(input);
            List<BitMapImage> undoHistory = readImages(input);
            List<BitMapImage> redoHistory = readImages(input);
            state = new ImageScreen.ProjectState(
                    currentImage, undoHistory, redoHistory, upscaleFactor);
        } catch (EOFException e) {
            // A premature end of file means the project is incomplete.
            throw new IOException("Project file is incomplete", e);
        }

        // Apply the validated state and refresh the editor display and histories.
        ImageScreen.restoreProjectState(state);
    }

    private static void writeImages(DataOutputStream output, List<BitMapImage> images)
            throws IOException {
        // Store the number of images first so the reader knows where this
        // history stack ends and the next section begins.
        output.writeInt(images.size());
        for (BitMapImage image : images) {
            writeImage(output, image);
        }
    }

    private static List<BitMapImage> readImages(DataInputStream input) throws IOException {
        // Read the number of stored images so the history boundary is known.
        int count = input.readInt();
        if (count < 0 || count > MAX_IMAGES) {
            throw new IOException("Project contains an invalid history size");
        }

        List<BitMapImage> images = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            // Reconstruct each image in the history stack.
            images.add(readImage(input));
        }
        return images;
    }

    private static void writeImage(DataOutputStream output, BitMapImage image)
            throws IOException {
        // A presence flag allows this helper to represent a missing image.
        output.writeBoolean(image != null);
        if (image == null) {
            return;
        }

        output.writeInt(image.getWidth());
        output.writeInt(image.getHeight());
        // Pixels are stored row-by-row, with three integer channels per pixel:
        // red, green, and blue.
        int[][][] rgb = image.getRgb();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                for (int channel = 0; channel < 3; channel++) {
                    output.writeInt(rgb[y][x][channel]);
                }
            }
        }
    }

    private static BitMapImage readImage(DataInputStream input) throws IOException {
        // The flag supports optional image values in the file format.
        if (!input.readBoolean()) {
            return null;
        }

        int width = input.readInt();
        int height = input.readInt();
        // Protect against invalid dimensions and excessively large allocations.
        if (width <= 0 || height <= 0
                || width > MAX_DIMENSION || height > MAX_DIMENSION) {
            throw new IOException("Project contains invalid image dimensions");
        }

        int[][][] rgb = new int[height][width][3];
        // Read each pixel row by row, validating every RGB channel.
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int channel = 0; channel < 3; channel++) {
                    int value = input.readInt();
                    if (value < 0 || value > 255) {
                        throw new IOException("Project contains an invalid colour value");
                    }
                    rgb[y][x][channel] = value;
                }
            }
        }
        return new BitMapImage(rgb);
    }
}
