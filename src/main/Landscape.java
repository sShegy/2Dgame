package main;

import tile.World;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static main.Art.box;
import static tile.World.Ground.*;

final class Landscape {
    private World cached;
    private final BufferedImage ground = new BufferedImage(World.WIDTH * 16, World.HEIGHT * 16, BufferedImage.TYPE_INT_RGB);

    void draw(Graphics2D g, World world, Art art, int time, int left, int top) {
        if (cached != world) {
            paintTerrain(world, art);
            cached = world;
        }
        g.drawImage(ground, 0, 0, null);
        for (int row = top / 16; row <= (top + View.H) / 16; row++) {
            for (int col = left / 16; col <= (left + View.W) / 16; col++) {
                if (world.at(col, row) == WATER) {
                    int offset = (time / 8 + col * 7 + row * 11) % 13;
                    box(g, 0xa8eee1, col * 16 + offset, row * 16 + 8, 3, 1);
                }
            }
        }
        for (Point camp : world.camps) {
            int x = camp.x * 16 + 8, y = camp.y * 16;
            for (int side : new int[]{-1, 1}) {
                int door = x + side * 64;
                shade(g, door, y - 45, 83, 20);
                art.sprite(g, side == -1 ? 0 : 1, door, y - 39);
                int lamp = door - 28;
                glow(g, lamp, y - 54, 23);
                for (int j = 0; j < 4; j++) {
                    int rise = (time / 4 + j * 9) % 36;
                    g.setColor(new Color(255, 246, 210, 140 - rise * 3));
                    g.fillRect(door + 20 + (int)(Math.sin(rise * .3) * 4), y - 116 - rise, 3 + rise / 7, 4);
                }
            }
            art.sprite(g, 10, x - 19, y - 21);
            glow(g, x - 26, y - 37, 15);
        }
    }

    static void glow(Graphics2D g, int x, int y, int r) {
        g.setPaint(new RadialGradientPaint(x, y, r, new float[]{0,1},
                new Color[]{new Color(255, 192, 66, 110), new Color(255, 175, 41, 0)}));
        g.fillOval(x - r, y - r, r * 2, r * 2);
    }

    private void shade(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(12, 28, 48, 95));
        g.fillOval(x - w / 2, y - h / 2, w, h);
    }

    private int tree(int x, int y) {
        if (y > 76) return x < 48 ? 7 : 5;
        if (x > 80) return 6;
        if (x < 48) return 5;
        return 4;
    }

    private void paintTerrain(World world, Art art) {
        Graphics2D g = ground.createGraphics();
        Random random = new Random(72);
        for (int y = 0; y < World.HEIGHT; y++) {
            for (int x = 0; x < World.WIDTH; x++) {
                var tile = world.at(x, y);
                int tx = x * 16, ty = y * 16;
                if (tile == WATER || tile == BRIDGE) {
                    g.drawImage(art.ground(tile, random.nextInt(16)), tx, ty, null);
                    if (tile == WATER) {
                        for (int d = 0; d < 16; d += 2) {
                            int depth = 1 + random.nextInt(3);
                            if (world.at(x, y - 1) != WATER && world.at(x, y - 1) != BRIDGE) {
                                box(g, 0x55434c, tx + d, ty, 2, depth + 2);
                                box(g, 0x85ebcf, tx + d, ty + depth + 2, 2, 1);
                            }
                            if (world.at(x - 1, y) != WATER && world.at(x - 1, y) != BRIDGE)
                                box(g, 0x70d2cb, tx, ty + d, depth, 2);
                            if (world.at(x + 1, y) != WATER && world.at(x + 1, y) != BRIDGE)
                                box(g, 0x70d2cb, tx + 16 - depth, ty + d, depth, 2);
                            if (world.at(x, y + 1) != WATER && world.at(x, y + 1) != BRIDGE)
                                box(g, 0xa2ede3, tx + d, ty + 16 - depth, 2, depth);
                        }
                    }
                    continue;
                }
                int base = y > 76 ? x < 48 ? 0x87b697 : 0x547b75 : x < 48 ? 0x529784 : x > 80 ? 0xacac51 : 0x80b952;
                box(g, base, tx, ty, 16, 16);
                for (int j = 0; j < 32; j++) {
                    int a = tx + random.nextInt(16), b = ty + random.nextInt(16);
                    box(g, base + (j % 2 == 0 ? 0x0c0a00 : -0x0e0800), a, b, 2, 1);
                }
                if (tile == ROAD) path(g, world, x, y, random);
                if (tile == GRASS && random.nextInt(12) == 0) art.sprite(g, 8, tx + 8, ty + 16);
                if (tile == GRASS && random.nextInt(6) == 0) {
                    for (int i = 0; i < 4; i++) {
                        int a = tx + random.nextInt(14), b = ty + random.nextInt(14);
                        box(g, 0x387b51, a, b, 1, 3);
                        box(g, i == 0 ? 0xff8e80 : 0xfff8bd, a - 1, b, 3, 2);
                        box(g, 0xffac35, a, b, 1, 1);
                    }
                }
            }
        }
        for (int y = 0; y < World.HEIGHT; y++) {
            for (int x = 0; x < World.WIDTH; x++) {
                int a = x * 16 + 8, b = y * 16 + 15;
                var type = world.at(x, y);
                if (type == ROCK) art.sprite(g, 9, a, b);
                if (type != TREE) continue;
                shade(g, a + 4, b - 4, 41, 17);
                art.sprite(g, tree(x, y), a + random.nextInt(5) - 2, b);
            }
        }
        for (Point p : world.shrines) sanctum(g, p, random);
        sanctum(g, world.gate, random);
        for (Point camp : world.camps) {
            int cx = camp.x * 16 + 8, cy = camp.y * 16 + 8;
            for (int i = 0; i < 140; i++) {
                int x = cx + random.nextInt(96) - 48, y = cy + random.nextInt(34) - 17;
                if (world.at(x / 16, y / 16) != ROAD) continue;
                box(g, 0xce995b, x, y, 6, 3);
                box(g, 0xfad493, x, y, 6, 2);
            }
        }
        for (Point camp : world.camps) {
            int x = camp.x * 16 + 8, y = camp.y * 16;
            for (int side : new int[]{-1,1}) {
                for (int i = 2; i <= 7; i++) {
                    int a = x + side * i * 16;
                    if (i != 3) art.sprite(g, 8, a, y + 53 + random.nextInt(7));
                    if (i >= 5) art.sprite(g, 8, a, y - 20);
                }
                for (int i = 0; i < 5; i++) {
                    int a = x + side * (38 + i * 14);
                    box(g, 0x503243, a - 7, y + 42, 15, 5);
                    box(g, 0xe8a65f, a - 7, y + 42, 15, 1);
                    box(g, 0x603939, a - 2, y + 38, 5, 13);
                    box(g, 0xbf7144, a - 1, y + 39, 3, 10);
                    box(g, 0xffcc80, a - 2, y + 37, 5, 3);
                }
            }
        }
        g.dispose();
    }

    private void sanctum(Graphics2D g, Point p, Random random) {
        int x = p.x * 16 + 8, y = p.y * 16 + 8;
        g.setColor(new Color(0x464059));
        g.fillOval(x - 57, y - 34, 114, 72);
        for (int j = -32; j <= 32; j += 4) {
            for (int i = -56; i <= 56; i += 8) {
                int dx = i + (j % 8 == 0 ? 0 : 4);
                if (Math.hypot(dx + 4, j * 1.65) > 55) continue;
                int stone = random.nextBoolean() ? 0x797584 : 0x68677a;
                box(g, stone, x + dx, y + j, 7, 3);
                box(g, 0x9697a0, x + dx, y + j, 6, 1);
            }
        }
        for (int j = 0; j < 24; j++) {
            double angle = j * Math.PI / 12;
            int a = x + (int)(48 * Math.cos(angle)), b = y + (int)(28 * Math.sin(angle));
            box(g, 0x303a4d, a - 4, b - 3, 9, 7);
            box(g, 0x979786, a - 4, b - 4, 8, 6);
            box(g, 0x59eeeb, a - 1, b - 3, 2, 4);
        }
        for (int side : new int[]{-1, 1}) {
            int a = x + side * 38;
            for (int j = 0; j < 7; j++) {
                box(g, 0x30354c, a - 6, y - 18 - j * 5, 13, 6);
                box(g, 0x838696, a - 5, y - 18 - j * 5, 8, 4);
                box(g, 0xb7c6b1, a - 5, y - 18 - j * 5, 3, 4);
            }
            box(g, 0x363044, a - 9, y - 54, 19, 7);
            box(g, 0x71b769, a - 8, y - 54, 17, 3);
            box(g, 0x74fff9, a - 1, y - 44, 3, 8);
        }
    }

    private void path(Graphics2D g, World world, int x, int y, Random r) {
        for (int j = 0; j < 16; j += 2) {
            for (int i = 0; i < 16; i += 2) {
                int edge = Math.min(Math.min(margin(world, x - 1, y, i), margin(world, x + 1, y, 15 - i)),
                        Math.min(margin(world, x, y - 1, j), margin(world, x, y + 1, 15 - j)));
                int depth = edge - r.nextInt(5);
                if (depth < 0) continue;
                int color = depth < 2 ? 0xba9959 : depth < 4 ? 0xd7a863 : 0xedc27e;
                box(g, color, x * 16 + i, y * 16 + j, 2, 2);
            }
        }
        for (int k = 0; k < 5; k++) {
            int a = x * 16 + 3 + r.nextInt(10), b = y * 16 + 3 + r.nextInt(10);
            box(g, k % 2 == 0 ? 0xd8a66c : 0xffd999, a, b, r.nextInt(3) + 1, 1);
        }
    }

    private int margin(World world, int x, int y, int distance) {
        return world.at(x, y) == ROAD || world.at(x, y) == BRIDGE ? 16 : distance;
    }
}
