package br.com.thecruzader.level;

import java.util.List;

/**
 * Map-authored water, shade, decision stops and the final sandstorm.
 */
public record CrossingPlan(List<Bounds> water, List<Bounds> shade, List<LevelData.Point> decisions,
                           Bounds storm) implements LevelObjective {
    public CrossingPlan {
        water = List.copyOf(water);
        shade = List.copyOf(shade);
        decisions = List.copyOf(decisions);
        java.util.Objects.requireNonNull(storm);
        if (water.isEmpty() || shade.isEmpty() || decisions.size() != 3)
            throw new IllegalArgumentException("Crossing requires water, shade and three decision stops");
        if (decisions.get(0).x() >= decisions.get(1).x() || decisions.get(1).x() >= decisions.get(2).x())
            throw new IllegalArgumentException("Crossing decisions must follow route, water, cargo order");
    }
}
