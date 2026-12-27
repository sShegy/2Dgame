package main;

import java.awt.Point;
import java.io.*;
import java.nio.file.*;
import java.util.Comparator;

// Persist permanent upgrades and cleared landmarks. Encounters reset on return.
public final class Checkpoint {
    private final Path file;

    public Checkpoint(Path file) {
        this.file = file;
    }

    public void save(Game game) throws IOException {
        Point camp = game.world.camps.stream().min(Comparator.comparingDouble(
                p -> p.distance(game.hero.x - .5, game.hero.y - .5))).orElseThrow();
        Path dir = file.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path temp = Files.createTempFile(dir, "dolina", ".tmp");
        try {
            try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(temp))) {
                out.writeUTF("Dolina-1");
                out.writeInt(game.world.camps.indexOf(camp));
                out.writeInt(game.coins);
                out.writeInt(game.potions);
                for (Point p : game.world.shrines) out.writeBoolean(collected(game, p, Game.Item.RUNE));
                for (Point p : game.world.camps) out.writeBoolean(collected(game, new Point(p.x - 3, p.y + 1), Game.Item.CHEST));
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private boolean collected(Game game, Point point, Game.Item item) {
        return game.objects.stream().noneMatch(o -> o.item() == item && point.equals(o.p()));
    }

    public Game load(long seed) {
        Game game = new Game(seed);
        if (Files.notExists(file)) return game;
        try (DataInputStream in = new DataInputStream(Files.newInputStream(file))) {
            if (!in.readUTF().equals("Dolina-1")) throw new IOException();
            int index = in.readInt();
            if (index < 0 || index >= game.world.camps.size()) throw new IOException();
            Point camp = game.world.camps.get(index);
            game.hero.x = camp.x + .5;
            game.hero.y = camp.y + .5;
            game.coins = in.readInt();
            game.potions = in.readInt();
            if (game.coins < 0 || game.potions < 0) throw new IOException();
            for (Point p : game.world.shrines) {
                if (!in.readBoolean()) continue;
                game.runes++;
                game.objects.remove(new Game.ObjectAt(p, Game.Item.RUNE));
            }
            for (Point p : game.world.camps) {
                if (!in.readBoolean()) continue;
                game.maxHp++;
                game.objects.remove(new Game.ObjectAt(new Point(p.x - 3, p.y + 1), Game.Item.CHEST));
            }
            game.hero.hp = game.maxHp;
            game.say("Povratak u naselje");
            return game;
        } catch (IOException ex) {
            Game fresh = new Game(seed);
            fresh.say("Greška pri učitavanju pozicije");
            return fresh;
        }
    }
}
