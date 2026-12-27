import main.Game;
import main.View;
import tile.World;
import java.awt.Point;
import java.util.*;
import static java.awt.event.KeyEvent.*;

public class Smoke {
    static void reachable(World world) {
        Set<Point> seen = new HashSet<>();
        Queue<Point> queue = new ArrayDeque<>();
        queue.add(world.start);
        while (!queue.isEmpty()) {
            Point p = queue.remove();
            if (!seen.add(p)) continue;
            for (Point next : List.of(new Point(p.x + 1, p.y), new Point(p.x - 1, p.y),
                    new Point(p.x, p.y + 1), new Point(p.x, p.y - 1))) {
                if (world.free(next.x + .5, next.y + .5)) queue.add(next);
            }
        }
        assert seen.containsAll(world.clearings);
        for (Point p : world.camps) {
            assert seen.contains(new Point(p.x - 3, p.y + 1));
            assert seen.contains(new Point(p.x + 2, p.y - 1));
            assert world.at(p.x - 4, p.y - 3) == World.Ground.HOUSE;
            assert world.at(p.x + 4, p.y - 3) == World.Ground.HOUSE;
        }
    }

    static void tap(Game game, int key) {
        game.key(key, true);
        game.key(key, false);
        game.update();
    }

    public static void main(String[] args) throws Exception {
        Game ranged = new Game(712);
        ranged.enemies.clear();
        ranged.waveDelay = 200;
        ranged.bolts.add(new Game.Bolt(ranged.hero.x, ranged.hero.y + .51, 0, -.095, 10));
        tap(ranged, VK_K);
        assert ranged.bolts.isEmpty() && ranged.hero.hp == 6 && ranged.waveDelay == 0;
        Game combo = new Game(712);
        combo.key(VK_J, true);
        for (int i = 0; i < 45; i++) combo.update();
        assert combo.combo == 3;
        tap(combo, VK_SPACE);
        assert combo.slash == 0 && combo.dodge > 0;
        for (int seed = 0; seed < 100; seed++) reachable(new World(seed));
        Game game = new Game(712);
        reachable(game.world);
        View view = new View();
        view.render(game);
        tap(game, VK_M);
        view.render(game);
        assert game.time == 0;
        tap(game, VK_M);
        var e = game.enemies.get(0);
        e.x = game.hero.x;
        e.y = game.hero.y + .8;
        e.caster = false;
        e.windup = 1;
        tap(game, VK_K);
        assert e.stun > 0 && game.hero.hp == 6;
        game.key(VK_J, true);
        for (int i = 0; i < 20; i++) game.update();
        assert !game.enemies.contains(e);
        game.key(VK_J, false);
        for (int i = 0; i < 20; i++) game.update();
        game.hero.hp = 3;
        int inventory = game.potions;
        tap(game, VK_H);
        assert game.hero.hp == 6 && game.potions == inventory - 1;
        for (Point p : game.world.shrines) {
            game.hero.x = p.x + .5;
            game.hero.y = p.y + .5;
            tap(game, VK_E);
            game.enemies.removeIf(enemy -> enemy.distance(game.hero) < 5);
            tap(game, VK_E);
        }
        assert game.runes == 3 && game.waveCooldown() == 120;
        var temp = java.nio.file.Files.createTempDirectory("dolina-test");
        var slot = new main.Checkpoint(temp.resolve("game.sav"));
        slot.save(game);
        Game restored = slot.load(712);
        assert restored.runes == 3 && restored.potions == game.potions;
        assert restored.objects.stream().noneMatch(o -> o.item() == Game.Item.RUNE);
        java.nio.file.Files.delete(temp.resolve("game.sav"));
        java.nio.file.Files.delete(temp);
        game.hero.x = game.world.gate.x + .5;
        game.hero.y = game.world.gate.y + .5;
        tap(game, VK_E);
        assert game.enemies.stream().anyMatch(enemy -> enemy.boss);
        game.enemies.removeIf(enemy -> !enemy.boss);
        var boss = game.enemies.get(0);
        boss.hp = 2;
        tap(game, VK_Q);
        assert game.mode == Game.Mode.WON;
        System.out.println("OK");
    }
}
