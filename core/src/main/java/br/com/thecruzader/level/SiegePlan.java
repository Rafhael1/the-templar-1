package br.com.thecruzader.level;

import java.util.List;
import java.util.Objects;

public record SiegePlan(List<Bounds> depots, LevelData.Point defender, Bounds sortie) implements LevelObjective {
    public SiegePlan {
        depots = List.copyOf(depots);
        Objects.requireNonNull(defender, "Siege requires a defender");
        Objects.requireNonNull(sortie, "Siege requires a sortie");
        if (depots.size() != 3) throw new IllegalArgumentException("Siege requires three supply depots");
        for (int i = 1; i < depots.size(); i++)
            if (depots.get(i - 1).right() > depots.get(i).x())
                throw new IllegalArgumentException("Siege depots must follow road order and may not overlap");
    }

    public static double crateX(Bounds depot) {
        return depot.x() + depot.width() / 2;
    }

    public boolean inSortie(LevelData.Spawn enemy) {
        return overlaps(sortie, enemy);
    }

    static boolean overlaps(Bounds zone, LevelData.Spawn enemy) {
        return zone.overlaps(new Bounds(enemy.x(), enemy.y(), enemy.kind().width, enemy.kind().height));
    }

    public int depotOf(LevelData.Spawn enemy) {
        for (int i = 0; i < depots.size(); i++)
            if (overlaps(depots.get(i), enemy)) return i;
        return -1;
    }
}
