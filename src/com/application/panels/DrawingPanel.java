package com.application.panels;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public class DrawingPanel extends JPanel {
    private BufferedImage canvas;

    public DrawingPanel(int height, int width) {
        setLayout(new GridBagLayout());
        resizeCanvas(width, height);
        clearCanvas();
    }

    public void resizeCanvas(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Canvas dimensions must be greater than zero");
        }
        if (ImageScreen.UPSCALE) {
            width *= ImageScreen.UPSCALE_FACTOR;
            height *= ImageScreen.UPSCALE_FACTOR;
        }
        setPreferredSize(new Dimension(width, height));
        setSize(width, height);
        canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        revalidate();
        repaint();
    }

    public void setPixel(int x, int y, Color color) {
        if (x >= 0 && x < getWidth() && y >= 0 && y < getHeight()) {
            canvas.setRGB(x, y, color.getRGB());
            repaint();
        }
    }

    public void clearCanvas() {
        Graphics2D g2d = canvas.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, getWidth(), getHeight());
        g2d.dispose();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(canvas, 0, 0, this);
    }
}
