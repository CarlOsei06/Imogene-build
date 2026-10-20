package com.application.panels;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;

public class TopMenuBar extends JMenuBar {
    private static final TopMenuBar instance = new TopMenuBar();

    public static TopMenuBar getInstance() {
        return instance;
    }

    private TopMenuBar() {
        super();

        // Two tabs File and Edit
        JMenu fileMenu = new JMenu("File");
        // TODO move undo/redo functionality into Edit tab
        JMenu editMenu = new JMenu("Edit");

        fileMenu.setMnemonic(KeyEvent.VK_F);

        int shortcutKeyMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenuItem loadItem = new JMenuItem("Load Image");
        JMenuItem saveItem = new JMenuItem("Save Image");

        loadItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcutKeyMask));
        loadItem.addActionListener(e -> loadImageFromFile());

        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcutKeyMask));
        saveItem.addActionListener(e -> saveImageToFile());

        fileMenu.add(loadItem);
        fileMenu.add(saveItem);

        add(fileMenu);

        //setVisible(false);
    }

    private void saveImageToFile() {
    }

    private void loadImageFromFile() {
    }
}
