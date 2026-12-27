package main;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public final class GameBanner extends JPanel {
    private final long seed;
    private final View view = new View();
    private Game game;
    private final Checkpoint slot;
    private long previous, accumulated;

    public GameBanner(long seed) {
        this.seed = seed;
        slot = new Checkpoint(java.nio.file.Path.of(System.getProperty("user.home"),
                ".dolina", seed + ".sav"));
        game = slot.load(seed);
        setPreferredSize(new Dimension(View.W * 3, View.H * 3));
        setBackground(Color.BLACK);
        setFocusable(true);
        addFocusListener(new FocusAdapter() {
            public void focusLost(FocusEvent event) { game.blur(); }
        });
        addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent event) {
                int code = event.getKeyCode();
                if (code == KeyEvent.VK_ENTER && (game.mode == Game.Mode.DEAD || game.mode == Game.Mode.WON)) {
                    game = game.mode == Game.Mode.DEAD ? slot.load(seed) : new Game(seed);
                } else if ((code == KeyEvent.VK_F5 || code == KeyEvent.VK_P) && game.mode == Game.Mode.PLAY) {
                    game.checkpoint = true;
                } else game.key(code, true);
            }

            public void keyReleased(KeyEvent event) { game.key(event.getKeyCode(), false); }
        });
    }

    public void start() {
        previous = System.nanoTime();
        new Timer(8, event -> {
            long now = System.nanoTime();
            accumulated += Math.min(now - previous, 100_000_000L);
            previous = now;
            long step = 1_000_000_000L / 60;
            if (accumulated < step) return;
            while (accumulated >= step) {
                game.update();
                if (game.checkpoint) {
                    game.checkpoint = false;
                    try {
                        slot.save(game);
                        game.say(game.notice > 0 ? game.message + "  •  Sačuvano" : "Igra je sačuvana.");
                    } catch (java.io.IOException error) {
                        game.say("Greška pri čuvanju pozicije.");
                    }
                }
                accumulated -= step;
            }
            repaint();
        }).start();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        double scale = Math.min(getWidth() / (double)View.W, getHeight() / (double)View.H);
        int w = (int)(View.W * scale), h = (int)(View.H * scale);
        Graphics2D g = (Graphics2D)graphics;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(view.render(game), (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
    }
}
