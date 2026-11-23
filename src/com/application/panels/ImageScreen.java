package com.application.panels;

import com.GA.GeneticAlgorithm;
import com.utils.BitMapImage;

import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class ImageScreen extends JPanel {

    // The canvas used to display the currently selected image.
    public static DrawingPanel drawingPanel;

    // Image display settings. Upscaling makes the small bitmap easier to view.
    public static final boolean UPSCALE = true;
    public static int UPSCALE_FACTOR = 6;

    // Default dimensions used when creating and painting the image.
    public static int currentImageHeight = 100;
    public static int currentImageWidth = 133;

    // Shared application state for the displayed image and genetic algorithm.
    public static BitMapImage currentImage;
    public static GeneticAlgorithm currentGA;
    public static boolean halt;

    // Store previous image copies so user edits can be undone or redone.
    public static final int MAX_UNDO_HISTORY = 50; // TODO get moved to a config file
    private static final Deque<BitMapImage> undoHistory = new ArrayDeque<>();
    private static final Deque<BitMapImage> redoHistory = new ArrayDeque<>();
    public static final List<Runnable> historyListeners = new ArrayList<>();

    // A single image screen is shared by the application.
    private static final ImageScreen instance = new ImageScreen();

    public static ImageScreen getInstance() {
        return instance;
    }

    private static BitMapImage copyImage(BitMapImage image) {
        return image == null ? null : image.copy();
    }

    private static List<BitMapImage> copyImages(Iterable<BitMapImage> images) {
        List<BitMapImage> copies = new ArrayList<>();
        for (BitMapImage image : images) {
            copies.add(copyImage(image));
        }
        return copies;
    }

    // Record a new edit by saving the current image before displaying the new one.
    public static void setImage(BitMapImage image) {
        if (image == null) {
            return;
        }

        if (currentImage != null) {
            // Keep an independent copy so future edits cannot change history.
            undoHistory.push(currentImage.copy());
            while(undoHistory.size() > MAX_UNDO_HISTORY) {
                // Discard the oldest state when the history limit is reached.
                undoHistory.removeLast();
            }
        }

        // A new edit creates a new path, so older redo states are no longer valid.
        redoHistory.clear();
        displayImage(image);
    }

    public static void showGAGeneration(BitMapImage image) {
        if (image == null) {
            return;
        }
        clearHistory();
        displayImage(image);
    }

    public static void clearHistory() {
        // GA generations and other reset points should not leave old edit states.
        undoHistory.clear();
        redoHistory.clear();
        notifyHistoryListeners();
    }

    // Simple function to display/re-display an image
    public static void displayImage(BitMapImage image) {
        currentImage = image.copy();
        updateCanvasDimensions();
        redraw();
    }

    public static void addHistoryListener(Runnable listener) {
        historyListeners.add(listener);
    }

    private static void notifyHistoryListeners() {
        for (Runnable listener : historyListeners) {
            listener.run();
        }
    }

    public static boolean canUndo() {
        // Undo is available only when a previous image state exists.
        return currentImage != null && !undoHistory.isEmpty();
    }

    public static boolean canRedo() {
        // Redo is available only when an undone image state exists.
        return currentImage != null && !redoHistory.isEmpty();
    }

    public record ProjectState(
            BitMapImage currentImage,
            List<BitMapImage> undoHistory,
            List<BitMapImage> redoHistory,
            int upscaleFactor) {
    }

    // Create a detached snapshot for ProjectFile. Each image is copied so
    // later edits cannot change the state that is being saved.
    public static ProjectState captureProjectState() {
        return new ProjectState(
                copyImage(currentImage),
                copyImages(undoHistory),
                copyImages(redoHistory),
                UPSCALE_FACTOR);
    }

    // Replace the editor state after ProjectFile has completely read and
    // validated a project. Restoring through displayImage also refreshes the
    // canvas dimensions and redraws the loaded image.
    public static void restoreProjectState(ProjectState state) {
        if (state == null || state.upscaleFactor() <= 0) {
            throw new IllegalArgumentException("Project state is invalid");
        }
        if (state.currentImage() == null) {
            throw new IllegalArgumentException("Project must contain a current image");
        }
        if (currentGA != null) {
            throw new IllegalStateException(
                    "Reset the genetic algorithm before opening a project");
        }

        undoHistory.clear();
        undoHistory.addAll(copyImages(state.undoHistory()));
        redoHistory.clear();
        redoHistory.addAll(copyImages(state.redoHistory()));
        UPSCALE_FACTOR = state.upscaleFactor();
        displayImage(state.currentImage());
        notifyHistoryListeners();
    }

    /**
     * Resize the displayed image while keeping GA populations dimensionally
     * consistent. A configured GA must be reset before its target image can be
     * resized.
     */
    public static void resizeCurrentImage(int width, int height) {
        resizeCurrentImage(width, height, UPSCALE_FACTOR);
    }

    /**
     * Resize the displayed image and update the canvas scale factor together.
     */
    public static void resizeCurrentImage(int width, int height, int upscaleFactor) {
        if (currentImage == null) {
            throw new IllegalStateException("There is no image to resize");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Image dimensions must be greater than zero");
        }
        if (upscaleFactor <= 0) {
            throw new IllegalArgumentException("Upscale factor must be greater than zero");
        }
        if (currentGA != null) {
            throw new IllegalStateException("Reset the genetic algorithm before resizing the image");
        }

        UPSCALE_FACTOR = upscaleFactor;
        setImage(com.utils.ImageUtils.resize(currentImage, height, width));
    }

    /**
     * Change only the display scale without changing the logical image dimensions.
     */
    public static void setUpscaleFactor(int upscaleFactor) {
        if (upscaleFactor <= 0) {
            throw new IllegalArgumentException("Upscale factor must be greater than zero");
        }

        UPSCALE_FACTOR = upscaleFactor;
        if (currentImage != null) {
            updateCanvasDimensions();
            redraw();
        }
    }

    // Move the current image to redo, then restore the latest undo state.
    public static void undo() {
        if(canUndo()) {
            redoHistory.push(currentImage.copy());
            displayImage(undoHistory.pop());
        }
    }

    // Move the current image back to undo, then reapply the latest redo state.
    public static void redo() {
        if(canRedo()) {
            undoHistory.push(currentImage.copy());
            displayImage(redoHistory.pop());
        }
    }

    private static void updateCanvasDimensions() {
        currentImageHeight = currentImage.getHeight();
        currentImageWidth = currentImage.getWidth();
        if (drawingPanel != null) {
            drawingPanel.resizeCanvas(currentImageWidth, currentImageHeight);
            drawingPanel.clearCanvas();
        }
    }

    public ImageScreen() {
        // Use a border layout to position the main split-pane in the window.
        super(new BorderLayout());

        // Build the controls on the left and the image canvas in the centre.
        JPanel leftPanel = LeftSidebar.getInstance();
        drawingPanel = new DrawingPanel(currentImageHeight, currentImageWidth);

        // Build the controls on the right.
        JPanel rightPanel = RightSidebar.getInstance();

        // Nest two horizontal split panes to create left, centre, and right sections.
        JSplitPane splitLeftCenter = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, drawingPanel);
        splitLeftCenter.setResizeWeight(0.10);
        JSplitPane splitAll = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, splitLeftCenter, rightPanel);
        splitAll.setResizeWeight(0.85);

        // Add the complete three-section layout to this panel.
        add(splitAll, BorderLayout.CENTER);
    }

    // Draw one logical bitmap pixel, scaling it when upscaling is enabled.
    public static void drawPixel(int x, int y, Color color) {
        if(ImageScreen.UPSCALE) {
            for(int xc = x*ImageScreen.UPSCALE_FACTOR; xc < x*ImageScreen.UPSCALE_FACTOR + ImageScreen.UPSCALE_FACTOR; xc++)
                for(int yc = y*ImageScreen.UPSCALE_FACTOR; yc < y*ImageScreen.UPSCALE_FACTOR + ImageScreen.UPSCALE_FACTOR; yc++) {
                    ImageScreen.drawingPanel.setPixel(xc, yc, color);
                }
        }
        else
            ImageScreen.drawingPanel.setPixel(x, y, color);
    }

    // Refresh the canvas using the current application image.
    public static void redraw() {
        paintImage(ImageScreen.currentImage);
    }

    // Convert every bitmap RGB value into a displayed canvas pixel.
    private static void paintImage(BitMapImage image) {
        if (image == null || drawingPanel == null) {
            return;
        }
        int[][][] bitmap = image.getRgb();
        for(int y = 0; y < image.getHeight(); y++) {
            for(int x = 0; x < image.getWidth(); x++) {
                drawPixel(x, y, new Color(bitmap[y][x][0], bitmap[y][x][1], bitmap[y][x][2]));
            }
        }
    }


}
