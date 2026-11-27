package br.com.thecruzader.gameplay;

import br.com.thecruzader.level.Bounds;

import java.util.List;

final class SpearmanBehavior extends GroundEnemyBehavior {
    private static final double THROW_WINDUP = .14, REARM = .12;

    SpearmanBehavior() {
        super(3, 104, .60, .14, .90);
    }

    @Override
    double sightRange() {
        return 250;
    }

    @Override
    double noticeDuration() {
        return .09;
    }

    @Override
    boolean openingMove(Enemy enemy, Player player, double dt, List<Arrow> arrows, boolean visible,
                        CollisionWorld collision, boolean gateLocked) {
        if (enemy.state == Enemy.State.SPEAR_REARM) {
            enemy.actionTime -= dt;
            return enemy.actionTime > 0;
        }
        if (enemy.spearThrown || !visible || enemy.jumpVx != 0) return false;
        double x = enemy.x + enemy.width() / 2, y = enemy.y + 38;
        double targetX = player.x + Player.WIDTH / 2, targetY = player.y + Player.HEIGHT / 2;
        if ((x == targetX && y == targetY) || !collision.clearShot(x, y, targetX, targetY, gateLocked)) return false;
        enemy.facing = targetX < x ? -1 : 1;
        if (enemy.state != Enemy.State.SPEAR_THROW) {
            enemy.actionTime = THROW_WINDUP;
            enemy.state = Enemy.State.SPEAR_THROW;
        } else if ((enemy.actionTime -= dt) <= 0) {
            arrows.add(new Arrow(x, y, targetX, targetY, Arrow.Kind.SPEAR));
            enemy.spearThrown = true;
            enemy.state = Enemy.State.SPEAR_REARM;
            enemy.actionTime = REARM;
        }
        return true;
    }

    @Override
    double preferredSpacing() {
        return 0;
    }

    @Override
    boolean canAttack(Enemy enemy, Player player, CollisionWorld collision, boolean gateLocked) {
        Bounds thrust = contactAttackBounds(enemy);
        return thrust.overlaps(player.bounds())
            && collision.clearShot(enemy.x + enemy.width() / 2, enemy.y + 28,
            player.x + Player.WIDTH / 2, enemy.y + 28, gateLocked);
    }

    @Override
    void onActiveAttack(Enemy enemy, List<Arrow> arrows, List<OilPot> oilPots) {
        enemy.shotFired = true;
    }

    @Override
    boolean contactAttackActive(Enemy enemy) {
        return enemy.attack.phase() == Attack.Phase.ACTIVE;
    }

    @Override
    Bounds contactAttackBounds(Enemy enemy) {
        return new Bounds(enemy.facing > 0 ? enemy.bounds().right() : enemy.x - range,
            enemy.y + 22, range, 12);
    }
}
