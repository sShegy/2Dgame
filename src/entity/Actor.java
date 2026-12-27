package entity;

import tile.World;
import java.awt.Point;

public final class Actor {
    public double x, y, vx, vy, fx, fy = 1;
    public int hp, hurt, stun, windup, cooldown;
    public final boolean boss;
    public boolean caster;
    public int attacks;

    public Actor(Point spawn, int health, boolean boss) {
        x = spawn.x + .5;
        y = spawn.y + .5;
        hp = health;
        this.boss = boss;
    }

    public double distance(Actor other) {
        return Math.hypot(x - other.x, y - other.y);
    }

    public void face(double dx, double dy) {
        double length = Math.hypot(dx, dy);
        if (length > 0) {
            fx = dx / length;
            fy = dy / length;
        }
    }

    public void move(World world, double dx, double dy) {
        if (world.free(x + dx, y)) x += dx;
        else vx = 0;
        if (world.free(x, y + dy)) y += dy;
        else vy = 0;
    }

    public void tick() {
        if (hurt > 0) hurt--;
        if (stun > 0) stun--;
        if (cooldown > 0) cooldown--;
    }
}
