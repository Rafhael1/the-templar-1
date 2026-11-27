package br.com.thecruzader.presentation;

import br.com.thecruzader.gameplay.Caravan;
import br.com.thecruzader.gameplay.GameWorld;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Pixel-art landmarks and pack animals; safe zones share the simulation's authored bounds.
 */
final class CrossingRenderer {
    private final GameAssets assets;
    private static final int WALK_FRAMES = 6;
    private static final int GREY_MULE = 0;
    private static final int BAY_MULE = 1;
    private static final int EQUIPMENT_MULE = 2;
    private static final int STRETCHER_MULE = 3;
    private static final int MULE_WIDTH = 128, MULE_HEIGHT = 80;
    private final TextureRegion[][] caravan;
    private final TextureRegion awning, cistern;
    private final Color tint = new Color();

    CrossingRenderer(GameAssets assets, LevelResources level) {
        this.assets = assets;
        var atlas = level.texture(LevelResources.CARAVAN_ATLAS);
        awning = new TextureRegion(atlas, 0, 0, 256, 192);
        cistern = new TextureRegion(atlas, 256, 0, 256, 192);
        caravan = new TextureRegion(atlas, 0, 192, atlas.getWidth(), atlas.getHeight() - 192)
            .split(MULE_WIDTH, MULE_HEIGHT);
    }

    void draw(Batch batch, GameWorld world, float left, boolean interior, float alpha) {
        var crossing = world.crossing().orElseThrow();
        for (var shade : crossing.plan().shade()) {
            if (world.level().insideArena(shade.x()) != interior || shade.right() < left || shade.x() > left + 960)
                continue;
            rectangle(batch, shade.x(), shade.y(), shade.width(), 5, tint.set(.40f, .72f, .59f, .85f));
            batch.setColor(Color.WHITE);
            if (!interior) batch.draw(awning, (float) shade.x(), (float) shade.y(), (float) shade.width(), 168);
        }
        for (var water : crossing.plan().water()) {
            if (world.level().insideArena(water.x()) != interior) continue;
            rectangle(batch, water.x(), water.y() + 4, water.width(), 3, Color.SKY);
            batch.setColor(Color.WHITE);
            batch.draw(cistern, (float) water.x() - 12, (float) water.y() - 4, 128, 96);
        }
        drawCaravan(batch, world, left, interior, alpha);
        for (double x = crossing.plan().storm().x() + 240; x < crossing.plan().storm().right(); x += 400) {
            if (x < left - 30 || x > left + 980) continue;
            double y = floor(world, x, 200);
            rectangle(batch, x, y, 3, 76, GameAssets.PAPER);
            rectangle(batch, x + 3, y + 53, 24, 20, tint.set(.36f, .64f, .49f, 1));
            rectangle(batch, x + 18, y + 48, 8, 6, GameAssets.GOLD);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawCaravan(Batch batch, GameWorld world, float left, boolean interior, float alpha) {
        var crossing = world.crossing().orElseThrow();
        var mules = world.caravan().orElseThrow().mules();
        int stride = (int) (world.time() * 12);
        batch.setColor(Color.WHITE);
        for (int i = mules.size() - 1; i >= 0; i--) {
            var mule = mules.get(i);
            double x = mule.interpolatedX(alpha) - (MULE_WIDTH - Caravan.WIDTH) / 2.0;
            if (x + MULE_WIDTH < left || x > left + 960
                || world.level().insideArena(x + MULE_WIDTH / 2) != interior) continue;
            int variant = i % 2 == 0 ? GREY_MULE : BAY_MULE;
            if (crossing.decisionsComplete()) {
                if (i == 0 && crossing.wounded() > 0) variant = STRETCHER_MULE;
                else if (i == 1 && crossing.equipment() == 6) variant = EQUIPMENT_MULE;
            }
            int pose = mule.walking() ? 1 + (stride + i * 2) % WALK_FRAMES : 0;
            boolean leftward = mule.facing() < 0;
            batch.draw(caravan[variant][pose], Math.round(x) + (leftward ? MULE_WIDTH : 0),
                (float) mule.y() - 2, leftward ? -MULE_WIDTH : MULE_WIDTH, Caravan.HEIGHT + 2);
        }
    }

    void drawWeather(Batch batch, GameWorld world, float left) {
        var crossing = world.crossing().orElseThrow();
        if (!crossing.storm(world.player())) return;
        rectangle(batch, left, 64, 960, 476, tint.set(.85f, .66f, .36f, .09f));
        for (int i = 0; i < 75; i++) {
            double x = left + (i * 137 + world.time() * (250 + i % 4 * 70)) % 1040 - 40;
            double y = 80 + (i * 71) % 440;
            rectangle(batch, x, y, 7 + i % 11, 2, tint.set(.94f, .81f, .58f, .32f));
        }
        batch.setColor(Color.WHITE);
    }

    private double floor(GameWorld world, double x, double maximum) {
        return world.level().solids().stream().filter(s -> x >= s.x() && x < s.right() && s.top() <= maximum + 4)
            .mapToDouble(s -> s.top()).max().orElseThrow();
    }

    private void rectangle(Batch batch, double x, double y, double width, double height, Color color) {
        batch.setColor(color);
        batch.draw(assets.white, (float) x, (float) y, (float) width, (float) height);
    }
}
