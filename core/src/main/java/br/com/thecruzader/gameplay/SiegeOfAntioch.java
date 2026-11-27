package br.com.thecruzader.gameplay;

import br.com.thecruzader.level.Bounds;
import br.com.thecruzader.level.LevelData;
import br.com.thecruzader.level.SiegePlan;

import java.util.ArrayList;
import java.util.List;

public final class SiegeOfAntioch {
    public enum Agreement {RATIONS, WATCH}

    public static final int REQUIRED_DEPOTS = 2;
    private static final int SOLDIERS = 8;
    private final LevelData level;
    private final SiegePlan plan;
    private final boolean[] secured;
    private final List<List<Enemy>> depotGuards = new ArrayList<>();
    private final List<Enemy> garrison = new ArrayList<>();
    private int recovered;
    private boolean negotiating, sortieLaunched;
    private Agreement agreement;

    SiegeOfAntioch(LevelData level) {
        this.level = level;
        plan = level.siege().orElseThrow();
        secured = new boolean[plan.depots().size()];
        for (var depot : plan.depots()) depotGuards.add(new ArrayList<>());
    }

    void populate(List<Enemy> enemies) {
        negotiating = false;
        sortieLaunched = false;
        garrison.clear();
        depotGuards.forEach(List::clear);
        for (var spawn : level.enemies()) {
            if (level.insideArena(spawn.x()) || plan.inSortie(spawn)) continue;
            int index = plan.depotOf(spawn);
            if (index >= 0 && secured[index]) continue;
            var enemy = new Enemy(spawn);
            enemies.add(enemy);
            if (index >= 0) depotGuards.get(index).add(enemy);
        }
        if (agreement == Agreement.WATCH) addGarrison(enemies);
    }

    void launchSortie(Player player, List<Enemy> enemies, List<GameEvent> events) {
        if (sortieLaunched || player.x() < plan.sortie().x() - 600) return;
        sortieLaunched = true;
        for (var spawn : level.enemies())
            if (plan.inSortie(spawn)) enemies.add(new Enemy(spawn));
        events.add(GameEvent.SIEGE_SORTIE);
    }

    void recoverSupplies(Player player, List<GameEvent> events) {
        if (agreement != null) return;
        for (int i = 0; i < secured.length; i++) {
            var depot = plan.depots().get(i);
            var crate = new Bounds(SiegePlan.crateX(depot) - 41, depot.y(), 82, 58);
            if (!secured[i] && crate.overlaps(player.bounds())
                && depotGuards.get(i).stream().noneMatch(enemy -> enemy.health() > 0)) {
                secured[i] = true;
                recovered++;
                events.add(GameEvent.SIEGE_SUPPLIES);
            }
        }
    }

    public boolean atUnsecuredDepot(Player player) {
        if (agreement != null) return false;
        for (int i = 0; i < secured.length; i++)
            if (!secured[i] && plan.depots().get(i).overlaps(player.bounds())) return true;
        return false;
    }

    public boolean nearDefender(Player player) {
        var defender = plan.defender();
        return agreement == null && Math.abs(defender.x() - player.x() - Player.WIDTH / 2) <= 76
            && Math.abs(defender.y() - player.y()) <= 44;
    }

    boolean beginNegotiation(Player player) {
        negotiating = nearDefender(player) && ready();
        return negotiating;
    }

    void leaveNegotiation() {
        negotiating = false;
    }

    void choose(int option, List<Enemy> enemies, List<GameEvent> events) {
        if (!negotiating) throw new IllegalStateException("The defender must be negotiating");
        agreement = switch (option) {
            case 1 -> Agreement.RATIONS;
            case 2 -> Agreement.WATCH;
            default -> throw new IllegalArgumentException("Unknown negotiation option: " + option);
        };
        negotiating = false;
        if (agreement == Agreement.WATCH) addGarrison(enemies);
        events.add(GameEvent.SIEGE_AGREEMENT);
    }

    private void addGarrison(List<Enemy> enemies) {
        for (var spawn : level.enemies()) {
            if (!level.insideArena(spawn.x())) continue;
            var guard = new Enemy(spawn);
            garrison.add(guard);
            enemies.add(guard);
        }
    }

    public boolean ready() {
        return recovered >= REQUIRED_DEPOTS;
    }

    public boolean secured(int depot) {
        return secured[depot];
    }

    public boolean negotiating() {
        return negotiating;
    }

    public int recovered() {
        return recovered;
    }

    public int reserves() {
        return recovered - (agreement == Agreement.RATIONS ? 1 : 0);
    }

    public int departing() {
        return (secured.length - recovered) * 2;
    }

    public int remaining() {
        return SOLDIERS - departing();
    }

    public Agreement agreement() {
        return agreement;
    }

    public int guardsLeft() {
        return (int) garrison.stream().filter(enemy -> enemy.health() > 0).count();
    }

    public boolean passageOpen() {
        return agreement != null && guardsLeft() == 0;
    }
}
