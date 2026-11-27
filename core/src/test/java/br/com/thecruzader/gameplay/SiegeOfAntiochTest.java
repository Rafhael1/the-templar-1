package br.com.thecruzader.gameplay;

import br.com.thecruzader.input.PlayerInput;
import br.com.thecruzader.level.LevelLoader;
import br.com.thecruzader.level.SiegePlan;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SiegeOfAntiochTest {
    private final GameWorld world = new GameWorld(LevelLoader.load(new FileHandle(System.getProperty("assets.path"))
        .child("levels/antioch/maps/antioch.tmx")), GameRules.DEFAULT);
    private final SiegeOfAntioch siege = world.siege().orElseThrow();
    private final SiegePlan plan = world.level().siege().orElseThrow();

    @Test
    void guardedSuppliesAndMinimumRationsControlTheNegotiation() {
        var depot = plan.depots().getFirst();
        moveTo(SiegePlan.crateX(depot), depot.y());
        assertFalse(siege.secured(0));
        assertTrue(world.arenaEntranceClosed());

        recover(0);
        moveTo(plan.defender().x(), plan.defender().y());
        assertFalse(world.negotiateSiege());
        assertTrue(world.gateLocked());

        recover(1);
        moveTo(plan.defender().x(), plan.defender().y());
        assertTrue(world.negotiateSiege());
        double before = world.time();
        world.update(GameWorld.STEP, PlayerInput.NONE);
        assertEquals(before, world.time());
        world.chooseDecision(1);

        assertEquals(1, siege.reserves());
        assertEquals(6, siege.remaining());
        assertEquals(2, siege.departing());
        assertFalse(world.arenaEntranceClosed());
        assertFalse(world.gateLocked());
        moveTo(world.level().exit().x(), world.level().exit().y());
        assertEquals(GameWorld.State.WON, world.state());
    }

    @Test
    void theFullReserveKeepsEveryoneAndTheGuardedRouteRequiresDefeatingTheGarrison() {
        for (int i = 0; i < plan.depots().size(); i++) recover(i);
        assertEquals(8, siege.remaining());
        assertEquals(0, siege.departing());
        moveTo(plan.defender().x(), plan.defender().y());
        assertTrue(world.negotiateSiege());
        world.chooseDecision(2);
        assertEquals(3, siege.reserves());
        assertEquals(2, siege.guardsLeft());
        assertFalse(world.arenaEntranceClosed());
        assertTrue(world.gateLocked());

        world.enemies().stream().filter(enemy -> world.level().insideArena(enemy.x()))
            .forEach(enemy -> enemy.health = 0);
        moveTo(world.level().exit().x(), world.level().exit().y());
        assertEquals(GameWorld.State.WON, world.state());
    }

    @Test
    void theSortieTriggersOncePerAttemptAndSecuredDepotsSurviveRespawn() {
        recover(0);
        var checkpoint = world.level().checkpoint();
        moveTo(checkpoint.x(), checkpoint.y());
        assertTrue(world.checkpoint());
        assertTrue(world.drainEvents().contains(GameEvent.SIEGE_SORTIE));
        world.update(GameWorld.STEP, PlayerInput.NONE);
        assertFalse(world.drainEvents().contains(GameEvent.SIEGE_SORTIE));

        world.player().health = 0;
        world.update(GameWorld.STEP, PlayerInput.NONE);
        world.respawn();
        assertTrue(siege.secured(0));
        assertEquals(1, siege.reserves());
        assertEquals(checkpoint.x(), world.player().x());
        world.update(GameWorld.STEP, PlayerInput.NONE);
        assertTrue(world.drainEvents().contains(GameEvent.SIEGE_SORTIE));
    }

    private void recover(int index) {
        var depot = plan.depots().get(index);
        world.enemies().stream().filter(enemy -> depot.overlaps(enemy.bounds()))
            .forEach(enemy -> enemy.health = 0);
        moveTo(SiegePlan.crateX(depot), depot.y());
        assertTrue(siege.secured(index));
    }

    private void moveTo(double x, double y) {
        world.player().x = x;
        world.player().y = y;
        world.update(GameWorld.STEP, PlayerInput.NONE);
    }
}
