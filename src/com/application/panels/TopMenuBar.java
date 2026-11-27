package com.application.panels;

import com.utils.BitMapImage;
import com.utils.ImageRW;
import com.utils.ProjectFile;

import com.GA.IndividualImage;
import com.utils.GifExporter;
import java.util.List;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;

public class TopMenuBar extends JMenuBar {
    private static final TopMenuBar instance = new TopMenuBar();

    public static TopMenuBar getInstance() {
        return instance;
    }

    private TopMenuBar() {
        super();

        // Two tabs File and Edit
        JMenu fileMenu = new JMenu("File");
        JMenu editMenu = new JMenu("Edit");

        fileMenu.setMnemonic(KeyEvent.VK_F);
        editMenu.setMnemonic(KeyEvent.VK_E);

        int shortcutKeyMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        // FILE
        JMenuItem loadItem = new JMenuItem("Load Image");
        JMenuItem saveItem = new JMenuItem("Save Image");
        JMenuItem openProjectItem = new JMenuItem("Open Project");
        JMenuItem saveProjectItem = new JMenuItem("Save Project");
        JMenuItem exportGifItem = new JMenuItem("Export GIF");

        loadItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcutKeyMask));
        loadItem.addActionListener(e -> loadImageFromFile());

        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcutKeyMask));
        saveItem.addActionListener(e -> saveImageToFile());
        exportGifItem.addActionListener(e -> exportGif());
        openProjectItem.addActionListener(e -> openProject());
        saveProjectItem.addActionListener(e -> saveProject());

        fileMenu.add(openProjectItem);
        fileMenu.add(saveProjectItem);
        fileMenu.addSeparator();
        fileMenu.add(loadItem);
        fileMenu.add(saveItem);
        fileMenu.addSeparator();
        fileMenu.add(exportGifItem);

        // EDIT
        JMenuItem undoItem = new JMenuItem("Undo");
        JMenuItem redoItem = new JMenuItem("Redo");

        undoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcutKeyMask));
        undoItem.addActionListener(e -> ImageScreen.undo());

        redoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, shortcutKeyMask));
        redoItem.addActionListener(e -> ImageScreen.redo());

        editMenu.add(undoItem);
        editMenu.add(redoItem);

        add(fileMenu);
        add(editMenu);

        setVisible(false);
    }

    private void exportGif() {
        GAGenerationsPanel gaPanel = GAGenerationsPanel.getInstance();
        if(gaPanel.isGaRunning()) {
            showErrorWindow("Export failed!", "Please stop the GA or wait for it to finish");
            return;
        }

        List<IndividualImage> gaImages = gaPanel.getGaHistory();
        if(gaImages.isEmpty()) {
            showErrorWindow("Export failed!", "GA is empty");
        }

        JRadioButton everyNthOption = new JRadioButton("Export every nth generation", true);
        JSpinner nSpinner = new JSpinner(new SpinnerNumberModel(1, 1, gaImages.size(), 1));
        JRadioButton specificOption = new JRadioButton("Export specific generations (e.g. 1, 5, 10-20)");
        JTextField generationsField = new JTextField();
        ButtonGroup options = new ButtonGroup();
        options.add(everyNthOption);
        options.add(specificOption);

        Object[] dialogContents = {
                gaImages.size() + " frames available",
                everyNthOption, nSpinner, specificOption,
                generationsField
        };

        int choice = JOptionPane.showConfirmDialog(ApplicationWindow.getInstance(), dialogContents, "Export GIF", JOptionPane.OK_CANCEL_OPTION);
        if(choice !=  JOptionPane.OK_OPTION)
            return;

        List<IndividualImage> frames;
        try {
            if(everyNthOption.isSelected())
                frames = GifExporter.getEveryNth(gaImages, (Integer)nSpinner.getValue());
            else
                frames = GifExporter.pick(gaImages, generationsField.getText());
        } catch(IllegalArgumentException e) {
            showErrorWindow("Export failed!", e.getMessage());
            return;
        }

        JFileChooser chooser = new JFileChooser(new File(System.getProperty("user.dir")));
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("GIF", "gif"));

        if(chooser.showSaveDialog(ApplicationWindow.getInstance()) != JFileChooser.APPROVE_OPTION)
            return;

        File file = ensureExtension(chooser.getSelectedFile(), ".gif");
        if(file.exists() && !confirmOverwrite(file))
            return;

        try {

            GifExporter.saveAsGif(
                    frames.stream()
                            .map(IndividualImage::getImage)
                            .toList(),
                    file,
                    100,
                    ImageScreen.UPSCALE_FACTOR
            );

            JOptionPane.showMessageDialog(ApplicationWindow.getInstance(),
                    "Exported " + frames.size() + " frames!");
        } catch(RuntimeException e) {
            showErrorWindow("Export failed!", e.getMessage());
        }
    }

    private JFileChooser createChooser() {
        JFileChooser chooser = new JFileChooser(new File(System.getProperty("user.dir")));
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("PNG", "png"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("JPG", "jpg", "jpeg"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("BMP", "bmp"));

        return chooser;
    }

    private void saveImageToFile() {
        if(ImageScreen.currentImage == null) {
            showErrorWindow("Save Failed", "the image you are trying to save does not exist");
            return;
        }

        JFileChooser chooser = createChooser();
        if(chooser.showSaveDialog(ApplicationWindow.getInstance()) != JFileChooser.APPROVE_OPTION)
            return;

        File file = chooser.getSelectedFile();
        FileNameExtensionFilter filter = (FileNameExtensionFilter) chooser.getFileFilter();
        String format = filter.getExtensions()[0];
        String name = file.getName().toLowerCase();

        boolean hasExtension = false;
        for (String extension : filter.getExtensions()) {
            if (name.endsWith("." + extension)) {
                hasExtension = true;
                break;
            }
        }

        if(!hasExtension)
            file = new File(file.getParentFile(), file.getName() + "." + format);

        if(file.exists()) {
            int overwrite = JOptionPane.showConfirmDialog(
                    ApplicationWindow.getInstance(),
                    file.getName() + " already exists. Would you like to overwrite it?",
                    "Confirm Overwrite",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if(overwrite != JOptionPane.YES_OPTION)
                return;
        }

        try {
            ImageRW.writeImage(ImageScreen.currentImage, format, file.getAbsolutePath());
        } catch (IOException | IllegalArgumentException e) {
            showErrorWindow("Save Failed", "Failed to load image with error: " + e.getMessage());
        }
    }

    public void loadImageFromFile() {
        if(ImageScreen.currentGA != null) {
            showErrorWindow("Load Failed", "Reset the GA before loading a new image");
            return;
        }

        JFileChooser chooser = createChooser();
        chooser.setAcceptAllFileFilterUsed(true);
        if(chooser.showOpenDialog(ApplicationWindow.getInstance()) != JFileChooser.APPROVE_OPTION)
            return;

        String path = chooser.getSelectedFile().getAbsolutePath();
        try {
            BitMapImage loadedImage = ImageRW.readImage(
                    path,
                    ImageScreen.currentImageHeight,
                    ImageScreen.currentImageWidth
            );
            ImageScreen.setImage(loadedImage);
        } catch (IOException | IllegalArgumentException e) {
            showErrorWindow("Load Failed", "Failed to load image with error: " + e.getMessage());
        }
    }

    private void saveProject() {
        System.out.println("Save Project called");
        if (ImageScreen.currentImage == null) {
            showErrorWindow("Save Project Failed", "There is no image to save");
            return;
        }

        JFileChooser chooser = createProjectChooser();
        if (chooser.showSaveDialog(ApplicationWindow.getInstance())
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = ensureExtension(chooser.getSelectedFile(), ".imogene");
        if (file.exists() && !confirmOverwrite(file)) {
            return;
        }

        // ProjectFile saves history and display settings, unlike Save Image,
        // which exports only the current pixels.
        try {
            System.out.println("Saving to: " + file.getAbsolutePath());

            ProjectFile.save(file.toPath());

            System.out.println("Save completed");
        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
            showErrorWindow("Save Project Failed", e.getMessage());
        }
    }

    private void openProject() {
        JFileChooser chooser = createProjectChooser();
        if (chooser.showOpenDialog(ApplicationWindow.getInstance())
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        // ProjectFile validates the complete file before changing ImageScreen.
        try {
            ProjectFile.load(chooser.getSelectedFile().toPath());
        } catch (IOException | IllegalArgumentException e) {
            showErrorWindow("Open Project Failed", e.getMessage());
        }
    }

    private JFileChooser createProjectChooser() {
        JFileChooser chooser = new JFileChooser(new File(System.getProperty("user.dir")));
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter(
                "Imogene Project", "imogene"));
        return chooser;
    }

    private static File ensureExtension(File file, String extension) {
        if (file.getName().toLowerCase().endsWith(extension)) {
            return file;
        }
        return new File(file.getParentFile(), file.getName() + extension);
    }

    private boolean confirmOverwrite(File file) {
        return JOptionPane.showConfirmDialog(
                ApplicationWindow.getInstance(),
                file.getName() + " already exists. Would you like to overwrite it?",
                "Confirm Overwrite",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void showErrorWindow(String title, String message) {
        JOptionPane.showMessageDialog(null, message, title, JOptionPane.ERROR_MESSAGE);
    }
}
