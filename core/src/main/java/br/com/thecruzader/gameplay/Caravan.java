package br.com.thecruzader.gameplay;

import br.com.thecruzader.level.Bounds;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pack animals follow the march across solid terrain without blocking combat.
 */
public final class Caravan {
    public static final int WIDTH = 120, HEIGHT = 64;
    private static final int SPACING = 126;
    private static final double SPEED = 260;
    private final List<Mule> mules = new ArrayList<>(4);
    private final List<Mule> muleView = Collections.unmodifiableList(mules);

    public static final class Mule {
        private double x, y, previousX, vy;
        private boolean grounded = true;
        private int facing = 1;

        private Mule(double x, double y) {
            this.x = previousX = x;
            this.y = y;
        }

        public double interpolatedX(double alpha) {
            return previousX + (x - previousX) * alpha;
        }

        public double y() {
            return y;
        }

        public int facing() {
            return facing;
        }

        public boolean walking() {
            return grounded && x != previousX;
        }

        public Bounds bounds() {
            return new Bounds(x, y, WIDTH, HEIGHT);
        }
    }

    Caravan(Player player, int animals) {
        reset(player, animals);
    }

    void reset(Player player, int animals) {
        mules.clear();
        for (int i = 0; i < animals; i++) {
            double x = target(player.x(), i);
            if (x >= 0) mules.add(new Mule(x, player.y()));
        }
    }

    void hold() {
        for (Mule mule : mules) mule.previousX = mule.x;
    }

    void update(double dt, Player player, int animals, CollisionWorld collision, boolean locked) {
        while (mules.size() > animals) mules.removeLast();
        // The rest of the convoy enters from the left as the player advances from spawn.
        if (mules.size() < animals && target(player.x(), mules.size()) >= 0
            && mules.stream().noneMatch(mule -> mule.x < WIDTH)) {
            double y = collision.level().spawn().y();
            mules.add(new Mule(0, y));
        }
        for (int i = 0; i < mules.size(); i++) {
            Mule mule = mules.get(i);
            mule.previousX = mule.x;
            double goal = target(player.x(), i);
            if (i > 0) goal = Math.min(goal, mules.get(i - 1).x - SPACING);
            move(mule, Math.max(0, goal), dt, collision, locked);
        }
    }

    private static double target(double playerX, int i) {
        return playerX - 130 - i * SPACING;
    }

    private static void move(Mule mule, double goal, double dt, CollisionWorld collision, boolean locked) {
        var solids = collision.solids(locked);
        double delta = Math.max(-SPEED * dt, Math.min(SPEED * dt, goal - mule.x));
        double next = Math.max(0, Math.min(collision.level().width() - WIDTH, mule.x + delta));
        if (mule.grounded && next != mule.x) {
            double step = mule.y;
            for (Bounds solid : solids)
                if (solid.overlaps(next, mule.y, WIDTH, HEIGHT) && solid.top() <= mule.y + 32)
                    step = Math.max(step, solid.top());
            if (step > mule.y) {
                Bounds raised = new Bounds(next, step, WIDTH, HEIGHT);
                if (solids.stream().noneMatch(raised::overlaps)) {
                    mule.y = step;
                    mule.x = next;
                    mule.previousX = next;
                    mule.facing = delta < 0 ? -1 : 1;
                }
            }
        }
        if (mule.x != next) {
            double before = mule.x;
            mule.x = collision.constrainX(before, next, mule.y, WIDTH, HEIGHT, locked);
            if (mule.x != before) mule.facing = mule.x < before ? -1 : 1;
        }

        mule.vy = Math.max(-700, mule.vy - 1450 * dt);
        double nextY = mule.y + mule.vy * dt;
        mule.grounded = false;
        for (Bounds solid : solids) {
            if (mule.x >= solid.right() || mule.x + WIDTH <= solid.x()) continue;
            if (solid.top() <= mule.y && solid.top() >= nextY) {
                nextY = solid.top();
                mule.grounded = true;
            }
        }
        mule.y = nextY;
        if (mule.grounded) mule.vy = 0;
    }

    public List<Mule> mules() {
        return muleView;
    }
}
