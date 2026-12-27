package main;

import entity.Actor;
import tile.World;
import java.awt.*;
import java.awt.image.BufferedImage;
import static main.Art.box;
import static tile.World.Ground.*;

public final class View {
    public static final int W = 400, H = 256;
    private static final int INK = 0x201c35, GOLD = 0xffd779, WHITE = 0xfff6d8;
    private final BufferedImage frame = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_RGB);
    private final Landscape landscape = new Landscape();
    private final Art art = new Art();
    private int left, top;

    private static int px(double value) { return (int)Math.round(value * 16); }

    public BufferedImage render(Game game) {
        Graphics2D g = frame.createGraphics();
        g.scale(2, 2);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        Actor h = game.hero;
        int offset = game.shake > 0 ? game.time % 3 - 1 : 0;
        left = Math.clamp(px(h.x) + offset - W / 2, 0, World.WIDTH * 16 - W);
        top = Math.clamp(px(h.y) - offset - H / 2 - 9, 0, World.HEIGHT * 16 - H);
        g.translate(-left, -top);
        landscape.draw(g, game.world, art, game.time, left, top);
        for (Game.ObjectAt o : game.objects) {
            int x = o.p().x * 16, y = o.p().y * 16;
            if (x < left - 24 || x > left + W || y < top - 30 || y > top + H + 30) continue;
            shadow(g, x + 8, y + 7);
            switch (o.item()) {
                case GUIDE -> {
                    art.sprite(g, 12, x + 8, y + 11);
                    text(g, "!", x + 5, y - 16 + game.time / 25 % 2, GOLD);
                }
                case GATE -> art.sprite(g, 2, x + 8, y + 13);
                case RUNE -> art.sprite(g, 3, x + 8, y + 9 + game.time / 24 % 2);
                case CHEST -> art.sprite(g, 11, x + 8, y + 9);
                case COIN -> g.drawImage(art.image("coin_bronze"), x, y, null);
                case POTION -> g.drawImage(art.image("potion_red"), x, y, null);
            }
        }
        for (Actor e : game.enemies) {
            if (e.distance(h) < 16) beast(g, e, game.time);
        }
        int x = px(h.x), y = px(h.y);
        shadow(g, x, y + 2);
        int facing = Math.abs(h.fx) > Math.abs(h.fy) ? h.fx > 0 ? 1 : 3 : h.fy > 0 ? 0 : 2;
        int step = Math.hypot(h.vx, h.vy) > .02 ? game.time / 7 % 4 : 0;
        if (h.hurt % 6 < 4) g.drawImage(art.image("walk" + (facing * 4 + step)), x - 11, y - 18, 22, 22, null);
        if (game.parry > 0) g.drawImage(art.image("shield_blue"), x - 8 + px(h.fx * .6), y - 10 + px(h.fy * .6), null);
        if (game.slash > 0) sword(g, game, x, y);
        if (game.wave > 0) {
            int radius = (19 - game.wave) * 3;
            int cx = px(game.waveX), cy = px(game.waveY);
            g.setPaint(new RadialGradientPaint(cx, cy, radius, new float[]{0,.75f,1},
                    new Color[]{new Color(0,true),new Color(41,197,244,25),new Color(88,254,238,135)}));
            g.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
            g.setColor(new Color(0xb8ffff));
            g.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);
            for (int i = 0; i < 20; i++) {
                double angle = i * Math.PI / 10 + game.wave * .06;
                box(g, WHITE, cx + (int)(radius * Math.sin(angle)), cy + (int)(radius * Math.cos(angle)), 2, 2);
            }
        }
        effects(g, game);
        daylight(g, game.time);
        g.translate(left, top);
        hud(g, game);
        g.dispose();
        return frame;
    }

    private void sword(Graphics2D g, Game game, int x, int y) {
        double angle = Math.atan2(game.hero.fy, game.hero.fx);
        int reach = game.combo == 3 ? 32 : 26;
        int color = game.combo == 3 ? GOLD : 0x8efff2;
        Graphics2D blade = (Graphics2D)g.create();
        blade.translate(x, y - 4);
        blade.rotate(angle);
        if (game.combo == 2) blade.scale(1, -1);
        double progress = Math.min(1, (14 - game.slash) / 7.0);
        double end = -1.19 + progress * 2.38;
        for (int i = 0; i < 32; i++) {
            double a = end - i * .075;
            if (a < -1.22) break;
            int r = reach - i / 4;
            int alpha = Math.min(210, (32 - i) * game.slash * 2);
            blade.setColor(new Color((color & 0xffffff) | (alpha << 24), true));
            int start = (int)-Math.toDegrees(a);
            for (int j = 0; j < 4; j++) {
                int d = r - j;
                blade.drawArc(-d, -d, d * 2, d * 2, start, 6);
            }
            blade.setColor(new Color(255, 255, 240, alpha));
            blade.drawArc(-r, -r, r * 2, r * 2, start, 6);
        }
        blade.rotate(end);
        box(blade, INK, 3, -1, 9, 3);
        box(blade, GOLD, 9, -4, 2, 9);
        box(blade, 0x496889, 11, -2, reach - 12, 5);
        box(blade, WHITE, 11, -1, reach - 11, 2);
        box(blade, color, 11, 1, reach - 12, 1);
        blade.dispose();
    }

    private void daylight(Graphics2D g, int time) {
        int sway = (int)(Math.sin(time * .012) * 9);
        for (int i = 0; i < 6; i++) {
            int x = left + sway + i * 85;
            int width = i % 2 == 0 ? 18 : 44;
            g.setPaint(new GradientPaint(x, top, new Color(255, 244, 165, 38),
                    x, top + H, new Color(255, 242, 158, 0)));
            g.fillPolygon(new int[]{x,x+width,x+width-135,x-152}, new int[]{top,top,top+H,top+H}, 4);
        }
        g.setPaint(new RadialGradientPaint(left + W / 2, top + H / 2, 240,
                new float[]{0,.58f,1}, new Color[]{new Color(0,true), new Color(0,true), new Color(17,20,55,110)}));
        g.fillRect(left, top, W, H);
    }

    private void effects(Graphics2D g, Game game) {
        for (Game.Bolt b : game.bolts) {
            int x = px(b.x()), y = px(b.y());
            for (int i = 4; i > 0; i--) {
                box(g, 0xff7246, x - px(i * b.dx()) - 1, y - px(i * b.dy()) - 1, 3, 3);
            }
            box(g, 0x9c2148, x - 3, y - 3, 7, 7);
            box(g, GOLD, x - 2, y - 2, 5, 5);
            box(g, WHITE, x - 1, y - 1, 3, 3);
        }
        for (Game.Hit hit : game.hits) {
            int age = game.time - hit.birth();
            int x = px(hit.x()), y = px(hit.y());
            if (age < 10) {
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4 + hit.birth();
                    int radius = 5 + age * 2;
                    box(g, i % 2 == 0 ? GOLD : WHITE, x + (int)(radius * Math.cos(angle)),
                            y + (int)(radius * Math.sin(angle)), 3, 2);
                }
            }
            text(g, "-" + hit.damage(), x - 6, y - 14 - age / 2, hit.damage() > 1 ? GOLD : WHITE);
        }
        for (int i = 0; i < 32; i++) {
            int x = (i * 149 + game.time / 3) % (W + 20) + left - 10;
            int y = (i * 71 + game.time / 5) % (H + 20) + top - 10;
            if ((game.time / 30 + i) % 4 == 0) box(g, 0xfff8af, x, y, 2, 1);
        }
    }

    private void shadow(Graphics2D g, int x, int y) {
        g.setColor(new Color(12, 32, 37, 85));
        g.fillOval(x - 7, y - 2, 14, 5);
    }

    private void beast(Graphics2D g, Actor e, int time) {
        int x = px(e.x), y = px(e.y);
        shadow(g, x, y);
        if (e.windup > 0 && e.caster) {
            g.setColor(new Color(0xff533f));
            g.drawLine(x, y, x + px(7 * e.fx), y + px(7 * e.fy));
        } else if (e.windup > 0) {
            int radius = e.boss ? 34 : 20;
            g.setColor(new Color(255, 32, 50, 80));
            g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
            g.setColor(new Color(0xd53244));
            g.drawOval(x - radius, y - radius, radius * 2, radius * 2);
        }
        int bob = (int)(Math.sin(time * .1 + e.x) * (e.caster ? 3 : 1));
        int bar = y - (e.boss ? 48 : e.caster ? 27 : 19);
        if (e.hurt % 4 < 3) art.sprite(g, e.boss ? 15 : e.caster ? 14 : 13, x, y + 4 + bob);
        if (e.hp < 3 && !e.boss) {
            int w = 16;
            box(g, INK, x - w / 2 - 1, bar, w + 2, 4);
            box(g, 0xff7661, x - w / 2, bar + 1, w * Math.max(0, e.hp) / 3, 2);
        }
        if (e.windup > 0 || e.stun > 0) text(g, e.stun > 0 ? "*" : "!", x - 3, bar - 2, GOLD);
    }

    private void text(Graphics2D g, String s, int x, int y, int color) {
        g.setColor(new Color(INK));
        g.drawString(s, x, y + 1);
        g.setColor(new Color(color));
        g.drawString(s, x, y);
    }

    private void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(12, 20, 32, 225));
        g.fillRoundRect(x, y, w, h, 8, 8);
        g.setColor(new Color(0xd7aa69));
        g.drawRoundRect(x + 1, y + 1, w - 3, h - 3, 6, 6);
    }

    private void skill(Graphics2D g, int x, String key, int delay, int total) {
        int width = key.length() == 1 ? 13 : 35;
        text(g, key, x + 3, H - 13, delay == 0 ? WHITE : 0x8f94a8);
        box(g, 0x68e4cd, x, H - 10, width * Math.max(0, total - delay) / total, 1);
    }

    private void hud(Graphics2D g, Game game) {
        int hearts = game.maxHp * 11;
        panel(g, 6, 6, hearts + 13, 21);
        for (int i = 0; i < game.maxHp; i++) {
            g.drawImage(art.image(i < game.hero.hp ? "heart_full" : "heart_blank"), 12 + i * 11, 11, 11, 11, null);
        }
        panel(g, 302, 6, 92, 21);
        g.drawImage(art.image("coin_bronze"), 307, 10, 13, 13, null);
        text(g, "" + game.coins, 321, 20, GOLD);
        for (int i = 0; i < 3; i++) {
            int x = 352 + i * 14;
            g.setColor(new Color(i < game.runes ? 0x5cfaf8 : 0x535675));
            g.fillPolygon(new int[]{x-4,x,x+4,x}, new int[]{16,10,16,22}, 4);
        }
        panel(g, 6, H - 25, 91, 19);
        g.drawImage(art.image("potion_red"), 10, H - 24, null);
        text(g, "H  " + game.potions, 28, H - 12, WHITE);
        text(g, "M  Mapa", 53, H - 12, GOLD);
        panel(g, 277, H - 25, 117, 19);
        skill(g, 283, "J", game.hero.cooldown, 22);
        skill(g, 303, "K", game.hero.cooldown, 32);
        skill(g, 323, "Space", game.recharge, 48);
        skill(g, 367, "Q", game.waveDelay, game.waveCooldown());
        for (Actor enemy : game.enemies) {
            if (!enemy.boss || enemy.distance(game.hero) > 12) continue;
            panel(g, 122, 6, 156, 25);
            text(g, "ČUVAR KAPIJE", 162, 19, GOLD);
            box(g, 0x5a2c42, 130, 22, 140, 4);
            box(g, 0xf15e60, 130, 22, 140 * Math.max(0, enemy.hp) / 16, 4);
        }
        if (game.comboTime > 0) text(g, "x" + game.combo, 261, H - 12, GOLD);
        Game.ObjectAt near = game.nearby();
        if (game.notice > 0 || near != null) {
            String s = game.notice > 0 ? game.message : "E  " + switch (near.item()) {
                case GUIDE -> "Razgovor";
                case RUNE -> "Uzmi runu";
                case GATE -> "Otvori kapiju";
                default -> "Otvori kovčeg";
            };
            int width = Math.min(W - 12, g.getFontMetrics().stringWidth(s) + 18);
            panel(g, (W - width) / 2, H - 53, width, 22);
            text(g, s, (W - width) / 2 + 9, H - 39, GOLD);
        }
        if (game.mode == Game.Mode.PLAY) {
            if (game.notice == 0 && near == null && game.time > 420 && game.objects.stream().anyMatch(o -> o.item() == Game.Item.GATE)) {
                String goal = game.runes == 3 ? "Jugoistočna kapija" : "Pronađi rune";
                int width = g.getFontMetrics().stringWidth(goal) + 15;
                panel(g, W - 6 - width, 29, width, 17);
                text(g, goal, W - width + 1, 41, GOLD);
            }
            if (near == null && game.notice == 0 && game.time < 420 && Math.abs(game.hero.x - game.world.start.x) < 5
                    && Math.abs(game.hero.y - game.world.start.y) < 5) {
                panel(g, 108, H - 26, 156, 21);
                text(g, "Priđi Miri i pritisni E", 119, H - 12, GOLD);
            }
            return;
        }
        g.setColor(new Color(14, 12, 32, 150));
        g.fillRect(0, 0, W, H);
        if (game.mode == Game.Mode.MAP) {
            map(g, game);
            return;
        }
        panel(g, 20, 102, W - 40, 52);
        String title = switch (game.mode) {
            case DEAD -> "Pao si u borbi";
            case WON -> "Dolina je slobodna!";
            case TALK -> game.message;
            default -> "Pauza";
        };
        String action = switch (game.mode) {
            case TALK -> "E   Završi razgovor";
            case DEAD -> "Enter   Povratak u naselje";
            case PAUSE -> "Esc   Nastavi     F5   Sačuvaj u igri";
            default -> "Enter   Nova igra";
        };
        text(g, title, 32, 124, WHITE);
        text(g, action, 32, 142, GOLD);
    }

    private void map(Graphics2D g, Game game) {
        panel(g, 6, 8, 388, 240);
        g.translate(15, 24);
        box(g, 0x93714c, -2, -2, 260, 212);
        for (int y = 0; y < World.HEIGHT; y++) {
            for (int x = 0; x < World.WIDTH; x++) {
                int color = switch (game.world.at(x, y)) {
                    case TREE -> 0x1b4c45;
                    case ROCK -> 0x718581;
                    case ROAD, BRIDGE -> 0xf7d58c;
                    case WATER -> 0x367fa1;
                    case HOUSE -> 0x904449;
                    default -> y > 76 ? x < 48 ? 0x84b99b : 0x617d76 :
                            x < 48 ? 0x4d927c : x > 80 ? 0xb3ab59 : 0x83ad58;
                };
                box(g, color, x * 2, y * 2, 2, 2);
                if (game.world.at(x,y) == TREE && (x * 7 + y * 13) % 5 == 0) {
                    box(g, 0x348052, x * 2, y * 2, 1, 1);
                }
            }
        }
        label(g, "Borik", 16, 53);
        label(g, "Zlatni gaj", 179, 30);
        label(g, "Cvetna obala", 18, 202);
        label(g, "Tvrđava", 196, 198);
        for (Game.ObjectAt o : game.objects) {
            int id = switch (o.item()) {
                case GUIDE -> 0;
                case GATE -> 2;
                case RUNE -> 3;
                case CHEST -> 11;
                default -> -1;
            };
            if (id < 0) continue;
            int size = id == 11 ? 9 : 15;
            int cx = o.p().x * 2 + 1, cy = o.p().y * 2 + 1;
            g.drawImage(art.image("forest" + id), cx - size / 2, cy - size / 2, size, size, null);
        }
        int x = (int)(game.hero.x * 2), y = (int)(game.hero.y * 2);
        g.setColor(new Color(INK));
        g.fillOval(x - 5, y - 5, 11, 11);
        g.setColor(new Color(0xffdd48));
        g.fillOval(x - 3, y - 3, 7, 7);
        text(g, "KARTA DOLINE", 268, 14, GOLD);
        box(g, 0x9c714a, 268, 22, 98, 1);
        text(g, "Tvoj položaj", 289, 41, 0xffdd48);
        g.setColor(new Color(0xffdd48));
        g.fillOval(272, 34, 7, 7);
        String[] names = {"Naselje", "Kovčeg", "Svetilište", "Kapija"};
        int[] ids = {0, 11, 3, 2};
        for (int i = 0; i < names.length; i++) {
            int row = 51 + i * 21;
            g.drawImage(art.image("forest" + ids[i]), 267, row, 17, 17, null);
            text(g, names[i], 289, row + 13, WHITE);
        }
        box(g, 0x9c714a, 268, 143, 98, 1);
        text(g, "RUNE   " + game.runes + " / 3", 268, 161, 0x82eff4);
        text(g, game.runes == 3 ? "Idi do tvrđave" : "Pronađi rune", 268, 177, WHITE);
        text(g, "M   Povratak", 268, 204, GOLD);
    }

    private void label(Graphics2D g, String name, int x, int y) {
        int width = g.getFontMetrics().stringWidth(name) + 8;
        g.setColor(new Color(18, 30, 41, 194));
        g.fillRoundRect(x, y - 10, width, 13, 5, 5);
        text(g, name, x + 4, y, WHITE);
    }
}
