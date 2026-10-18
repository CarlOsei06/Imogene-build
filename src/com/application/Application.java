package com.application;

import com.application.panels.ApplicationWindow;

import javax.swing.*;
import java.awt.*;
import java.util.Random;

public class Application {

    public static Random rng = new Random();

    public static void main(String[] args) {

        // Set up fonts to be used in the GUI
        FontManager.configureFonts();

        // Create and display the application window
        ApplicationWindow window = ApplicationWindow.getInstance();
        window.setVisible(true);

    }

}
