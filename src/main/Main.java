package main;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Čuvari doline");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            GameBanner panel = new GameBanner(Long.getLong("seed", 712L));
            window.add(panel);
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
            panel.requestFocusInWindow();
            panel.start();
        });
    }
}
