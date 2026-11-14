import com.application.panels.DrawingPanel;
import com.application.panels.ImageScreen;
import com.utils.BitMapImage;
import com.utils.ImageRW;
import com.utils.ProjectFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Deque;

import static org.junit.jupiter.api.Assertions.*;

class UnitTestRunnerTest {

    @TempDir
    Path temporaryDirectory;

    // Reset shared static state before each test so tests remain independent.
    @BeforeEach
    void resetImageHistory() throws Exception {
        Field undoHistory = ImageScreen.class.getDeclaredField("undoHistory");
        Field redoHistory = ImageScreen.class.getDeclaredField("redoHistory");
        undoHistory.setAccessible(true);
        redoHistory.setAccessible(true);
        clearHistory(undoHistory);
        clearHistory(redoHistory);
        ImageScreen.currentImage = null;
        ImageScreen.currentGA = null;
        ImageScreen.UPSCALE_FACTOR = 6;
    }

    // Checks that undo restores the image from before the latest image change.
    @Test
    void undoRestoresPreviousImage() {
        BitMapImage first = image(255, 0, 0);
        ImageScreen.setImage(first);
        ImageScreen.setImage(image(0, 255, 0));

        ImageScreen.undo();

        assertImageEquals(first, ImageScreen.currentImage);
    }

    // Checks that redo reapplies an image after it has been undone.
    @Test
    void redoReappliesUndoneImage() {
        BitMapImage second = image(0, 255, 0);
        ImageScreen.setImage(image(255, 0, 0));
        ImageScreen.setImage(second);
        ImageScreen.undo();

        ImageScreen.redo();

        assertImageEquals(second, ImageScreen.currentImage);
    }

    // Checks that repeated undo and redo operations follow the history order.
    @Test
    void multipleUndoAndRedoOperationsMoveThroughHistoryInOrder() {
        BitMapImage first = image(255, 0, 0);
        BitMapImage second = image(0, 255, 0);
        BitMapImage third = image(0, 0, 255);
        ImageScreen.setImage(first);
        ImageScreen.setImage(second);
        ImageScreen.setImage(third);

        ImageScreen.undo();
        ImageScreen.undo();
        assertImageEquals(first, ImageScreen.currentImage);

        ImageScreen.redo();
        assertImageEquals(second, ImageScreen.currentImage);
        ImageScreen.redo();
        assertImageEquals(third, ImageScreen.currentImage);
    }

    // Checks that a new image change removes any previously available redo state.
    @Test
    void newImageClearsRedoHistory() {
        BitMapImage replacement = image(255, 255, 0);
        ImageScreen.setImage(image(255, 0, 0));
        ImageScreen.setImage(image(0, 255, 0));
        ImageScreen.undo();

        ImageScreen.setImage(replacement);
        ImageScreen.redo();

        assertImageEquals(replacement, ImageScreen.currentImage);
    }

    // Checks defensive copying and that undo/redo are safe with empty history.
    @Test
    void setImageCopiesInputAndBoundaryOperationsAreNoOps() {
        BitMapImage source = image(10, 20, 30);
        ImageScreen.undo();
        ImageScreen.redo();
        ImageScreen.setImage(null);
        ImageScreen.setImage(source);
        source.setPixel(0, 0, 200, 201, 202);

        assertPixelEquals(10, 20, 30, ImageScreen.currentImage);
        BitMapImage beforeBoundaryUndo = ImageScreen.currentImage.copy();
        ImageScreen.undo();
        assertImageEquals(beforeBoundaryUndo, ImageScreen.currentImage);
    }

    // Checks that resizing updates both logical image and displayed canvas dimensions.
    @Test
    void resizingUpdatesLogicalAndDisplayedDimensions() {
        ImageScreen.drawingPanel = new DrawingPanel(2, 3);
        ImageScreen.setImage(image(10, 20, 30));

        ImageScreen.resizeCurrentImage(4, 5);

        assertEquals(4, ImageScreen.currentImage.getWidth());
        assertEquals(5, ImageScreen.currentImage.getHeight());
        assertCanvasDimensions(4 * ImageScreen.UPSCALE_FACTOR, 5 * ImageScreen.UPSCALE_FACTOR);
    }

    // Checks that changing the scale factor changes the displayed canvas without resizing the image.
    @Test
    void changingScaleFactorUpdatesCanvasDimensions() {
        ImageScreen.drawingPanel = new DrawingPanel(2, 3);
        ImageScreen.setImage(image(10, 20, 30));

        ImageScreen.setUpscaleFactor(4);

        assertEquals(1, ImageScreen.currentImage.getWidth());
        assertEquals(1, ImageScreen.currentImage.getHeight());
        assertCanvasDimensions(4, 4);
    }

    // Checks that the combined resize operation applies dimensions and scale factor together.
    @Test
    void resizingWithScaleFactorUpdatesImageAndCanvas() {
        ImageScreen.drawingPanel = new DrawingPanel(2, 3);
        ImageScreen.setImage(image(10, 20, 30));

        ImageScreen.resizeCurrentImage(4, 5, 3);

        assertEquals(4, ImageScreen.currentImage.getWidth());
        assertEquals(5, ImageScreen.currentImage.getHeight());
        assertEquals(3, ImageScreen.UPSCALE_FACTOR);
        assertCanvasDimensions(12, 15);
    }

    // Checks that missing, zero, and negative resize dimensions are rejected.
    @Test
    void resizingRejectsInvalidDimensionsAndMissingImage() {
        assertThrows(IllegalStateException.class, () -> ImageScreen.resizeCurrentImage(4, 5));

        ImageScreen.setImage(image(10, 20, 30));
        assertThrows(IllegalArgumentException.class, () -> ImageScreen.resizeCurrentImage(0, 5));
        assertThrows(IllegalArgumentException.class, () -> ImageScreen.resizeCurrentImage(4, -1));
        assertThrows(IllegalArgumentException.class, () -> ImageScreen.resizeCurrentImage(4, 5, 0));
        assertThrows(IllegalArgumentException.class, () -> ImageScreen.setUpscaleFactor(-1));
    }

    // Checks that the drawing canvas applies the configured upscale factor.
    @Test
    void drawingPanelScalesCanvasDimensions() {
        DrawingPanel panel = new DrawingPanel(7, 11);
        int expectedWidth = 11 * ImageScreen.UPSCALE_FACTOR;
        int expectedHeight = 7 * ImageScreen.UPSCALE_FACTOR;

        assertEquals(expectedWidth, panel.getWidth());
        assertEquals(expectedHeight, panel.getHeight());
        assertEquals(expectedWidth, panel.getPreferredSize().width);
        assertEquals(expectedHeight, panel.getPreferredSize().height);
    }

    // Checks that one logical pixel is rendered as one complete upscaled block.
    @Test
    void drawPixelExpandsLogicalPixel() throws Exception {
        DrawingPanel panel = new DrawingPanel(2, 2);
        ImageScreen.drawingPanel = panel;

        ImageScreen.drawPixel(1, 0, Color.RED);

        BufferedImage canvas = canvasOf(panel);
        int factor = ImageScreen.UPSCALE_FACTOR;
        for (int y = 0; y < factor; y++) {
            for (int x = factor; x < factor * 2; x++) {
                assertEquals(Color.RED.getRGB(), canvas.getRGB(x, y));
            }
        }
        assertTrue(canvas.getRGB(0, 0) != Color.RED.getRGB());
    }

    // Checks that saving an image and loading it again preserves dimensions and RGB values.
    @Test
    void savingAndLoadingImagePreservesImageData() throws IOException {
        BitMapImage original = imageWithTwoPixels();
        Path output = temporaryDirectory.resolve("round-trip.png");

        ImageRW.writeImage(original, "png", output.toString());
        BitMapImage loaded = ImageRW.readImage(output.toString());

        assertTrue(Files.exists(output));
        assertImageEquals(original, loaded);
    }

    // Checks that saving supports requested output dimensions and loading uses those dimensions.
    @Test
    void savingAndLoadingImageWithDimensionsResizesImage() throws IOException {
        BitMapImage original = imageWithTwoPixels();
        Path output = temporaryDirectory.resolve("resized.png");

        ImageRW.writeImage(original, "png", output.toString(), 4, 3);
        BitMapImage loaded = ImageRW.readImage(output.toString());

        assertEquals(4, loaded.getWidth());
        assertEquals(3, loaded.getHeight());
    }

    // Checks that invalid image, format, path, and dimension inputs are rejected.
    @Test
    void savingImageRejectsInvalidInput() {
        Path output = temporaryDirectory.resolve("invalid.png");

        assertThrows(IllegalArgumentException.class,
                () -> ImageRW.writeImage(null, "png", output.toString()));
        assertThrows(IllegalArgumentException.class,
                () -> ImageRW.writeImage(image(1, 2, 3), "png", output.toString(), 0, 1));
        assertThrows(IOException.class,
                () -> ImageRW.writeImage(image(1, 2, 3), "unsupported-format", output.toString()));
    }

    @Test
    void projectRoundTripPreservesImageHistoryAndScale() throws IOException {
        ImageScreen.drawingPanel = new DrawingPanel(1, 1);
        ImageScreen.setImage(image(255, 0, 0));
        ImageScreen.setImage(image(0, 255, 0));
        ImageScreen.undo();
        ImageScreen.setUpscaleFactor(4);

        Path output = temporaryDirectory.resolve("round-trip.imogene");
        ProjectFile.save(output);

        ImageScreen.setImage(image(0, 0, 255));
        ImageScreen.setUpscaleFactor(2);
        ProjectFile.load(output);

        assertPixelEquals(255, 0, 0, ImageScreen.currentImage);
        assertTrue(ImageScreen.canRedo());
        assertEquals(4, ImageScreen.UPSCALE_FACTOR);
        assertEquals(4, ImageScreen.drawingPanel.getWidth());
        assertEquals(4, ImageScreen.drawingPanel.getHeight());

        ImageScreen.redo();
        assertPixelEquals(0, 255, 0, ImageScreen.currentImage);
    }

    // Checks that loading a missing or undecodable file reports an error.
    @Test
    void loadingImageRejectsInvalidFile() throws IOException {
        Path missing = temporaryDirectory.resolve("missing.png");
        Path invalid = temporaryDirectory.resolve("invalid.png");
        Files.write(invalid, new byte[]{1, 2, 3});

        assertThrows(IOException.class, () -> ImageRW.readImage(missing.toString()));
        assertThrows(IOException.class, () -> ImageRW.readImage(invalid.toString()));
    }

    // Creates a one-pixel image with the supplied RGB values for test input.
    private static BitMapImage image(int red, int green, int blue) {
        BitMapImage image = new BitMapImage(1, 1);
        image.setPixel(0, 0, red, green, blue);
        return image;
    }

    // Creates a two-pixel image so save/load tests verify more than one pixel.
    private static BitMapImage imageWithTwoPixels() {
        BitMapImage image = new BitMapImage(2, 1);
        image.setPixel(0, 0, 255, 0, 0);
        image.setPixel(1, 0, 0, 0, 255);
        return image;
    }

    // Compares image dimensions and every RGB channel.
    private static void assertImageEquals(BitMapImage expected, BitMapImage actual) {
        assertNotNull(actual);
        assertEquals(expected.getWidth(), actual.getWidth());
        assertEquals(expected.getHeight(), actual.getHeight());
        for (int y = 0; y < expected.getHeight(); y++) {
            for (int x = 0; x < expected.getWidth(); x++) {
                for (int channel = 0; channel < 3; channel++) {
                    assertEquals(expected.getRgb()[y][x][channel], actual.getRgb()[y][x][channel]);
                }
            }
        }
    }

    // Compares the RGB channels of the first image pixel.
    private static void assertPixelEquals(int red, int green, int blue, BitMapImage actual) {
        assertNotNull(actual);
        assertEquals(red, actual.getRgb()[0][0][0]);
        assertEquals(green, actual.getRgb()[0][0][1]);
        assertEquals(blue, actual.getRgb()[0][0][2]);
    }

    // Verifies the dimensions of the displayed upscaled canvas.
    private static void assertCanvasDimensions(int width, int height) {
        assertNotNull(ImageScreen.drawingPanel);
        assertEquals(width, ImageScreen.drawingPanel.getWidth());
        assertEquals(height, ImageScreen.drawingPanel.getHeight());
    }

    // Exposes the canvas image so its rendered pixels can be inspected.
    private static BufferedImage canvasOf(DrawingPanel panel) throws Exception {
        Field canvas = DrawingPanel.class.getDeclaredField("canvas");
        canvas.setAccessible(true);
        return (BufferedImage) canvas.get(panel);
    }

    // Clears one of the private undo/redo history stacks between tests.
    @SuppressWarnings("unchecked")
    private static void clearHistory(Field history) throws IllegalAccessException {
        ((Deque<BitMapImage>) history.get(null)).clear();
    }

    // Checks that ga output is displayed without creating undo steps
    // while edits mad to a ga image can still be undone back to it
    @Test
    void testGAUndoEdits() {
        BitMapImage generation = image(0,255,0);
        ImageScreen.setImage(image(255, 0, 0));

        ImageScreen.showGAGeneration(generation);
        assertFalse(ImageScreen.canUndo());

        ImageScreen.setImage(image(0,0,255));
        ImageScreen.undo();
        assertImageEquals(generation, ImageScreen.currentImage);
    }
}
