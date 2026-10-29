package com.application.panels;

import com.API.FilterConnector;
import com.API.GenerationConnector;
import com.GA.ImageGenerator;
import com.GA.generation.RandomColorGeneration;
import com.utils.ImageUtils;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class LeftSidebar extends JPanel {

    // Singleton pattern
    private static final LeftSidebar instance = new LeftSidebar();

    public static LeftSidebar getInstance() {
        return instance;
    }

    private boolean remote = false;

    // Buttons moved out for visibility customisation
    private final JButton generateRandom;
    private final JButton generateColour;
    private final JButton filterGrayscale;
    private final JButton filterSmoothSoft;
    private final JButton filterSmoothMedium;
    private final JButton filterSmoothHard;
    private final JButton filterInvert;
    private final JButton redRebalance;
    private final JButton greenRebalance;
    private final JButton blueRebalance;
    private final JButton btnRedOntoGreen;
    private final JButton btnGreenOntoBlue;
    private final JButton btnBlueOntoRed;
    private final JButton btnHueOntoSaturation;
    private final JButton btnSaturationOntoLightness;
    private final JButton btnLightnessOntoHue;

    private final JButton undoButton;
    private final JButton redoButton;
    private final JButton resizeImage;

    public LeftSidebar() {
        super();

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        undoButton = new JButton("Undo");
        undoButton.addActionListener(e -> ImageScreen.undo());
        redoButton = new JButton("Redo");
        redoButton.addActionListener(e -> ImageScreen.redo());

        resizeImage = new JButton("Resize Image");
        resizeImage.addActionListener(e -> showResizeDialog());

        JLabel lblGeneration = new JLabel("Generation");
        generateRandom = new JButton("Generate Random");
        generateRandom.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(GenerationConnector.requestGeneration(GenerationConnector.RANDOM_BITMAP, ImageScreen.currentImageHeight, ImageScreen.currentImageWidth));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageGenerator.randomPixels(ImageScreen.currentImageHeight, ImageScreen.currentImageWidth));
                }
            }
        });

        generateColour = new JButton("Generate Colour");
        generateColour.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(GenerationConnector.requestGeneration(GenerationConnector.RANDOM_COLOUR, ImageScreen.currentImageHeight, ImageScreen.currentImageWidth));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage((new RandomColorGeneration()).generate(ImageScreen.currentImageHeight, ImageScreen.currentImageWidth).getImage());
                }
            }
        });


        JLabel lblFilters = new JLabel("Filters");

        filterGrayscale = new JButton("Grayscale");
        filterGrayscale.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_GRAYSCALE, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.grayscale(ImageScreen.currentImage));
                }
            }
        });

        filterSmoothSoft = new JButton("Smooth (soft)");
        filterSmoothSoft.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_SMOOTH_SOFT, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.smoothFilter(ImageScreen.currentImage, 0.8,  0.025));
                }
            }
        });

        filterSmoothMedium = new JButton("Smooth (medium)");
        filterSmoothMedium.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_SMOOTH_MEDIUM, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.smoothFilter(ImageScreen.currentImage, 0.5,  0.0625));
                }
            }
        });

        filterSmoothHard = new JButton("Smooth (hard)");
        filterSmoothHard.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_SMOOTH_HARD, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.smoothFilter(ImageScreen.currentImage, 0.2,  0.1));
                }
            }
        });

        filterInvert = new JButton("Invert");
        filterInvert.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_INVERT, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.invert(ImageScreen.currentImage));
                }
            }
        });

        redRebalance = new JButton("Rebalance Red");
        redRebalance.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_REBALANCE_RED, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.rgbBalancing(ImageScreen.currentImage, 0.6, 0.2, 0.2));
                }
            }
        });

        greenRebalance = new JButton("Rebalance Green");
        greenRebalance.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_REBALANCE_GREEN, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.rgbBalancing(ImageScreen.currentImage, 0.2, 0.6, 0.2));
                }
            }
        });

        blueRebalance = new JButton("Rebalance Blue");
        blueRebalance.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.FILTER_REBALANCE_BLUE, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.rgbBalancing(ImageScreen.currentImage, 0.2, 0.2, 0.6));
                }
            }
        });

        JLabel lblProjections = new JLabel("Spectrum Projections");

        btnRedOntoGreen = new JButton("Red -> Green");
        btnRedOntoGreen.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.PROJECTION_RED_GREEN, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.spectralProjection(ImageScreen.currentImage, "Red", "Green"));
                }
            }
        });

        btnGreenOntoBlue = new JButton("Green -> Blue");
        btnGreenOntoBlue.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.PROJECTION_GREEN_BLUE, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.spectralProjection(ImageScreen.currentImage, "Green", "Blue"));
                }
            }
        });

        btnBlueOntoRed = new JButton("Blue -> Red");
        btnBlueOntoRed.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.PROJECTION_BLUE_RED, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.spectralProjection(ImageScreen.currentImage, "Blue", "Red"));
                }
            }
        });

        btnHueOntoSaturation = new JButton("Hue -> Saturation (red)");
        btnHueOntoSaturation.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.PROJECTION_HUE_SATURATION, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.spectralProjection(ImageScreen.currentImage, "Hue", "Saturation"));
                }
            }
        });

        btnSaturationOntoLightness = new JButton("Saturation -> Lightness");
        btnSaturationOntoLightness.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.PROJECTION_SATURATION_LIGHTNESS, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.spectralProjection(ImageScreen.currentImage, "Saturation", "Lightness"));
                }
            }
        });

        btnLightnessOntoHue = new JButton("Lightness -> Hue");
        btnLightnessOntoHue.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if(remote) {
                    try {
                        ImageScreen.setImage(FilterConnector.requestFilter(FilterConnector.PROJECTION_LIGHTNESS_HUE, ImageScreen.currentImage));
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                else {
                    ImageScreen.setImage(ImageUtils.spectralProjection(ImageScreen.currentImage, "Lightness", "Hue"));
                }
            }
        });

        // Generation section
        add(undoButton);
        add(redoButton);
        add(resizeImage);
        add(Box.createVerticalStrut(10));
        add(new JSeparator(SwingConstants.HORIZONTAL));
        add(lblGeneration);
        add(generateRandom);
        add(generateColour);

        // Separator
        add(Box.createVerticalStrut(10));
        add(new JSeparator(SwingConstants.HORIZONTAL));

        // Filter section
        add(lblFilters);
        add(filterGrayscale);
        add(filterSmoothSoft);
        add(filterSmoothMedium);
        add(filterSmoothHard);
        add(filterInvert);
        //leftPanel.add(spectrumMaping);
        add(redRebalance);
        add(greenRebalance);
        add(blueRebalance);

        // Separator
        add(Box.createVerticalStrut(10));
        add(new JSeparator(SwingConstants.HORIZONTAL));

        // Spectrum projection section
        add(lblProjections);
        add(btnRedOntoGreen);
        add(btnGreenOntoBlue);
        add(btnBlueOntoRed);
        add(btnHueOntoSaturation);
        add(btnSaturationOntoLightness);
        add(btnLightnessOntoHue);

        // Center all buttons and labels of the left sidebar
        lblGeneration.setAlignmentX(Component.CENTER_ALIGNMENT);
        undoButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        redoButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        resizeImage.setAlignmentX(Component.CENTER_ALIGNMENT);
        generateRandom.setAlignmentX(Component.CENTER_ALIGNMENT);
        generateColour.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblFilters.setAlignmentX(Component.CENTER_ALIGNMENT);
        filterGrayscale.setAlignmentX(Component.CENTER_ALIGNMENT);
        filterSmoothSoft.setAlignmentX(Component.CENTER_ALIGNMENT);
        filterSmoothMedium.setAlignmentX(Component.CENTER_ALIGNMENT);
        filterSmoothHard.setAlignmentX(Component.CENTER_ALIGNMENT);
        filterInvert.setAlignmentX(Component.CENTER_ALIGNMENT);
        //spectrumMaping.setAlignmentX(Component.CENTER_ALIGNMENT);
        redRebalance.setAlignmentX(Component.CENTER_ALIGNMENT);
        greenRebalance.setAlignmentX(Component.CENTER_ALIGNMENT);
        blueRebalance.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblProjections.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnRedOntoGreen.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnGreenOntoBlue.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnBlueOntoRed.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnHueOntoSaturation.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnSaturationOntoLightness.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLightnessOntoHue.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Set all button widths to full width of the left sidebar
        generateRandom.setMaximumSize(new Dimension(Integer.MAX_VALUE, generateRandom.getPreferredSize().height));
        undoButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, undoButton.getPreferredSize().height));
        redoButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, redoButton.getPreferredSize().height));
        resizeImage.setMaximumSize(new Dimension(Integer.MAX_VALUE, resizeImage.getPreferredSize().height));
        generateColour.setMaximumSize(new Dimension(Integer.MAX_VALUE, generateColour.getPreferredSize().height));
        filterGrayscale.setMaximumSize(new Dimension(Integer.MAX_VALUE, filterGrayscale.getPreferredSize().height));
        filterSmoothSoft.setMaximumSize(new Dimension(Integer.MAX_VALUE, filterSmoothSoft.getPreferredSize().height));
        filterSmoothMedium.setMaximumSize(new Dimension(Integer.MAX_VALUE, filterSmoothMedium.getPreferredSize().height));
        filterSmoothHard.setMaximumSize(new Dimension(Integer.MAX_VALUE, filterSmoothHard.getPreferredSize().height));
        filterInvert.setMaximumSize(new Dimension(Integer.MAX_VALUE, filterInvert.getPreferredSize().height));
        //spectrumMaping.setMaximumSize(new Dimension(Integer.MAX_VALUE, spectrumMaping.getPreferredSize().height));
        redRebalance.setMaximumSize(new Dimension(Integer.MAX_VALUE, redRebalance.getPreferredSize().height));
        greenRebalance.setMaximumSize(new Dimension(Integer.MAX_VALUE, greenRebalance.getPreferredSize().height));
        blueRebalance.setMaximumSize(new Dimension(Integer.MAX_VALUE, blueRebalance.getPreferredSize().height));
        // lblProjections.setMaximumSize(new Dimension(Integer.MAX_VALUE, lblProjections.getPreferredSize().height));
        btnRedOntoGreen.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnRedOntoGreen.getPreferredSize().height));
        btnGreenOntoBlue.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnGreenOntoBlue.getPreferredSize().height));
        btnBlueOntoRed.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnBlueOntoRed.getPreferredSize().height));
        btnHueOntoSaturation.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnHueOntoSaturation.getPreferredSize().height));
        btnSaturationOntoLightness.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnSaturationOntoLightness.getPreferredSize().height));
        btnLightnessOntoHue.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnLightnessOntoHue.getPreferredSize().height));
    }

    private void showResizeDialog() {
        if (ImageScreen.currentImage == null) {
            showResizeError("There is no image to resize.");
            return;
        }

        JTextField widthField = new JTextField(String.valueOf(ImageScreen.currentImage.getWidth()), 8);
        JTextField heightField = new JTextField(String.valueOf(ImageScreen.currentImage.getHeight()), 8);
        JTextField scaleField = new JTextField(String.valueOf(ImageScreen.UPSCALE_FACTOR), 8);
        JPanel fields = new JPanel(new GridLayout(3, 2, 5, 5));
        fields.add(new JLabel("Width:"));
        fields.add(widthField);
        fields.add(new JLabel("Height:"));
        fields.add(heightField);
        fields.add(new JLabel("Scale factor:"));
        fields.add(scaleField);

        int result = JOptionPane.showConfirmDialog(
                this, fields, "Resize Image", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        final int width;
        final int height;
        final int scale;
        try {
            width = Integer.parseInt(widthField.getText().trim());
            height = Integer.parseInt(heightField.getText().trim());
            scale = Integer.parseInt(scaleField.getText().trim());
            if (width <= 0 || height <= 0 || scale <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            showResizeError("Width, height, and scale factor must be positive whole numbers.");
            return;
        }

        try {
            ImageScreen.resizeCurrentImage(width, height, scale);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showResizeError(ex.getMessage());
        }
    }

    private void showResizeError(String message) {
        JOptionPane.showMessageDialog(this, message, "Unable to resize image",
                JOptionPane.ERROR_MESSAGE);
    }

    public void setRemote(boolean remote) {
        if (remote) {
            generateRandom.setVisible(true);
            generateColour.setVisible(true);
            filterGrayscale.setVisible(true);
            filterSmoothSoft.setVisible(true);
            filterSmoothMedium.setVisible(true);
            filterSmoothHard.setVisible(true);
            filterInvert.setVisible(true);
            redRebalance.setVisible(true);
            greenRebalance.setVisible(true);
            blueRebalance.setVisible(true);
            btnRedOntoGreen.setVisible(true);
            btnGreenOntoBlue.setVisible(true);
            btnBlueOntoRed.setVisible(true);
            btnHueOntoSaturation.setVisible(true);
            btnSaturationOntoLightness.setVisible(true);
            btnLightnessOntoHue.setVisible(true);
            this.remote = true;
        } else {
            generateRandom.setVisible(true);
            generateColour.setVisible(true);
            filterGrayscale.setVisible(true);
            filterSmoothSoft.setVisible(true);
            filterSmoothMedium.setVisible(true);
            filterSmoothHard.setVisible(true);
            filterInvert.setVisible(true);
            redRebalance.setVisible(true);
            greenRebalance.setVisible(true);
            blueRebalance.setVisible(true);
            btnRedOntoGreen.setVisible(true);
            btnGreenOntoBlue.setVisible(true);
            btnBlueOntoRed.setVisible(true);
            btnHueOntoSaturation.setVisible(true);
            btnSaturationOntoLightness.setVisible(true);
            btnLightnessOntoHue.setVisible(true);
            this.remote = false;
        }
    }
    public boolean isRemote() {
        return remote;
    }


}
