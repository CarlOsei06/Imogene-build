package com.application.panels;

import com.GA.GeneticAlgorithm;
import com.application.GenerationNavigator;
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
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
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
        refreshHistoryControls(false);
    }

    private final GenerationNavigator navigator = new GenerationNavigator();
    private JSlider sldGeneration;
    private JButton btnFirstGen;
    private JButton btnPrevGen;
    private JButton btnNextGen;
    private JButton btnLatestGen;
    private JButton btnCompareGenerations;
    private JLabel lbGenerationInfo;
    private boolean isGARunning = false;
    private boolean updatingHistoryControls = false;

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

                isGARunning = true;
                setHistoryControlsEnabled(false);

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

                        isGARunning = false;
                        refreshHistoryControls(true);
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
                refreshHistoryControls(false);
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
                        GifExporter.saveAsGif(
                                remoteBestImages.stream()
                                        .map(IndividualImage::getImage)
                                        .toList()
                        );

                    } else {

                        // Existing local functionality
                        GifExporter.saveAsGif(
                                ImageScreen.currentGA.best.stream()
                                        .map(IndividualImage::getImage)
                                        .toList()
                        );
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

        // ga history
        JLabel lbHistory = new JLabel("GA History:");
        sldGeneration = new JSlider(1, 1, 1);
        sldGeneration.addChangeListener(e -> {
            if(!updatingHistoryControls)
                showGeneration(sldGeneration.getValue() - 1);
        });

        btnFirstGen = new JButton("<<");
        btnPrevGen = new JButton("<");
        btnNextGen = new JButton(">");
        btnLatestGen = new JButton(">>");

        btnCompareGenerations = new JButton("Show Starting Generation");

        btnCompareGenerations.addActionListener(e -> {

            List<IndividualImage> history = getGaHistory();

            if (history.size() < 2 || isGARunning) {
                return;
            }

            int firstGeneration = 0;
            int latestGeneration = history.size() - 1;

            // Toggle between the first and latest generations
            if (navigator.getIndex() == firstGeneration) {
                showGeneration(latestGeneration);
            } else {
                showGeneration(firstGeneration);
            }
        });


        btnFirstGen.setToolTipText("First Generation");
        btnPrevGen.setToolTipText("Previous Generation");
        btnNextGen.setToolTipText("Next Generation");
        btnLatestGen.setToolTipText("Latest Generation");

        btnFirstGen.addActionListener(e -> showGeneration(navigator.first()));
        btnPrevGen.addActionListener(e -> showGeneration(navigator.previous()));
        btnNextGen.addActionListener(e -> showGeneration(navigator.next()));
        btnLatestGen.addActionListener(e -> showGeneration(navigator.last()));

        JPanel pGANavButtons = new JPanel(new GridLayout(1, 4));
        pGANavButtons.add(btnFirstGen);
        pGANavButtons.add(btnPrevGen);
        pGANavButtons.add(btnNextGen);
        pGANavButtons.add(btnLatestGen);

        lbGenerationInfo = new JLabel("No generations ATM");

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                if(!isGARunning)
                    refreshHistoryControls(true);
            }
        });

        add(lblGenerations);
        add(txtGenerations);
        add(btnRun);
        add(btnHalt);
        add(btnReset);
        add(btnApplySmoothing);
        add(btnSaveAsGif);
        add(statusLabel);

        add(Box.createVerticalStrut(10));
        add(lbHistory);
        add(sldGeneration);
        add(pGANavButtons);
        add(btnCompareGenerations);
        add(lbGenerationInfo);


        lblGenerations.setAlignmentX(Component.CENTER_ALIGNMENT);
        txtGenerations.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnRun.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnHalt.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnApplySmoothing.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnReset.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnSaveAsGif.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnCompareGenerations.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnCompareGenerations.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        btnCompareGenerations.getPreferredSize().height
                )
        );

        lblGenerations.setMaximumSize(new Dimension(Integer.MAX_VALUE, lblGenerations.getPreferredSize().height));
        txtGenerations.setMaximumSize(new Dimension(Integer.MAX_VALUE, txtGenerations.getPreferredSize().height));
        btnRun.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnRun.getPreferredSize().height));
        btnHalt.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnHalt.getPreferredSize().height));
        btnApplySmoothing.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnApplySmoothing.getPreferredSize().height));
        statusLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, statusLabel.getPreferredSize().height));
        btnReset.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnReset.getPreferredSize().height));
        btnSaveAsGif.setMaximumSize(new Dimension(Integer.MAX_VALUE, btnSaveAsGif.getPreferredSize().height));

        lbHistory.setAlignmentX(Component.CENTER_ALIGNMENT);
        sldGeneration.setAlignmentX(Component.CENTER_ALIGNMENT);
        pGANavButtons.setAlignmentX(Component.CENTER_ALIGNMENT);
        lbGenerationInfo.setAlignmentX(Component.CENTER_ALIGNMENT);

        lbHistory.setMaximumSize(new Dimension(Integer.MAX_VALUE, lbHistory.getPreferredSize().height));
        sldGeneration.setMaximumSize(new Dimension(Integer.MAX_VALUE, sldGeneration.getPreferredSize().height));
        pGANavButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, pGANavButtons.getPreferredSize().height));
        lbGenerationInfo.setMaximumSize(new Dimension(Integer.MAX_VALUE, lbGenerationInfo.getPreferredSize().height));

        setHistoryControlsEnabled(false);
    }

    // getter for isGaRunning
    public boolean isGaRunning() {
        return isGARunning;
    }

    // returns best image of each generation, depending on the current mode (remote or local)
    public List<IndividualImage> getGaHistory() {
        if(LeftSidebar.getInstance().isRemote()) {
            return remoteBestImages;
        }
        GeneticAlgorithm ga = ImageScreen.currentGA;
        return ga == null ? List.of() : ga.best;
    }

    // updates controls depending on the ga history
    /// @param showLatest jump to and display the latest image
    private void refreshHistoryControls(boolean showLatest) {
        //System.out.println("refreshHistoryControls(" + showLatest + "), dragging=" + sldGeneration.getValueIsAdjusting());
        //new Exception("refresh callers: ").printStackTrace();


        int size = getGaHistory().size();

        boolean hasHistoryGrown = size > navigator.getSize();

        if(showLatest && hasHistoryGrown && !sldGeneration.getValueIsAdjusting())
            navigator.setSizeAndShowLatest(size);
        else
            navigator.setSize(size);

        updateHistoryControls();
    }

    // display the best image of the given generation
    private void showGeneration(int index) {
        //System.out.println("showGeneration(" + index + ")");

        if(isGARunning)
            return;

        List<IndividualImage> images = getGaHistory();
        navigator.setSize(images.size());
        int selected = navigator.goTo(index);
        if(selected >= 0)
            ImageScreen.showGAGeneration(images.get(selected).getImage());

        updateHistoryControls();
    }

    // syncs sliders and buttons with navigator state
    private void updateHistoryControls() {
        updatingHistoryControls = true;

        try{
            int size = navigator.getSize();
            int index = navigator.getIndex();
            sldGeneration.setMaximum(Math.max(1, size));
            sldGeneration.setValue(Math.max(1, index + 1));

            if (navigator.isEmpty()) {
                lbGenerationInfo.setText("No generations ATM");
            } else {
                String info = "Generation " + (index + 1) + " / " + size;
                IndividualImage individual = getGaHistory().get(index);
                if (individual.fitnessAssigned()) {
                    info += String.format(" (fitness %.2f)", individual.getFitness());
                }
                lbGenerationInfo.setText(info);
            }
            setHistoryControlsEnabled(!isGARunning);
        } finally {
            updatingHistoryControls = false;
        }
    }

    // toggle history controls depending on ga history and whether we need it enabled
    private void setHistoryControlsEnabled(boolean enabled) {
        boolean hasHistory = enabled && !navigator.isEmpty();
        sldGeneration.setEnabled(hasHistory && navigator.getSize() > 1);
        btnFirstGen.setEnabled(hasHistory && navigator.hasPrevious());
        btnPrevGen.setEnabled(hasHistory && navigator.hasPrevious());
        btnNextGen.setEnabled(hasHistory && navigator.hasNext());
        btnLatestGen.setEnabled(hasHistory && navigator.hasNext());
        btnCompareGenerations.setEnabled( enabled && !navigator.isEmpty() && navigator.getSize() > 1 );
        btnCompareGenerations.setText( navigator.getIndex() == 0 ? "Show Latest Generation" : "Show Starting Generation" );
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
