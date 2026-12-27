package tile;

import java.awt.Point;
import java.util.*;

public final class World {
    public enum Ground {
        GRASS, ROAD, BRIDGE, WATER, TREE, ROCK, HOUSE;

        public boolean solid() {
            return this == WATER || this == TREE || this == ROCK || this == HOUSE;
        }
    }

    public static final int WIDTH = 128, HEIGHT = 104;
    public final Point start = new Point(64, 52);
    public final List<Point> shrines = List.of(new Point(14, 16), new Point(110, 24), new Point(28, 90));
    public final Point gate = new Point(110, 88);
    public final List<Point> camps = List.of(start, new Point(34, 32), new Point(92, 66));
    public final List<Point> clearings = new ArrayList<>();
    private final Ground[][] tiles = new Ground[HEIGHT][WIDTH];

    public World(long seed) {
        Random random = new Random(seed);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                double forest = Math.sin(x * .27) + Math.cos(y * .38) + Math.sin((x + y) * .19);
                tiles[y][x] = forest + random.nextDouble() > 1.65 ? Ground.TREE :
                        random.nextInt(30) == 0 ? Ground.ROCK : Ground.GRASS;
                if (Math.abs(x - 48 - 6 * Math.sin(y * .12)) < 2.5 ||
                        Math.abs(y - 76 - 4 * Math.sin(x * .14)) < 2) tiles[y][x] = Ground.WATER;
            }
        }
        clearings.addAll(camps);
        clearings.addAll(shrines);
        clearings.add(gate);
        for (int y = 12; y < HEIGHT - 6; y += 18) {
            for (int x = 10; x < WIDTH - 6; x += 20) {
                Point site = new Point(x + random.nextInt(6), y + random.nextInt(5));
                if (clearings.stream().noneMatch(p -> p.distance(site) < 10)) clearings.add(site);
            }
        }
        // Connect nearby landmarks first to keep paths local and avoid giant intersections.
        List<Point> connected = new ArrayList<>(List.of(start));
        List<Point> pending = new ArrayList<>(clearings);
        pending.remove(start);
        while (!pending.isEmpty()) {
            double best = Double.MAX_VALUE;
            Point from = null, to = null;
            for (Point a : connected) {
                for (Point b : pending) {
                    double length = a.distanceSq(b);
                    if (length < best) {
                        best = length;
                        from = a;
                        to = b;
                    }
                }
            }
            trail(from, to, random);
            connected.add(to);
            pending.remove(to);
        }
        for (Point p : clearings) {
            for (int y = p.y - 4; y <= p.y + 4; y++) {
                for (int x = p.x - 4; x <= p.x + 4; x++) {
                    if (p.distance(x, y) <= 4.5 && at(x, y).solid()) tiles[y][x] = Ground.GRASS;
                }
            }
        }
        for (Point camp : camps) village(camp);
    }

    private void trail(Point from, Point to, Random random) {
        int steps = (int)Math.ceil(from.distance(to) * 2);
        double bend = random.nextDouble(-2.5, 2.5);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double)steps;
            double offset = Math.sin(t * Math.PI) * bend;
            int x = (int)Math.round(from.x + t * (to.x - from.x) + offset);
            int y = (int)Math.round(from.y + t * (to.y - from.y) - offset);
            for (int row = y - 1; row <= y + 1; row++) {
                for (int col = x - 1; col <= x + 1; col++) {
                    Ground old = at(col, row);
                    tiles[row][col] = old == Ground.WATER || old == Ground.BRIDGE
                            ? Ground.BRIDGE : Ground.ROAD;
                }
            }
        }
    }

    private void village(Point camp) {
        for (int y = -6; y <= 5; y++) {
            for (int x = -9; x <= 9; x++) {
                int col = camp.x + x, row = camp.y + y;
                if (Math.abs(x) + Math.abs(y) > 12) continue;
                boolean path = Math.abs(y) <= 1 || Math.abs(x) <= 1 || y < 0 && (x == -4 || x == 4);
                boolean grove = Math.abs(x) >= 7 && Math.abs(y) >= 3 || y == -6;
                tiles[row][col] = path ? Ground.ROAD : grove && at(col, row) != Ground.ROAD ? Ground.TREE : Ground.GRASS;
            }
        }
        for (int x : new int[]{-4, 4}) {
            for (int y = -4; y <= -3; y++) {
                Arrays.fill(tiles[camp.y + y], camp.x + x - 2, camp.x + x + 3, Ground.HOUSE);
            }
        }
    }

    public Ground at(int x, int y) {
        if (x < 1 || y < 1 || x >= WIDTH - 1 || y >= HEIGHT - 1) return Ground.TREE;
        return tiles[y][x];
    }

    public boolean free(double x, double y) {
        for (int row = (int)Math.floor(y - .23); row <= Math.floor(y + .23); row++) {
            for (int col = (int)Math.floor(x - .29); col <= Math.floor(x + .29); col++) {
                if (at(col, row).solid()) return false;
            }
        }
        return true;
    }

    public boolean clearLine(double x, double y, double dx, double dy) {
        int steps = (int)Math.ceil(Math.hypot(dx, dy) * 4);
        for (int i = 1; i <= steps; i++) {
            if (at((int)(x + dx * i / steps), (int)(y + dy * i / steps)).solid()) return false;
        }
        return true;
    }
}
