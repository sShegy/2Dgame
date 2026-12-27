package main;

import tile.World;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.*;
import javax.imageio.ImageIO;

// All artwork uses native pixels. Scale only the finished frame.
final class Art {
    private final Map<String, BufferedImage> images = new HashMap<>();
    private final BufferedImage[][] terrain = new BufferedImage[World.Ground.values().length][16];

    Art() {
        loadSheets();
        for (String name : "chest key coin_bronze potion_red heart_full heart_blank shield_blue sword_normal manacrystal_full".split(" ")) {
            load("objects", name);
        }
        for (World.Ground type : new World.Ground[]{World.Ground.WATER, World.Ground.BRIDGE}) {
            for (int i = 0; i < 16; i++) terrain[type.ordinal()][i] = tile(type, i);
        }
    }

    private void loadSheets() {
        for (String name : new String[]{"forest", "walk"}) {
            try {
                BufferedImage sheet = ImageIO.read(Objects.requireNonNull(
                        getClass().getResource("/res/player/" + name + ".png")));
                for (int i = 0; i < 16; i++) {
                    int col = i % 4, row = i / 4;
                    int x = sheet.getWidth() * col / 4, y = sheet.getHeight() * row / 4;
                    int size = name.equals("walk") ? 22 : switch (i) {
                        case 0, 1 -> 84;
                        case 2 -> 60;
                        case 3 -> 36;
                        case 4, 5, 6, 7 -> 44;
                        case 8 -> 17;
                        case 9 -> 19;
                        case 10 -> 28;
                        case 11 -> 18;
                        case 12 -> 24;
                        case 13 -> 20;
                        case 14 -> 23;
                        default -> 46;
                    };
                    BufferedImage sprite = new BufferedImage(size * 2, size * 2, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = sprite.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(sheet, 0, 0, size * 2, size * 2, x + 1, y + 1,
                            sheet.getWidth() * (col + 1) / 4 - 1, sheet.getHeight() * (row + 1) / 4 - 1, null);
                    g.dispose();
                    images.put(name + i, sprite);
                }
            } catch (IOException ex) {
                throw new IllegalStateException(name, ex);
            }
        }
    }

    void sprite(Graphics2D g, int id, int x, int feet) {
        BufferedImage sprite = image("forest" + id);
        int size = sprite.getWidth() / 2;
        g.drawImage(sprite, x - size / 2, feet - size, size, size, null);
    }

    private void load(String folder, String name) {
        String path = "/res/player/" + folder + "/" + name + ".png";
        try {
            images.put(name, ImageIO.read(Objects.requireNonNull(getClass().getResource(path), path)));
        } catch (IOException ex) {
            throw new IllegalStateException(path, ex);
        }
    }

    BufferedImage image(String name) { return images.get(name); }

    BufferedImage ground(World.Ground type, int variant) {
        return terrain[type.ordinal()][variant];
    }

    static void box(Graphics2D g, int color, int x, int y, int w, int h) {
        g.setColor(new Color(color));
        g.fillRect(x, y, w, h);
    }

    private BufferedImage tile(World.Ground type, int variant) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        switch (type) {
            case WATER -> {
                box(g, 0x3088ad, 0, 0, 16, 16);
                box(g, 0x46afc3, variant % 10, 4, 6, 1);
                box(g, 0x83dbd2, 9 - variant % 9, 11, 4, 1);
            }
            case BRIDGE -> {
                box(g, 0x704742, 0, 0, 16, 16);
                for (int y = 0; y < 16; y += 4) {
                    box(g, 0xc5804d, 0, y, 15, 3);
                    box(g, 0xefaf63, 1, y, 13, 1);
                    box(g, 0x76413a, 2, y + 1, 1, 1);
                }
            }
            default -> throw new IllegalArgumentException(type.name());
        }
        g.dispose();
        return image;
    }
}
