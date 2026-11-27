package br.com.thecruzader.gameplay;

import br.com.thecruzader.input.PlayerInput;
import br.com.thecruzader.level.*;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnatoliaCrossingTest {
    private final FileHandle assets = new FileHandle(System.getProperty("assets.path"));
    private final LevelData level = LevelLoader.load(assets.child("levels/anatolia/maps/anatolia.tmx"));

    private GameWorld world() {
        return new GameWorld(level, GameRules.DEFAULT, List.of(SpecialAbility.GOLDEN_STRIKE, SpecialAbility.BOW), () -> {
        });
    }

    private void stop(GameWorld w, int index) {
        var p = level.crossing().orElseThrow().decisions().get(index);
        w.player().x = p.x();
        w.player().y = p.y();
        w.update(GameWorld.STEP, PlayerInput.NONE);
    }

    @Test
    void choicesFreezeTheWholeSimulationAndMustBeResolvedInOrder() {
        var w = world();
        stop(w, 0);
        var crossing = w.crossing().orElseThrow();
        assertEquals(AnatoliaCrossing.Decision.ROUTE, crossing.pendingDecision());
        var before = crossing.snapshot();
        double time = w.time();
        for (int tick = 0; tick < 600; tick++)
            w.update(GameWorld.STEP, new PlayerInput(1, true, true, true, false, false, 0));
        assertEquals(before, crossing.snapshot());
        assertEquals(time, w.time());
        assertThrows(IllegalArgumentException.class, () -> w.chooseCrossing(3));
        w.setPaused(true);
        assertThrows(IllegalStateException.class, () -> w.chooseCrossing(1));
        w.setPaused(false);
        w.chooseCrossing(1);
        assertEquals(192, w.player().y());
        assertEquals(1, crossing.route());
        assertThrows(IllegalStateException.class, () -> w.chooseCrossing(1));
    }

    @Test
    void theTwoRoutesHaveDifferentPositionsAndExplicitSupplyCosts() {
        for (int option = 1; option <= 2; option++) {
            var w = world();
            stop(w, 0);
            var c = w.crossing().orElseThrow();
            double water = c.water(), food = c.food(), heat = c.heat();
            w.chooseCrossing(option);
            assertEquals(water - (option == 1 ? 14 : 28), c.water(), .001);
            assertEquals(food - (option == 1 ? 24 : 10), c.food(), .001);
            assertEquals(option == 1 ? heat - 10 : heat + 18, c.heat(), .001);
            assertEquals(option == 1 ? 192 : 64, w.player().y());
            assertTrue(level.solids().stream().anyMatch(s -> s.top() == w.player().y() && s.x() <= w.player().x() && s.right() >= w.player().x() + 28));
        }
    }

    @Test
    void everyCombinationCanReachShelterWithThreeHeartsWithoutEnvironmentalDamage() {
        for (int route = 1; route <= 2; route++)
            for (int water = 1; water <= 2; water++)
                for (int cargo = 1; cargo <= 2; cargo++) {
                    var w = world();
                    var c = w.crossing().orElseThrow();
                    // Isolate route geometry and logistics; the desktop smoke test handles the live road encounters.
                    w.enemies().forEach(e -> e.health = 0);
                    for (int tick = 0; tick < 120 * 120 && w.state() == GameWorld.State.PLAYING; tick++) {
                        if (c.pendingDecision() != null) w.chooseCrossing(switch (c.pendingDecision()) {
                            case ROUTE -> route;
                            case WATER -> water;
                            case CARGO -> cargo;
                        });
                        var p = w.player();
                        boolean jump = p.grounded() && level.solids().stream().anyMatch(s -> s.top() > p.y()
                            && s.x() >= p.x() + 28 && s.x() - p.x() - 28 < 85 && s.top() - p.y() < 160);
                        w.update(GameWorld.STEP, new PlayerInput(1, jump, false, false, false, false, -1));
                        for (var mule : w.caravan().orElseThrow().mules())
                            for (Bounds solid : level.solids())
                                assertFalse(solid.overlaps(mule.bounds()), "Mule penetrated solid terrain");

                    }
                    assertEquals(GameWorld.State.WON, w.state(), "route=" + route + " water=" + water + " cargo=" + cargo + " x=" + w.player().x() + " resources=" + c.snapshot());
                    assertEquals(3, w.player().health());
                    assertEquals(cargo == 1 ? 6 : 2, c.wounded());
                    assertEquals(cargo == 1 ? 2 : 6, c.equipment());
                    assertEquals(2, c.animals());
                    assertTrue(w.checkpoint());
                    var mules = w.caravan().orElseThrow().mules();
                    assertEquals(2, mules.size());
                    assertTrue(mules.stream().allMatch(mule -> mule.bounds().x() > level.arena().x()), "Convoy must cross into the shelter");
                }
    }

    @Test
    void shadeCoolsWaterRefillsAndWarningsPrecedeEachEnvironmentalHeart() {
        var c = new AnatoliaCrossing(level.crossing().orElseThrow());
        var p = new Player(level.spawn(), GameRules.DEFAULT);
        var events = new ArrayList<GameEvent>();
        for (var stop : c.plan().decisions()) {
            p.x = stop.x();
            p.y = stop.y();
            c.update(.02, p, events);
            c.choose(1, p);
        }
        p.x = 112;
        p.y = 64;
        while (!c.inDanger()) c.update(.02, p, events);
        assertEquals(3, p.health());
        assertEquals(5, c.harmInSeconds(), .03);
        for (int i = 0; i < 200; i++) c.update(.02, p, events);
        assertEquals(3, p.health());
        for (int i = 0; i < 52; i++) c.update(.02, p, events);
        assertEquals(2, p.health());
        assertEquals(Player.DamageCause.HEAT, p.lastDamageCause());
        assertTrue(events.contains(GameEvent.HURT));
        var cistern = c.plan().water().getFirst();
        p.x = cistern.x();
        p.y = cistern.y();
        for (int i = 0; i < 650; i++) c.update(.02, p, events);
        assertEquals(0, c.heat(), .01);
        assertEquals(100, c.water(), .01);
        assertFalse(c.inDanger());
        assertEquals(2, p.health());
    }

    @Test
    void thirstAndHungerNameTheDepletedResourceAndAllowFiveSecondsToReact() {
        for (boolean thirst : new boolean[]{true, false}) {
            var c = new AnatoliaCrossing(level.crossing().orElseThrow());
            var p = new Player(level.spawn(), GameRules.DEFAULT);
            var events = new ArrayList<GameEvent>();
            for (var stop : c.plan().decisions()) {
                p.x = stop.x();
                p.y = stop.y();
                c.update(.02, p, events);
                c.choose(thirst ? 2 : 1, p);
            }
            // A shaded dry stop empties only water; a shaded cistern empties only food.
            var cistern = c.plan().water().getFirst();
            p.x = thirst ? 350 : cistern.x();
            p.y = thirst ? 64 : cistern.y();
            for (int tick = 0; tick < 100_000 && !c.inDanger(); tick++) c.update(.02, p, events);
            assertTrue(c.inDanger());
            assertEquals(3, p.health());
            for (int tick = 0; tick < 251; tick++) c.update(.02, p, events);
            assertEquals(2, p.health());
            assertEquals(thirst ? Player.DamageCause.THIRST : Player.DamageCause.HUNGER, p.lastDamageCause());
        }
    }

    @Test
    void checkpointRestocksAndRestoresTheSameDecisionsCargoAndSpecialsAfterDeath() {
        var w = world();
        var c = w.crossing().orElseThrow();
        for (int i = 0; i < 3; i++) {
            stop(w, i);
            w.chooseCrossing(1);
        }
        double food = c.food();
        w.player().x = level.checkpoint().x();
        w.player().y = 64;
        w.update(GameWorld.STEP, PlayerInput.NONE);
        assertTrue(w.checkpoint());
        var saved = c.snapshot();
        assertEquals(100, saved.water());
        assertEquals(food + 12, saved.food(), .01);
        assertEquals(0, saved.heat());
        w.player().x = 8200;
        w.player().health = 0;
        w.update(GameWorld.STEP, PlayerInput.NONE);
        w.respawn();
        assertEquals(saved, c.snapshot());
        assertEquals(level.checkpoint().x(), w.player().x());
        assertEquals(3, w.player().specialCharges(0));
        assertEquals(3, w.player().specialCharges(1));
        assertNull(c.pendingDecision());
        assertTrue(c.decisionsComplete());
        assertFalse(w.gateLocked());
    }

    @Test
    void stormDamageEvacuatesWoundedAndChangesWhoArrivesAtShelter() {
        var w = world();
        var c = w.crossing().orElseThrow();
        w.enemies().forEach(enemy -> enemy.health = 0);
        for (int i = 0; i < 3; i++) {
            stop(w, i);
            w.chooseCrossing(1);
        }
        w.player().x = c.plan().storm().x() + 30;
        for (int tick = 0; tick < 40 * 120 && c.evacuated() == 0; tick++)
            w.update(GameWorld.STEP, PlayerInput.NONE);
        assertEquals(1, c.evacuated());
        assertEquals(5, c.wounded());
        assertEquals(.85, c.movementScale());
        assertTrue(w.drainEvents().contains(GameEvent.CARAVAN_EVACUATION));
        w.player().x = level.exit().x();
        w.update(GameWorld.STEP, PlayerInput.NONE);
        assertEquals(GameWorld.State.WON, w.state());
        assertEquals(5, c.wounded());
        assertEquals(2, c.equipment());
    }

    @Test
    void rationsAndWaterChoicesChangeHowManyWoundedAreTreatedAtTheExit() {
        for (int waterChoice = 1; waterChoice <= 2; waterChoice++) {
            var w = world();
            var c = w.crossing().orElseThrow();
            for (int i = 0; i < 3; i++) {
                stop(w, i);
                w.chooseCrossing(i == 1 ? waterChoice : 1);
            }
            // Start the final treatment with water topping up from a cistern on both branches.
            var cistern = c.plan().water().getFirst();
            w.player().x = cistern.x();
            w.player().y = cistern.y();
            w.enemies().forEach(enemy -> enemy.health = 0);
            for (int tick = 0; tick < 600; tick++) w.update(GameWorld.STEP, PlayerInput.NONE);
            w.player().x = level.exit().x();
            w.player().y = level.exit().y();
            w.update(GameWorld.STEP, PlayerInput.NONE);
            assertEquals(GameWorld.State.WON, w.state());
            assertEquals(waterChoice == 1 ? 5 : 6, c.treatedWounded());
            assertTrue(c.food() < (waterChoice == 1 ? 6 : 24));
        }
    }

    @Test
    void deathBeforeCheckpointRestartsChoicesAndTheExitCannotBypassThem() {
        var w = world();
        w.player().x = level.exit().x();
        w.update(GameWorld.STEP, PlayerInput.NONE);
        assertNotEquals(GameWorld.State.WON, w.state());
        assertEquals(AnatoliaCrossing.Decision.ROUTE, w.crossing().orElseThrow().pendingDecision());
        w.chooseCrossing(2);
        w.player().health = 0;
        w.update(GameWorld.STEP, PlayerInput.NONE);
        w.respawn();
        assertEquals(0, w.crossing().orElseThrow().route());
        assertEquals(4, w.crossing().orElseThrow().animals());
        assertThrows(IllegalStateException.class, w::boss);
    }
}
