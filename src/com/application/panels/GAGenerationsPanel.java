package com.application.panels;

import com.GA.GeneticAlgorithm;
import com.utils.BitMapImage;
import com.utils.GifExporter;
import com.utils.ImageUtils;
import com.API.GAConnector;
import java.io.IOException;
import com.GA.IndividualImage;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.function.Function;

public class GAGenerationsPanel extends JPanel {

    public static int generationsRunning;
    public static int currentGenerationNumber;
    public static String status;
    public static JLabel statusLabel;

    // Singleton pattern
    private static final GAGenerationsPanel instance = new GAGenerationsPanel();

    public static GAGenerationsPanel getInstance() {
        return instance;
    }

    private final List<IndividualImage> remoteBestImages = new ArrayList<>();

    public void clearRemoteHistory() {
        remoteBestImages.clear();
    }

    private GAGenerationsPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        JLabel lblGenerations = new JLabel("Generations");
        JTextField txtGenerations = new JTextField();
        JButton btnRun = new JButton("Run");
        JButton btnHalt = new JButton("Halt");
        JButton btnReset = new JButton("Reset");
        JButton btnApplySmoothing = new JButton("Apply Smoothing");
        JButton btnSaveAsGif = new JButton("Save as GIF");
        btnSaveAsGif.setEnabled(false);
        btnRun.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int generations;
                try {
                    generations = Integer.parseInt(txtGenerations.getText());
                }
                catch (NumberFormatException ex) {
                    System.out.println("Can't interpret \"" + txtGenerations.getText() + "\" as an integer");
                    return;
                }
                ImageScreen.halt = false;
                btnRun.setEnabled(false);
                btnSaveAsGif.setEnabled(false);
                btnHalt.setEnabled(true);
                btnReset.setEnabled(false);
                btnApplySmoothing.setEnabled(false);
                generationsRunning = generations;
                com.GA.GeneticAlgorithm ga = ImageScreen.currentGA;
                boolean remote = LeftSidebar.getInstance().isRemote();
                new Thread(() -> {
                    status = "Running";
                    SwingUtilities.invokeLater(() -> updateStatusString());

                    for (int i = 0; i < generations; i++) {

                        if (ImageScreen.halt) break;

                        currentGenerationNumber = i + 1;
                        SwingUtilities.invokeLater(() -> updateStatusString());

                        try {
                            BitMapImage image;

                            if (remote) {
                                // Execute GA on backend
                                image = GAConnector.requestStep();

                                // Save the returned image for GIF export
                                remoteBestImages.add(new IndividualImage(image));

                            } else {
                                ga.gaStep();
                                image = ga.best.getLast().getImage();
                            }

                            SwingUtilities.invokeLater(() -> {
                                if (!ImageScreen.halt &&
                                        (remote || ImageScreen.currentGA == ga)) {
                                    ImageScreen.showGAGeneration(image);
                                }
                            });

                        } catch (Exception ex) {
                            ex.printStackTrace();
                            ImageScreen.halt = true;

                            SwingUtilities.invokeLater(() ->
                                    JOptionPane.showMessageDialog(
                                            GAGenerationsPanel.this,
                                            "GA generation failed: " + ex.getMessage(),
                                            "GA Error",
                                            JOptionPane.ERROR_MESSAGE
                                    )
                            );

                            break;
                        }
                    }

                    boolean halted = ImageScreen.halt;

                    SwingUtilities.invokeLater(() -> {
                        btnRun.setEnabled(true);
                        btnHalt.setEnabled(false);
                        btnReset.setEnabled(true);
                        btnSaveAsGif.setEnabled(true);

                        btnApplySmoothing.setEnabled(true);
                        btnSaveAsGif.setEnabled(
                                remote ? !remoteBestImages.isEmpty() : !ga.best.isEmpty()
                        );

                        status = halted ? "Stopped" : "Finished";
                        updateStatusString();
                    });
                    //ga.finished = true; // TODO: no longer needed
                }).start();
            }
        });

        btnHalt.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                status = "Stopping...";
                updateStatusString();
                ImageScreen.halt = true;
                btnHalt.setEnabled(false);
                btnReset.setEnabled(false);
                btnApplySmoothing.setEnabled(false);
            }
        });
        btnHalt.setEnabled(false);

        btnReset.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                remoteBestImages.clear();
                btnSaveAsGif.setEnabled(false);
                ImageScreen.halt = true;
                ImageScreen.currentGA = null;
                RightSidebar.layout.show(RightSidebar.getInstance(), "GA Params");
            }
        });

        btnApplySmoothing.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (LeftSidebar.getInstance().isRemote()) {

                    btnApplySmoothing.setEnabled(false);

                    new SwingWorker<BitMapImage, Void>() {

                        @Override
                        protected BitMapImage doInBackground() throws Exception {
                            return GAConnector.requestSmooth();
                        }

                        @Override
                        protected void done() {
                            btnApplySmoothing.setEnabled(true);

                            try {
                                ImageScreen.showGAGeneration(get());
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(
                                        GAGenerationsPanel.this,
                                        "Remote smoothing failed: " + ex.getMessage(),
                                        "GA Error",
                                        JOptionPane.ERROR_MESSAGE
                                );
                            }
                        }
                    }.execute();

                    return;
                }
                GeneticAlgorithm ga = ImageScreen.currentGA;

                // Apply smoothing to the current population
                ga.applyToAll(image ->
                        ImageUtils.smoothFilter(image, 0.8, 0.025)
                );

                // Find the best image after smoothing
                IndividualImage best = ga.population[0];

                for (int i = 1; i < ga.population.length; i++) {
                    if (ga.population[i].getFitness() > best.getFitness()) {
                        best = ga.population[i];
                    }
                }

                BitMapImage smoothedImage = best.getImage();

                // Display the smoothed image
                ImageScreen.showGAGeneration(smoothedImage);
            }
        });


        btnSaveAsGif.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

                try {
                    if (LeftSidebar.getInstance().isRemote()) {

                        if (remoteBestImages.isEmpty()) {
                            JOptionPane.showMessageDialog(
                                    GAGenerationsPanel.this,
                                    "No generated images available to export."
                            );
                            return;
                        }

                        // Export the images received from the backend
                        GifExporter.saveAsGif(remoteBestImages);

                    } else {

                        // Existing local functionality
                        GifExporter.saveAsGif(ImageScreen.currentGA.best);
                    }

                    JOptionPane.showMessageDialog(
                            GAGenerationsPanel.this,
                            "GIF exported successfully!"
                    );

                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            GAGenerationsPanel.this,
                            "GIF export failed: " + ex.getMessage(),
                            "Export Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        });


        statusLabel = new JLabel("GA has been initialised");

        add(lblGenerations);
        add(txtGenerations);
        add(btnRun);
        add(btnHalt);
        add(btnReset);
        add(btnApplySmoothing);
        add(btnSaveAsGif);
        add(statusLabel);


        lblGenerations.setAlignmentX(Component.CENTER_ALIGNMENT);
        txtGenerations.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnRun.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnHalt.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnApplySmoothing.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnReset.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnSaveAsGif.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblGenerations.setMaximumSize(new Dimension(Integer.MAX_VALUE, lblGenerations.getPreferredSize().height));
        txtGenerations.setMaximumSize(new Dimension(Integer.MAX_VALUE, txtGenerations.getPreferredSize().height));
        btnRun.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnRun.getPreferredSize().height));
        btnHalt.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnHalt.getPreferredSize().height));
        btnApplySmoothing.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnApplySmoothing.getPreferredSize().height));
        statusLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, statusLabel.getPreferredSize().height));
        btnReset.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnReset.getPreferredSize().height));
        btnSaveAsGif.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnSaveAsGif.getPreferredSize().height));
    }

    public static void updateStatusString() {
        String statusString = "";
        if("Running".equals(status))
            statusString = "Running, generation " + currentGenerationNumber + "/" + generationsRunning;
        else if("Finished".equals(status))
            statusString = "Finished after " + currentGenerationNumber + " generations";
        else
            statusString = status;
        statusLabel.setText(statusString);
    }

}
