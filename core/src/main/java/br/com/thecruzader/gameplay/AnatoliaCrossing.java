package br.com.thecruzader.gameplay;

import br.com.thecruzader.level.CrossingPlan;

/**
 * Expedition logistics. Environmental harm has one visible meter and a five-second warning.
 */
public final class AnatoliaCrossing {
    public enum Decision {ROUTE, WATER, CARGO}

    public record Snapshot(double water, double food, double heat, double exposure, int decisions,
                           int route, int wounded, int equipment, int animals) {
    }

    private final CrossingPlan plan;
    private double water = 72, food = 78, heat = 12, exposure;
    private int decisions, route, wounded = 6, equipment = 6, animals = 4;
    private Decision pending;
    private int treatedWounded;
    private Snapshot checkpoint;

    AnatoliaCrossing(CrossingPlan plan) {
        this.plan = plan;
    }

    void update(double dt, Player player, java.util.List<GameEvent> events) {
        if (decisions < 3 && player.x >= plan.decisions().get(decisions).x()) {
            pending = Decision.values()[decisions];
            player.x = plan.decisions().get(decisions).x();
            player.previousX = player.x;
            player.vx = 0;
            return;
        }
        boolean shade = shaded(player), waterSource = atWater(player);
        boolean walking = Math.abs(player.vx) > 1;
        water = Math.max(0, water - dt * (walking ? .42 : .18));
        food = Math.max(0, food - dt * (walking ? .20 : .08));
        if (waterSource) water = Math.min(100, water + dt * 10);
        heat = Math.max(0, Math.min(100, heat + dt * (shade ? -8 : storm(player) ? 6.5 : 1.0)));
        if (heat >= 100 || water <= 0 || food <= 0) {
            exposure += dt;
            if (exposure >= 5) {
                exposure = 0;
                player.health = Math.max(0, player.health - 1);
                player.hurtFlash = .28;
                events.add(GameEvent.HURT);
                player.recordDamage(water <= 0 ? Player.DamageCause.THIRST
                    : food <= 0 ? Player.DamageCause.HUNGER : Player.DamageCause.HEAT);
                if (storm(player) && decisionsComplete() && wounded > 0) {
                    wounded--;
                    events.add(GameEvent.CARAVAN_EVACUATION);
                }
            }
        } else exposure = 0;
    }

    public void choose(int option, Player player) {
        if (pending == null) throw new IllegalStateException("No crossing decision is pending");
        if (option != 1 && option != 2) throw new IllegalArgumentException("Choice must be 1 or 2");
        switch (pending) {
            case ROUTE -> {
                route = option;
                if (option == 1) {
                    food -= 24;
                    water -= 14;
                    heat = Math.max(0, heat - 10);
                } else {
                    food -= 10;
                    water -= 28;
                    heat += 18;
                }
                // Both paths are physically authored; the upper path begins above the dry riverbed.
                player.x += 80;
                player.y = plan.decisions().getFirst().y() + (option == 1 ? 128 : 0);
                player.previousX = player.x;
                player.previousY = player.y;
                player.vy = 0;
            }
            case WATER -> {
                if (option == 1) {
                    food = Math.max(0, food - 18);
                    water = Math.min(100, water + 36);
                    heat = Math.max(0, heat - 15);
                }
            }
            case CARGO -> {
                animals = 2;
                if (option == 1) {
                    wounded = 6;
                    equipment = 2;
                } else {
                    wounded = 2;
                    equipment = 6;
                }
            }
        }
        water = Math.max(0, Math.min(100, water));
        food = Math.max(0, Math.min(100, food));
        heat = Math.max(0, Math.min(100, heat));
        decisions++;
        pending = null;
    }

    public Decision pendingDecision() {
        return pending;
    }

    public boolean decisionsComplete() {
        return decisions == 3;
    }

    public double water() {
        return water;
    }

    public double food() {
        return food;
    }

    public double heat() {
        return heat;
    }

    public int animals() {
        return animals;
    }

    public int wounded() {
        return wounded;
    }

    public int treatedWounded() {
        return treatedWounded;
    }

    void treatWoundedAtShelter() {
        // Each treatment consumes one portion from both remaining reserves.
        treatedWounded = Math.min(wounded, (int) Math.min(water / 8, food / 6));
        water -= treatedWounded * 8;
        food -= treatedWounded * 6;
    }

    public int evacuated() {
        return decisionsComplete() ? 8 - equipment - wounded : 0;
    }

    public int equipment() {
        return equipment;
    }

    public int route() {
        return route;
    }

    public double harmInSeconds() {
        return Math.max(0, 5 - exposure);
    }

    public boolean inDanger() {
        return water <= 0 || food <= 0 || heat >= 100;
    }

    public boolean shaded(Player p) {
        return plan.shade().stream().anyMatch(zone -> zone.overlaps(p.bounds()));
    }

    public boolean atWater(Player p) {
        return plan.water().stream().anyMatch(zone -> zone.overlaps(p.bounds()));
    }

    public boolean storm(Player p) {
        return plan.storm().overlaps(p.bounds());
    }

    public double movementScale() {
        return decisionsComplete() && equipment == 2 ? .85 : 1;
    }

    public CrossingPlan plan() {
        return plan;
    }

    void saveCheckpoint() {
        water = Math.min(100, water + 20);
        food = Math.min(100, food + 12);
        heat = 0;
        exposure = 0;
        checkpoint = snapshot();
    }

    public Snapshot snapshot() {
        return new Snapshot(water, food, heat, exposure, decisions, route, wounded, equipment, animals);
    }

    void respawn() {
        if (checkpoint == null) {
            water = 72;
            food = 78;
            heat = 12;
            exposure = 0;
            decisions = 0;
            route = 0;
            wounded = 6;
            equipment = 6;
            animals = 4;
        } else {
            water = checkpoint.water();
            food = checkpoint.food();
            heat = checkpoint.heat();
            exposure = checkpoint.exposure();
            decisions = checkpoint.decisions();
            route = checkpoint.route();
            wounded = checkpoint.wounded();
            equipment = checkpoint.equipment();
            animals = checkpoint.animals();
        }
        pending = null;
    }
}
