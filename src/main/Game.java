package main;

import entity.Actor;
import tile.World;
import java.awt.Point;
import java.util.*;
import static java.awt.event.KeyEvent.*;

public final class Game {
    public enum Mode { PLAY, MAP, TALK, DEAD, WON, PAUSE }
    public enum Item { CHEST, POTION, COIN, RUNE, GUIDE, GATE }
    public record ObjectAt(Point p, Item item) {}

    public final World world;
    public final Actor hero;
    public final List<Actor> enemies = new ArrayList<>();
    public final List<ObjectAt> objects = new ArrayList<>();
    public Mode mode = Mode.PLAY;
    public String message = "";
    public int time, notice, runes, coins, potions = 2, maxHp = 6;
    public int slash, parry, dodge, recharge, wave, waveDelay;
    public double waveX, waveY;
    public record Bolt(double x, double y, double dx, double dy, int life) {}
    public record Hit(double x, double y, int damage, int birth) {}
    public final List<Bolt> bolts = new ArrayList<>();
    public final List<Hit> hits = new ArrayList<>();
    public int combo, comboTime, shake;
    public boolean checkpoint;
    private final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();

    public Game(long seed) {
        world = new World(seed);
        hero = new Actor(world.start, maxHp, false);
        for (Point camp : world.camps) {
            objects.add(new ObjectAt(new Point(camp.x + 2, camp.y - 1), Item.GUIDE));
            objects.add(new ObjectAt(new Point(camp.x - 3, camp.y + 1), Item.CHEST));
        }
        for (Point p : world.shrines) objects.add(new ObjectAt(p, Item.RUNE));
        objects.add(new ObjectAt(world.gate, Item.GATE));
        for (Point p : world.clearings) {
            if (world.camps.contains(p) || world.gate.equals(p) || p.distance(world.start) < 8) continue;
            Point spawn = world.shrines.contains(p) ? new Point(p.x - 2, p.y + 1) : p;
            Actor monster = new Actor(spawn, 3, false);
            monster.caster = world.shrines.contains(p) || (p.x + p.y) % 3 == 0;
            enemies.add(monster);
            if (world.shrines.contains(p)) enemies.add(new Actor(new Point(p.x + 2, p.y), 3, false));
        }
    }

    public void blur() {
        held.clear();
        pressed.clear();
        if (mode == Mode.PLAY) mode = Mode.PAUSE;
    }

    public void key(int code, boolean down) {
        if (!down) {
            held.remove(code);
            return;
        }
        if (!held.add(code)) return;
        if (code == VK_M && (mode == Mode.PLAY || mode == Mode.MAP)) {
            mode = mode == Mode.MAP ? Mode.PLAY : Mode.MAP;
        } else if (code == VK_ESCAPE && mode != Mode.DEAD && mode != Mode.WON) {
            mode = mode == Mode.PLAY ? Mode.PAUSE : Mode.PLAY;
        } else if (mode == Mode.TALK && code == VK_E) {
            mode = Mode.PLAY;
        } else if (mode == Mode.PLAY) {
            pressed.add(code);
        }
        if (mode != Mode.PLAY) pressed.clear();
    }

    private int axis(int key, int arrow) {
        return held.contains(key) || held.contains(arrow) ? 1 : 0;
    }

    public int waveCooldown() {
        return 240 - runes * 40;
    }

    public void update() {
        if (mode != Mode.PLAY) return;
        time++;
        if (shake > 0) shake--;
        if (comboTime > 0 && --comboTime == 0) combo = 0;
        hits.removeIf(hit -> time - hit.birth >= 26);
        if (notice > 0) notice--;
        if (slash > 0) slash--;
        if (parry > 0) parry--;
        if (dodge > 0) dodge--;
        if (recharge > 0) recharge--;
        if (wave > 0) wave--;
        if (waveDelay > 0) waveDelay--;
        hero.tick();
        int dx = axis(VK_D, VK_RIGHT) - axis(VK_A, VK_LEFT);
        int dy = axis(VK_S, VK_DOWN) - axis(VK_W, VK_UP);
        if (hero.stun == 0 && dodge == 0 && pressed.contains(VK_SPACE) && recharge == 0) {
            hero.face(dx, dy);
            slash = parry = 0;
            dodge = 10;
            recharge = 48;
        }
        if (dodge == 0 && slash == 0 && parry == 0 && hero.stun == 0) {
            hero.face(dx, dy);
            if (pressed.contains(VK_K) && hero.cooldown == 0) {
                parry = 12;
                hero.cooldown = 32;
            } else if ((held.contains(VK_J) || pressed.contains(VK_J)) && hero.cooldown == 0) {
                combo = combo % 3 + 1;
                comboTime = 46;
                slash = 14;
                hero.cooldown = 22;
            } else if (pressed.contains(VK_Q) && waveDelay == 0) {
                wave = 18;
                waveDelay = waveCooldown();
                waveX = hero.x;
                waveY = hero.y;
                strike(3.2, true);
            }
            if (pressed.contains(VK_H) && potions > 0 && hero.hp < maxHp) {
                potions--;
                hero.hp = Math.min(maxHp, hero.hp + 3);
            }
            if (pressed.contains(VK_E)) interact();
        }
        pressed.clear();
        if (mode != Mode.PLAY) return;
        if (hero.stun == 0) {
            double speed = dx == 0 && dy == 0 ? 0 : slash > 0 || parry > 0 ? .032 : .078;
            hero.vx += (hero.fx * speed - hero.vx) * .42;
            hero.vy += (hero.fy * speed - hero.vy) * .42;
        }
        if (dodge > 0) hero.move(world, hero.fx * .24, hero.fy * .24);
        else hero.move(world, hero.vx, hero.vy);
        if (slash == 11) strike(combo == 3 ? 2.05 : 1.65, false);
        moveBolts();
        if (mode != Mode.PLAY) return;
        for (Actor enemy : enemies) {
            if (enemy.hp > 0 && enemy.distance(hero) < 12) fight(enemy);
            if (mode == Mode.WON) return;
            if (hero.hp <= 0) {
                mode = Mode.DEAD;
                return;
            }
        }
        enemies.removeIf(enemy -> enemy.hp <= 0);
        objects.removeIf(o -> {
            if (distance(o) > .72) return false;
            if (o.item == Item.COIN) coins++;
            else if (o.item == Item.POTION) potions++;
            else return false;
            return true;
        });
    }

    private void strike(double radius, boolean area) {
        for (Actor e : enemies) {
            double dx = e.x - hero.x, dy = e.y - hero.y;
            double distance = e.distance(hero);
            if (e.hp <= 0 || distance > radius || (!area && dx * hero.fx + dy * hero.fy < distance * .28 && distance > .5)
                    || !world.clearLine(hero.x, hero.y, dx, dy)) continue;
            int damage = e.stun > 20 ? 3 : area || combo == 3 ? 2 : 1;
            hits.add(new Hit(e.x, e.y, damage, time));
            shake = damage > 1 ? 5 : 2;
            e.hp -= damage;
            e.hurt = 9;
            e.stun = e.boss ? 5 : 14;
            if (!e.boss || e.hp > 8 || damage == 3) e.windup = 0;
            e.face(dx, dy);
            e.vx = e.fx * .14;
            e.vy = e.fy * .14;
            if (e.hp <= 0) {
                if (e.boss) mode = Mode.WON;
                else objects.add(new ObjectAt(new Point((int)e.x, (int)e.y),
                        time % 4 == 0 ? Item.POTION : Item.COIN));
            }
        }
    }

    private void fight(Actor e) {
        e.tick();
        if (e.stun > 0) {
            e.move(world, e.vx, e.vy);
            e.vx *= .8;
            e.vy *= .8;
            return;
        }
        double distance = e.distance(hero);
        double reach = e.boss ? 2.1 : 1.25;
        if (e.windup > 0) {
            if (--e.windup > 0) return;
            if (e.caster) {
                fire(e, Math.atan2(e.fy, e.fx));
                e.cooldown = 105;
                return;
            }
            if (e.boss) {
                int count = e.hp <= 8 ? 12 : 8;
                for (int i = 0; i < count; i++) fire(e, Math.PI * 2 * i / count + e.attacks * .31);
                e.attacks++;
            }
            e.cooldown = 52;
            if (distance > reach || dodge > 0 || !world.clearLine(e.x, e.y, hero.x - e.x, hero.y - e.y)) return;
            if (parry > 0) {
                e.stun = 68;
                e.vx = e.vy = 0;
                hero.cooldown = 0;
                say("Pariranje! Udari sada.");
            } else hurt(e.boss ? 2 : 1, e.fx, e.fy);
        } else if (distance < 7 && world.clearLine(e.x, e.y, hero.x - e.x, hero.y - e.y)) {
            e.face(hero.x - e.x, hero.y - e.y);
            if (e.caster && e.cooldown == 0) e.windup = 42;
            else if (e.caster && distance > 3) return;
            else if (e.caster) e.move(world, -.025 * e.fx, -.025 * e.fy);
            else if (distance < reach - .25 && e.cooldown == 0) e.windup = e.boss ? 23 : 32;
            else if (distance > .78) {
                double speed = e.boss ? .049 : .029;
                e.move(world, speed * e.fx, speed * e.fy);
            }
        }
    }

    private void fire(Actor e, double angle) {
        bolts.add(new Bolt(e.x, e.y, Math.cos(angle) * .095, Math.sin(angle) * .095, 94));
    }

    private void moveBolts() {
        var iterator = bolts.listIterator();
        while (iterator.hasNext()) {
            Bolt b = iterator.next();
            double x = b.x + b.dx, y = b.y + b.dy;
            if (mode != Mode.PLAY) return;
            if (b.life <= 1 || world.at((int)x, (int)y).solid()) {
                iterator.remove();
            } else if (Math.hypot(hero.x - x, hero.y - y) < .5) {
                iterator.remove();
                if (parry > 0) {
                    waveX = hero.x;
                    waveY = hero.y;
                    wave = 18;
                    waveDelay = hero.cooldown = 0;
                    strike(3.2, true);
                    say("Pariranje! Talas je spreman.");
                } else hurt(1, b.dx / .095, b.dy / .095);
            } else iterator.set(new Bolt(x, y, b.dx, b.dy, b.life - 1));
        }
    }

    private void hurt(int damage, double dx, double dy) {
        if (hero.hurt > 0 || dodge > 0 || mode != Mode.PLAY) return;
        hero.hp -= damage;
        if (hero.hp <= 0) mode = Mode.DEAD;
        hero.hurt = 60;
        hero.stun = 8;
        hero.vx = -dx * .13;
        hero.vy = -dy * .13;
        shake = 8;
        combo = comboTime = 0;
    }

    private double distance(ObjectAt o) {
        return o.p.distance(hero.x - .5, hero.y - .5);
    }

    public ObjectAt nearby() {
        return objects.stream().filter(o -> o.item != Item.COIN && o.item != Item.POTION)
                .filter(o -> distance(o) < 1.6 && world.clearLine(hero.x, hero.y,
                        o.p.x + .5 - hero.x, o.p.y + .5 - hero.y))
                .min(Comparator.comparingDouble(this::distance)).orElse(null);
    }

    public void say(String text) {
        message = text;
        notice = 110;
    }

    private void interact() {
        ObjectAt o = nearby();
        if (o == null) return;
        switch (o.item) {
            case GUIDE -> {
                mode = Mode.TALK;
                notice = 0;
                if (o.p.x == world.start.x + 2) {
                    hero.hp = maxHp;
                    message = "Mira  /  Izlečila sam te. Nađi tri rune na mapi (M).";
                } else if (o.p.x < world.start.x) {
                    message = "Vuk  /  Kad zver pocrveni, pritisni K pa udari sa J.";
                } else if (coins >= 3) {
                    coins -= 3;
                    potions++;
                    message = "Iva  /  Evo napitka za tri novčića. Popij ga sa H.";
                } else message = "Iva  /  Donesi tri novčića za napitak.";
            }
            case CHEST -> {
                checkpoint = true;
                maxHp++;
                hero.hp = maxHp;
                potions++;
                objects.remove(o);
                say("+1 srce i napitak");
            }
            case RUNE -> {
                if (enemies.stream().anyMatch(e -> o.p.distance(e.x - .5, e.y - .5) < 5)) {
                    say("Prvo porazi čuvare u blizini.");
                    return;
                }
                checkpoint = true;
                runes++;
                waveDelay = 0;
                objects.remove(o);
                say(runes == world.shrines.size() ? "Idi do kapije na jugoistoku!" : "Runa! Talas se puni brže.");
            }
            case GATE -> {
                if (runes < world.shrines.size()) say("Potrebne su sve tri rune.");
                else {
                    objects.remove(o);
                    enemies.add(new Actor(new Point(o.p.x, o.p.y - 2), 16, true));
                    say("Čuvar doline se probudio!");
                }
            }
        }
    }
}
