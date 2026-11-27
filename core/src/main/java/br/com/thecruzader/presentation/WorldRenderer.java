package br.com.thecruzader.presentation;

import br.com.thecruzader.gameplay.*;
import br.com.thecruzader.level.Bounds;
import br.com.thecruzader.level.LevelData.EnemyKind;
import br.com.thecruzader.level.LevelDefinition;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public final class WorldRenderer implements Disposable {
    private static final Color GOLDEN_BLADE = new Color(1, .85f, .24f, 1);
    private static final Color HEAVY_ARROW = Color.valueOf("ffd082");
    private static final Color AIM_LINE = Color.valueOf("e35746b0");
    private static final Color STONE_SHADOW = Color.valueOf("655864");
    private static final Color STONE = Color.valueOf("807167");
    private static final Color WOOD_SHADOW = Color.valueOf("54444b");
    private static final Color WOOD_DARK = Color.valueOf("594333");
    private static final Color WOOD = Color.valueOf("8e7356");
    private static final Color STEEL_DARK = Color.valueOf("46525c");
    private static final Color LEATHER = Color.valueOf("655346");
    private static final Color SAND = Color.valueOf("8e7b68");
    private static final Color FLAME = Color.valueOf("d08a51");
    private static final Color FLAME_LIGHT = Color.valueOf("f6d59b");
    private static final Color HEALTH_BACK = Color.valueOf("342e3c");
    private static final Color WARNING = Color.valueOf("edab71");
    private static final Color CLOUD = new Color(.78f, .72f, .65f, .10f);
    private static final Color CLOUD_LIGHT = new Color(.78f, .72f, .65f, .08f);
    private static final Color DUST = new Color(.8f, .66f, .45f, .24f);
    private static final Color FIRE_GLOW = new Color(1, .55f, .2f, .08f);
    private static final Color WINDUP = new Color(1, .75f, .65f, 1);
    private static final Color HEAVY_WARNING = new Color(1, .30f, .20f, 1);
    private static final Color DASH_TRAIL = new Color(.82f, .58f, .31f, .25f);
    private final Color smoke = new Color();
    private GameWorld displayedWorld;
    private Player displayedPlayer;
    private float[] enemyDeaths;
    private float playerDeath, cameraX, entranceClosure, exitClosure;
    private final RoomTransition room = new RoomTransition();
    private final EnclosedAreaRenderer enclosed;
    private final PassageRenderer passages;
    private final CrossingRenderer crossingRenderer;
    private final EnvironmentRenderer environment;
    private final EnemyAttackRenderer enemyAttacks;
    private final TemplarDeathAnimation templarDeath;
    private final AngelReleaseAnimation angels;
    private final TextureRegion[] captainFrames;
    private final TextureRegion[] duelistFrames;
    private final TextureRegion[] commanderFrames;

    public float cameraX() { return camera.position.x; }
    public float deathElapsed() { return playerDeath; }
    public boolean interiorVisible() { return room.interior(); }
    public float transitionOpacity() { return room.opacity(); }

    private final Texture[] scenery;
    private final SceneryTransition transition;
    private final LevelResources level;
    private final GameAssets assets;
    private final SpriteBatch batch = new SpriteBatch();
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(960, 540, camera);
    private final OrthogonalTiledMapRenderer mapRenderer;

    public WorldRenderer(GameAssets assets, LevelResources level) {
        this.assets = assets;
        this.level = level;
        transition = new SceneryTransition(level.definition());
        enclosed = new EnclosedAreaRenderer(assets, level);
        passages = new PassageRenderer(assets, level);
        crossingRenderer = level.data().crossing().isPresent() ? new CrossingRenderer(assets, level) : null;
        environment = new EnvironmentRenderer(assets, level);
        enemyAttacks = new EnemyAttackRenderer(assets);
        templarDeath = new TemplarDeathAnimation(assets);
        angels = new AngelReleaseAnimation(assets);
        captainFrames = level.data().enemies().stream().anyMatch(spawn -> spawn.kind() == EnemyKind.HARBOR_CAPTAIN)
            ? TextureRegion.split(level.texture(LevelResources.CAPTAIN_ATLAS), 80, 96)[0] : new TextureRegion[0];
        duelistFrames = level.data().enemies().stream().anyMatch(spawn -> spawn.kind() == EnemyKind.RELIEF_DUELIST)
            ? TextureRegion.split(level.texture(LevelResources.DUELIST_ATLAS), 144, 96)[0] : new TextureRegion[0];
        commanderFrames = level.data().enemies().stream().anyMatch(spawn -> spawn.kind() == EnemyKind.MOUNTED_COMMANDER)
            ? TextureRegion.split(level.texture(LevelResources.COMMANDER_ATLAS), 192, 128)[0] : new TextureRegion[0];
        scenery = new Texture[level.definition().regions().size()];
        for (int region = 0; region < scenery.length; region++) {
            scenery[region] = level.scenery(region);
            scenery[region].setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        }
        mapRenderer = new OrthogonalTiledMapRenderer(level.map(), 1, batch);
    }

    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    public void render(GameWorld world, float delta, float alpha) {
        if (world.hitStopped()) alpha = 1;
        updateDeaths(world, world.hitStopped() ? 0 : delta);
        ScreenUtils.clear(0.035f, 0.05f, 0.08f, 1);
        viewport.apply();
        room.update(world.insideArena(), delta, world.paused());
        boolean interior = room.interior();
        double target = interior ? world.level().arena().x() + world.level().arena().width() / 2
                : world.player().interpolatedX(alpha) + 140;
        if (!interior) target = Math.max(480, Math.min(world.level().width() - 480, target));
        cameraX = (float) target;
        // The scene switch covers the camera cut; each interior has a stable one-screen view.
        camera.position.set(Math.round(cameraX), interior ? (float) enclosed.bottom(world) + 270 : 270, 0);
        float impact = (float) Math.min(2.5, world.player().parryFlash() * 10);
        if (world.player().health() > 0)
            impact = Math.max(impact, (float) (world.player().hurtFlash() / .28 * 3));
        for (Enemy enemy : world.enemies())
            if (world.level().insideArena(enemy.x()) == interior && Math.abs(enemy.x() - cameraX) < 480)
                impact = Math.max(impact, (float) Math.min(2, enemy.flash() * 14));
        for (var effect : world.effects())
            if (effect.kind() == br.com.thecruzader.gameplay.CombatEffect.Kind.MACE_IMPACT
                && world.level().insideArena(effect.x()) == interior && Math.abs(effect.x() - cameraX) < 350)
                impact = Math.max(impact, (float) (1.8 * Math.max(0, 1 - effect.age() / .14)));
        camera.position.x += Math.round(Math.sin(world.time() * 95) * impact);
        camera.position.y += Math.round(Math.cos(world.time() * 79) * impact * .5);
        if (!world.paused()) {
            if (world.bossDefeated()) {
                entranceClosure = exitClosure = 1 - BossRelease.opening(world.bossReleaseElapsed());
            } else {
                entranceClosure = approach(entranceClosure, world.arenaEntranceClosed() ? 1 : 0, delta * 4);
                exitClosure = approach(exitClosure, world.gateLocked() ? 1 : 0, delta * 4);
            }
        }
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        float left = camera.position.x - 480;
        batch.begin();
        batch.setColor(Color.WHITE);
        if (interior) enclosed.drawInterior(batch, world);
        else {
            batch.draw(assets.texture("sky"), left, 0, 960, 540);
            drawSceneryBackground(left);
            for (int i = 0; i < 6; i++) {
                float cx = left + (float) ((i * 211 + world.time() * 4 - left * .12) % 1150) - 95;
                rect(cx, 380 + i % 3 * 36, 116, 8, CLOUD);
                rect(cx + 24, 388 + i % 3 * 36, 66, 6, CLOUD_LIGHT);
            }
            drawScenery(world, left);
            enclosed.drawExterior(batch, world);
            passages.background(batch, world, delta, left);
            environment.background(batch, left);
        }
        batch.end();
        if (!interior) {
            batch.setColor(Color.WHITE);
            mapRenderer.setView(camera);
            mapRenderer.render();
        }
        batch.begin();
        if (!interior) environment.surfaces(batch, left);
        drawObjects(world, left, interior);
        if (interior && world.arenaEntered()) drawCampDefense(world);
        if (crossingRenderer != null) crossingRenderer.draw(batch, world, left, interior, alpha);
        for (int i = 0; i < world.enemies().size(); i++) {
            Enemy enemy = world.enemies().get(i);
            if (world.level().insideArena(enemy.x()) != interior) continue;
            if (enemy.x() < left - 140 || enemy.x() > left + 1100) continue;
            if (enemy.health() > 0) drawEnemy(enemy, world, alpha);
            else if (enemy.kind() == EnemyKind.HARBOR_CAPTAIN && enemyDeaths[i] < 2.2f)
                drawBossDeath(world, enemy, captainFrames[enemyDeaths[i] < .16f ? 8 : 9], enemyDeaths[i]);
            else if (enemy.kind() == EnemyKind.RELIEF_DUELIST && enemyDeaths[i] < 2.2f)
                drawBossDeath(world, enemy, duelistFrames[enemyDeaths[i] < .16f ? 7 : 8], enemyDeaths[i]);
            else if (enemy.kind() == EnemyKind.MOUNTED_COMMANDER && enemyDeaths[i] < 2.2f) {
                batch.setColor(1, 1, 1, Math.min(1, (2.2f - enemyDeaths[i]) * 2));
                sprite(commanderFrames[7], enemy.x() - 52, enemy.y() - 8, 192, 128, enemy.facing());
                batch.setColor(Color.WHITE);
            } else if (enemyDeaths[i] < 2.2f)
                drawDeath(world, enemy.x(), enemy.y(), enemy.facing(), enemy.boss() ? 1.3f : 1,
                    deathRow(enemy), enemyDeaths[i], true);
            if (enemy.flash() > 0) impactSparks(enemy.interpolatedX(alpha) + enemy.width() / 2,
                enemy.interpolatedY(alpha) + enemy.height() / 2, enemy.impactDirection(),
                (float) ((.14 - enemy.flash()) / .14));
        }
        for (var arrow : world.arrows()) {
            if (world.level().insideArena(arrow.x()) != interior) continue;
            if (arrow.spear()) {
                batch.setColor(Color.WHITE);
                batch.draw(assets.spear, (float) arrow.x() - 58, (float) arrow.y() - 5,
                    58, 5, 68, 10, 1, 1, (float) arrow.angle());
                continue;
            }
            float scale = arrow.heavy() ? 2 : arrow.commanderShot() ? 1.5f : 1;
            if (arrow.heavy()) {
                double trailingX = arrow.angle() == 0 ? arrow.x() - 40 : arrow.x() + 12;
                rect(trailingX, arrow.y() - 1, 28, 2, AIM_LINE);
            }
            batch.setColor(arrow.heavy() ? HEAVY_ARROW : arrow.commanderShot() ? GameAssets.GOLD : Color.WHITE);
            batch.draw(assets.texture("arrow"), (float) arrow.x() - 8, (float) arrow.y() - 3,
                8, 3, 16, 6, scale, scale, (float) arrow.angle(), 0, 0, 16, 6, false, false);
        }
        drawOil(world, interior);
        enemyAttacks.effects(batch, world, left, interior);
        if (world.player().health() > 0) drawPlayer(world.player(), world.time(), alpha);
        for (int i = 0; i < 30; i++) {
            float x = left + (float) ((i * 173 + world.time() * (8 + i % 7)) % 960);
            float y = 110 + (float) ((i * 67 + world.time() * 8) % 320);
            rect(x, y, 2, 2, DUST);
        }
        if (interior) enclosed.drawForeground(batch, world);
        else passages.foreground(batch, left);
        if (interior) angels.draw(batch, world);
        if (crossingRenderer != null) crossingRenderer.drawWeather(batch, world, left);
        if (world.player().health() <= 0) {
            Player player = world.player();
            double y = Math.max(floorBelow(world, player.x(), player.y()), player.y() - 725 * playerDeath * playerDeath);
            templarDeath.draw(batch, player.x(), y, player.facing(), playerDeath, left, camera.position.y - 270);
        }
        if (world.player().health() > 0 && world.player().hurtFlash() > 0)
            drawDamageEdges(left, camera.position.y - 270, (float) (world.player().hurtFlash() / .28));
        if (room.opacity() > 0) {
            float bottom = camera.position.y - 270;
            rect(left, bottom, 960, 540, smoke.set(0, 0, 0, room.opacity()));
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void drawSceneryBackground(float left) {
        float offset = (camera.position.x * .32f) % 960;
        // Group strips by texture so the blend adds quads without repeatedly flushing the batch.
        for (int region = 0; region < scenery.length; region++) {
            for (float x = (float) Math.floor(left / 8) * 8; x < left + 960; x += 8) {
                float opacity = transition.weight(region, x + 4);
                if (opacity == 0) continue;
                float u = (x - left + offset) / 960;
                batch.setColor(1, 1, 1, opacity);
                batch.draw(scenery[region], x, 0, 8, 540, u, 1, u + 8f / 960, 0);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void updateDeaths(GameWorld world, float delta) {
        if (displayedWorld != world || displayedPlayer != world.player()) {
            displayedWorld = world;
            displayedPlayer = world.player();
            enemyDeaths = new float[world.enemies().size()];
            playerDeath = 0;
            room.reset(world.insideArena());
            entranceClosure = world.arenaEntranceClosed() ? 1 : 0;
            exitClosure = world.gateLocked() ? 1 : 0;
        } else if (enemyDeaths.length < world.enemies().size()) {
            enemyDeaths = java.util.Arrays.copyOf(enemyDeaths, world.enemies().size());
        }
        if (world.paused()) return;
        float step = Math.min(delta, .1f);
        if (world.player().health() <= 0) playerDeath += step;
        for (int i = 0; i < enemyDeaths.length; i++)
            if (world.enemies().get(i).health() <= 0) enemyDeaths[i] += step;
    }

    private void drawDeath(GameWorld world, double x, double y, int facing, float scale,
            int kind, float elapsed, boolean fade) {
        double fallingY = Math.max(floorBelow(world, x, y), y - 725 * elapsed * elapsed);
        int frame = Math.min(7, (int) (elapsed * 9));
        batch.setColor(1, 1, 1, fade ? Math.max(0, Math.min(1, 2.2f - elapsed)) : 1);
        sprite(assets.deaths[kind][frame], x - 33 * scale, fallingY - 10 * scale,
                96 * scale, 80 * scale, facing);
        batch.setColor(Color.WHITE);
    }

    private static double floorBelow(GameWorld world, double x, double y) {
        double floor = Double.NEGATIVE_INFINITY;
        for (Bounds solid : world.level().solids())
            if (x + 15 >= solid.x() && x + 15 < solid.right() && solid.top() <= y + .01)
                floor = Math.max(floor, solid.top());
        return floor;
    }

    private void drawSiegeObjects(GameWorld world, float left) {
        var siege = world.siege().orElseThrow();
        var plan = world.level().siege().orElseThrow();
        for (int i = 0; i < plan.depots().size(); i++) {
            var depot = plan.depots().get(i);
            double x = br.com.thecruzader.level.SiegePlan.crateX(depot);
            if (!siege.secured(i) && x >= left - 56 && x <= left + 1016)
                batch.draw(level.texture(LevelResources.SIEGE_DEPOT), (float) x - 42, (float) depot.y(), 84, 68);
        }
        var defender = plan.defender();
        if (siege.agreement() == null && defender.x() >= left - 48 && defender.x() <= left + 1008)
            batch.draw(level.texture(LevelResources.SIEGE_DEFENDER), (float) defender.x() - 24, (float) defender.y(), 48, 72);
    }

    private void drawObjects(GameWorld world, float left, boolean interior) {
        double x = world.level().checkpoint().x(), y = world.level().checkpoint().y();
        if (!interior) {
            batch.setColor(Color.WHITE);
            for (var conversation : level.definition().conversations()) {
                double speakerX = conversation.x();
                if (speakerX < left - 60 || speakerX > left + 1020) continue;
                batch.draw(level.texture(conversation.spritePath()), (float) speakerX - 24,
                    (float) conversation.y(), 48, 72);
            }
            if (world.siege().isPresent()) drawSiegeObjects(world, left);
            batch.draw(assets.texture("sanctuary"), (float) Math.round(x - 32), (float) Math.round(y), 96, 128);
            if (world.checkpoint()) {
                flame(x - 10, y + 40, world.time());
                flame(x + 52, y + 40, world.time() + .7);
            }
        }
        for (int i = 0; i < world.level().bandages().size(); i++) {
            if (world.bandageCollected(i)) continue;
            Bounds r = world.level().bandages().get(i);
            if (world.level().insideArena(r.x() + r.width() / 2) != interior) continue;
            if (r.right() < left - 32 || r.x() > left + 992) continue;
            batch.setColor(Color.WHITE);
            batch.draw(assets.texture("bandages"),
                    (float) Math.round(r.x() + r.width() / 2 - 16),
                    (float) Math.round(r.y() + r.height() / 2 - 16
                            + Math.sin(world.time() * 3) * 2), 32, 32);
        }
        for (ArrowPickup pickup : world.arrowPickups()) {
            if (world.level().insideArena(pickup.x() + 8) != interior) continue;
            if (pickup.x() < left - 32 || pickup.x() > left + 992) continue;
            batch.setColor(GameAssets.GOLD);
            batch.draw(assets.texture("arrow"), (float) Math.round(pickup.x()),
                (float) Math.round(pickup.y() + 4 + Math.sin(world.time() * 3) * 2), 16, 6);
        }
        enclosed.drawDoors(batch, world, interior, entranceClosure, exitClosure);
    }

    private static float approach(float current, float target, float step) {
        return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
    }

    private void drawScenery(GameWorld world, float left) {
        for (LevelDefinition.Decoration decoration : level.definition().decorations()) {
            double x = decoration.x(), y = decoration.y();
            if (x < left - 160 || x > left + 1000) continue;
            switch (decoration.kind()) {
                case CRATES -> {
                    rect(x, y, 30, 27, WOOD_DARK);
                    rect(x + 3, y + 3, 24, 21, WOOD);
                    rect(x + 12, y, 4, 27, STEEL_DARK);
                    rect(x + 38, y, 22, 33, LEATHER);
                    rect(x + 38, y + 6, 22, 3, GameAssets.GOLD);
                    rect(x + 38, y + 25, 22, 3, GameAssets.GOLD);
                }
                case FLAG -> {
                    rect(x, y, 4, 115, SAND);
                    Color color = smoke.set((decoration.flagRgb() << 8) | 0xff);
                    for (int strip = 0; strip < 8; strip++) {
                        int sway = (int) (Math.sin(world.time() * 3 + strip * .4) * 3);
                        rect(x + 4 + strip * 4, y + 68 + sway, 4, 44 - strip, color);
                    }
                }
                case SIGN -> {
                    rect(x, y, 8, 62, WOOD_SHADOW);
                    rect(x - 13, y + 47, 40, 18, WOOD);
                    rect(x - 7, y + 54, 25, 3, GameAssets.PAPER);
                    rect(x + 14, y + 50, 4, 11, GameAssets.PAPER);
                }
                case BRAZIER -> {
                    rect(x, y, 53, 8, STONE_SHADOW);
                    rect(x + 9, y + 8, 31, 10, STONE);
                    for (int i = 0; i < 3; i++) {
                        double drift = (world.time() * 14 + i * 17) % 56;
                        rect(x + 15 + Math.sin(drift * .1) * 7, y + 18 + drift, 8, 8,
                                smoke.set(.55f, .50f, .48f, (float) ((1 - drift / 56) * .24)));
                    }
                }
                case TORCH -> {
                    rect(x, y + 8, 5, 27, WOOD_SHADOW);
                    flame(x + 2, y + 39, world.time());
                }
                case ARCH, SHRINE, GRAVES, DEAD_TREE, WAGON, PENNANT -> {
                    // Architectural props are drawn by EnvironmentRenderer behind the terrain.
                }
            }
        }
    }

    private void flame(double x, double y, double time) {
        rect(x - 14, y - 12, 29, 37, FIRE_GLOW);
        rect(x - 4, y, 9, 14 + Math.sin(time * 13 + x) * 3, FLAME);
        rect(x - 1, y + 2, 4, 9, FLAME_LIGHT);
    }

    private void drawPlayer(Player p, double time, float alpha) {
        double x = p.interpolatedX(alpha), y = p.interpolatedY(alpha);
        boolean hurt = p.hurtFlash() > .16;
        if (p.hurtFlash() > 0)
            impactSparks(x + Player.WIDTH / 2, y + Player.HEIGHT / 2, -p.facing(),
                (float) (1 - p.hurtFlash() / .28));
        if (!hurt && p.invulnerable() > 0 && !p.dodging() && (int) (time * 24) % 2 == 0) return;
        int row =
            hurt ? 5 : p.dodging()
                        ? 4
                : p.attack().running() && !p.drawingBow()
                                ? 3
                                : !p.grounded() ? 2 : Math.abs(p.speed()) > 1 ? 1 : 0;
        int frame = (int) (time * (row == 1 ? 12 : 5)) % 8;
        if (row == 3)
            frame =
                    switch (p.attack().phase()) {
                        case WINDUP -> 0;
                        case ACTIVE -> 2;
                        case RECOVERY -> 4;
                        case READY -> 5;
                    };
        if (p.dodging()) {
            batch.setColor(1, 1, 1, .22f);
            sprite(
                    assets.characters[row][frame],
                    x - 18 - p.facing() * 24,
                    y - 10,
                    64,
                    80,
                    p.facing());
        }
        batch.setColor(hurt ? Color.SALMON : Color.WHITE);
        sprite(assets.characters[row][frame], x - 18, y - 10, 64, 80, p.facing());
        double handX = x + (p.facing() > 0 ? 29 : -1);
        double handY = y + 27;
        if (p.drawingBow() && !hurt) {
            drawPlayerBow(p, x, y);
            return;
        }
        float angle = -90;
        if (p.attack().running()) {
            angle = p.attackDirection() == Player.AttackDirection.DOWN ? -90
                    : p.attack().phase() == Attack.Phase.WINDUP ? 90
                    : p.facing() > 0 ? 0 : 180;
            if (p.attackDirection() == Player.AttackDirection.DOWN) {
                handX = x + Player.WIDTH / 2;
                handY = y + 7;
            }
        }
        if (p.goldenStrike()) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(1, .76f, .16f, .65f);
            batch.draw(assets.swords[0], (float) Math.round(handX) - 9,
                (float) Math.round(handY) - 10, 9, 10, 44, 20, 1, 1, angle);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            double bladeX = handX + Math.cos(Math.toRadians(angle)) * 27;
            double bladeY = handY + Math.sin(Math.toRadians(angle)) * 27;
            rect(bladeX - 4, bladeY, 9, 1, GOLDEN_BLADE);
            rect(bladeX, bladeY - 4, 1, 9, Color.WHITE);
        }
        sword(handX, handY, angle, p.goldenStrike());
        shield(p, x, y);

    }

    private void drawPlayerBow(Player player, double x, double y) {
        float handX = (float) Math.round(x + Player.WIDTH / 2 + player.facing() * 14);
        float handY = (float) Math.round(y + 32);
        batch.setColor(Color.WHITE);
        batch.draw(assets.bow, handX - 10, handY - 18, 10, 18, 20, 36, player.facing(), 1, 0);
        if (player.attack().phase() == Attack.Phase.WINDUP) {
            float pull = (float) (player.attack().phaseProgress() * 8);
            batch.draw(assets.texture("arrow"), handX - 8 - player.facing() * pull, handY - 3,
                8, 3, 16, 6, player.facing(), 1, 0, 0, 0, 16, 6, false, false);
        }
    }

    private void drawCampDefense(GameWorld world) {
        world.campDefense().ifPresent(defense -> {
            var line = defense.formation();
            rect(line.x(), line.y(), line.width(), 5, Color.SKY);
            for (int marker = 0; marker < 8; marker++)
                rect(line.x() + marker * 45 + 10, line.y() + 8, 20, 2, Color.SKY);
            for (int side = 0; side < 2; side++) {
                double x = side == 0 ? line.x() - 28 : line.right() + 4;
                batch.setColor(Color.WHITE);
                sprite(assets.characters[0][0], x - 16, line.y() + 4, 64, 80, x < line.x() ? -1 : 1);
                rect(x + 3, line.y() + 24, 18, 27, Color.SKY);
                rect(x + 5, line.y() + 26, 14, 23, HEALTH_BACK);
            }
            if (defense.reinforcementsArrived()) {
                for (int i = 0; i < 3; i++) {
                    double x = world.level().arena().x() + 40 + i * 56;
                    batch.setColor(Color.WHITE);
                    sprite(assets.characters[0][0], x, line.y() - 10, 64, 80, 1);
                    rect(x + 28, line.y() + 34, 3, 42, GameAssets.GOLD);
                }
            }
        });
        batch.setColor(Color.WHITE);
    }

    private void drawDamageEdges(float left, float bottom, float strength) {
        for (int i = 0; i < 4; i++) {
            float inset = i * 6;
            Color color = smoke.set(.65f, .08f, .09f, strength * (.22f - i * .045f));
            rect(left + inset, bottom + inset, 960 - inset * 2, 6, color);
            rect(left + inset, bottom + 534 - inset, 960 - inset * 2, 6, color);
            rect(left + inset, bottom + inset + 6, 6, 528 - inset * 2, color);
            rect(left + 954 - inset, bottom + inset + 6, 6, 528 - inset * 2, color);
        }
    }

    private int deathRow(Enemy enemy) {
        return switch (enemy.kind()) {
            case SENTINEL -> 1;
            case GUARDIAN -> 2;
            case HARBOR_CAPTAIN, RELIEF_DUELIST, MOUNTED_COMMANDER ->
                throw new IllegalStateException("Boss has separate death poses");
            case ARCHER -> 3;
            case SPEARMAN -> 4;
            case SHIELD_BEARER -> 5;
            case BRUTE -> 6;
            case OIL_THROWER -> 7;
        };
    }

    private TextureRegion enemyFrame(Enemy enemy, int frame) {
        return switch (enemy.kind()) {
            case SENTINEL -> assets.characters[6][frame];
            case GUARDIAN -> assets.characters[7][frame];
            case HARBOR_CAPTAIN -> captainFrames[frame];
            case RELIEF_DUELIST -> duelistFrames[frame];
            case MOUNTED_COMMANDER -> commanderFrames[frame];
            case ARCHER -> assets.characters[8][frame];
            case SPEARMAN -> assets.spearman[frame];
            case SHIELD_BEARER -> assets.shieldBearer[frame];
            case BRUTE -> assets.brute[frame];
            case OIL_THROWER -> assets.oilThrower[frame];
        };
    }

    private void drawOil(GameWorld world, boolean interior) {
        for (var pot : world.oilPots()) {
            if (world.level().insideArena(pot.x()) != interior) continue;
            enemyAttacks.oil(batch, pot, world.time());
        }
    }

    private void drawEnemy(Enemy e, GameWorld world, float alpha) {
        double time = world.time();
        double x = e.interpolatedX(alpha), y = e.interpolatedY(alpha);
        boolean captain = e.kind() == EnemyKind.HARBOR_CAPTAIN;
        boolean mounted = e.kind() == EnemyKind.MOUNTED_COMMANDER;
        boolean duelist = e.kind() == EnemyKind.RELIEF_DUELIST;
        boolean warning = e.state() == Enemy.State.WINDUP
            || e.state() == Enemy.State.DASH_WINDUP || e.state() == Enemy.State.JUMP_WINDUP
            || e.state() == Enemy.State.SPEAR_THROW || e.state() == Enemy.State.SHOT_WINDUP || e.state() == Enemy.State.TWIN_WINDUP
            || e.state() == Enemy.State.TWIN_CROSS_WINDUP
            || e.state() == Enemy.State.RIDER_DRAW || e.state() == Enemy.State.RIDER_CHARGE_WINDUP;
        boolean heavy = e.heavyAttack();
        if (e.state() == Enemy.State.SHOT_WINDUP) drawCaptainAim(e, world);
        batch.setColor(
            e.flash() > 0 ? Color.SALMON : !captain && !mounted && warning ? (heavy ? HEAVY_WARNING : WINDUP) : Color.WHITE);
        float scale = e.boss() ? 1.3f : 1;
        boolean moving = Math.abs(e.x() - e.interpolatedX(0)) + Math.abs(e.y() - e.interpolatedY(0)) > .01;
        if (mounted) {
            int pose = switch (e.state()) {
                case RIDER_DRAW -> 3;
                case RIDER_VOLLEY -> 4;
                case RIDER_CHARGE_WINDUP -> 6;
                case RIDER_CHARGE -> (int) (time * 13) % 2 == 0 ? 5 : 8;
                case RECOVER -> 9;
                default -> moving ? 1 + (int) (time * 10) % 2 : 0;
            };
            int look = e.state() == Enemy.State.RIDER_DRAW || e.state() == Enemy.State.RIDER_VOLLEY
                ? (e.aimX() >= e.x() + e.width() / 2 ? 1 : -1) : e.facing();
            sprite(commanderFrames[pose], x - 52, y - 8, 192, 128, look);
            if (e.state() == Enemy.State.RIDER_DRAW) {
                double origin = x + e.width() / 2 + look * 34;
                double distance = e.aimX() - origin;
                for (int dot = 0; dot < 12; dot++) {
                    double progress = dot / 12.0;
                    rect(origin + distance * progress, y + 52 + (e.aimY() - y - 52) * progress,
                        4, 2, GameAssets.GOLD);
                }
            }
            if (e.state() == Enemy.State.RIDER_CHARGE_WINDUP || e.state() == Enemy.State.RIDER_CHARGE) {
                double start = x + e.width() / 2, end = e.aimX();
                rect(Math.min(start, end), y + 5, Math.abs(end - start), 5, HEAVY_WARNING);
                for (int mark = 0; mark < 5; mark++) {
                    double point = start + (end - start) * (mark + 1) / 6;
                    rect(point, y + 11, 10, 3, HEAVY_WARNING);
                }
            }
        } else if (captain) {
            int pose = switch (e.state()) {
                case WINDUP, DASH_WINDUP -> 3;
                case ATTACK -> 4;
                case DASH -> 5;
                case SHOT_WINDUP -> 6;
                case SHOT_RELEASE -> 7;
                case RECOVER -> 8;
                default -> moving ? 1 + (int) (time * 9) % 2 : 0;
            };
            sprite(enemyFrame(e, pose), x + e.width() / 2 - 40, y - 8, 80, 96, e.facing());
        } else if (duelist) {
            int pose = switch (e.state()) {
                case TWIN_WINDUP -> 3;
                case TWIN_SLASH -> 4;
                case TWIN_CROSS_WINDUP -> 5;
                case TWIN_CROSS -> 6;
                case RECOVER -> 7;
                default -> moving ? 1 + (int) (time * 13) % 2 : 0;
            };
            sprite(duelistFrames[pose], x + e.width() / 2 - 72, y - 8, 144, 96, e.facing());
        } else {
            sprite(enemyAttacks.pose(e, enemyFrame(e, moving ? (int) (time * 7) % 8 : 0)),
                x - 17, y - 10, 64 * scale, 80 * scale, e.facing());
        }
        rect(x, y + (mounted ? 118 : e.boss() ? 93 : 72), 34, 3, HEALTH_BACK);
        rect(
                x,
            y + (mounted ? 118 : e.boss() ? 93 : 72),
                34.0 * e.health() / e.maxHealth(),
                3,
                GameAssets.GOLD);
        if (warning) {
            rect(x + 12, y + (mounted ? 128 : e.boss() ? 102 : 82), 4, 12, heavy ? HEAVY_WARNING : WARNING);
            rect(x + 12, y + (mounted ? 123 : e.boss() ? 97 : 77), 4, 3, heavy ? HEAVY_WARNING : WARNING);
        }
        if (e.state() == Enemy.State.NOTICE) {
            rect(x + 10, y + 88, 8, 2, GameAssets.GOLD);
            rect(x + 16, y + 82, 2, 6, GameAssets.GOLD);
            rect(x + 12, y + 80, 6, 2, GameAssets.GOLD);
            rect(x + 12, y + 76, 2, 2, GameAssets.GOLD);
        }
        if (e.vulnerable()) rect(x, y + 99, e.width(), 3, Color.CYAN);
        if (e.stagger() > 0) {
            rect(x + 8, y + e.height() + 12, 3, 3, GameAssets.GOLD);
            rect(x + 22, y + e.height() + 16, 3, 3, Color.WHITE);
        }
        if (e.kind() == br.com.thecruzader.level.LevelData.EnemyKind.BRUTE
            || e.kind() == br.com.thecruzader.level.LevelData.EnemyKind.OIL_THROWER || e.spearman()) {
            enemyAttacks.weapon(batch, e, x, y, time);
            if (e.kind() == br.com.thecruzader.level.LevelData.EnemyKind.OIL_THROWER && warning) {
                double targetY = e.aimY() - Player.HEIGHT / 2;
                rect(e.aimX() - 36, targetY + 1, 72, 2, WARNING);
                rect(e.aimX() - 36, targetY + 1, 2, 7, WARNING);
                rect(e.aimX() + 34, targetY + 1, 2, 7, WARNING);
            }
        } else if (e.archer()) {
            enemyAttacks.bow(batch, e, x, y);
        } else if (!captain && !duelist && !mounted) {
            enemyAttacks.sword(batch, e, x, y, scale);
        }
        if (e.kind() == br.com.thecruzader.level.LevelData.EnemyKind.SHIELD_BEARER) {
            enemyAttacks.shield(batch, e, x, y);
        }
        if (e.kind() == EnemyKind.GUARDIAN) {
            batch.setColor(Color.WHITE);
            sprite(assets.guardianShield,
                    x + (e.blocking() ? (e.facing() > 0 ? 29 : -20)
                            : (e.facing() > 0 ? -11 : 24)), y + 13, 32, 40, e.facing());
            if (e.blocking()) rect(x + 6, y + 96, 28, 3, GameAssets.GOLD);
        }
        if (e.state() == Enemy.State.DASH)
            rect(x - e.facing() * 18, y + 10, 12, 38, DASH_TRAIL);

    }

    private void drawCaptainAim(Enemy captain, GameWorld world) {
        double start = captain.x() + captain.width() / 2 + captain.facing() * 22;
        double end = captain.facing() > 0 ? world.level().arena().right() : world.level().arena().x();
        double left = Math.min(start, end), right = Math.max(start, end);
        for (double x = left; x < right; x += 24)
            rect(x, captain.aimY() - 1, Math.min(12, right - x), 2, AIM_LINE);
        rect(start - 3, captain.aimY() - 3, 6, 6, HEAVY_ARROW);
    }

    private void drawBossDeath(GameWorld world, Enemy enemy, TextureRegion frame, float elapsed) {
        double y = Math.max(floorBelow(world, enemy.x(), enemy.y()), enemy.y() - 725 * elapsed * elapsed);
        int width = frame.getRegionWidth(), height = frame.getRegionHeight();
        batch.setColor(1, 1, 1, Math.min(1, 2.2f - elapsed));
        sprite(frame, enemy.x() + enemy.width() / 2 - width / 2.0, y - 8, width, height, enemy.facing());
        batch.setColor(Color.WHITE);
    }

    private void shield(Player p, double playerX, double playerY) {
        double x = playerX + (p.blocking() ? (p.facing() > 0 ? 22 : -16)
                : (p.facing() > 0 ? -7 : 20));
        double y = playerY + 12;
        batch.setColor(Color.WHITE);
        sprite(assets.shields[p.blockFlash() > 0 ? 1 : 0], Math.round(x), Math.round(y),
                24, 36, p.facing());
        if (p.blockFlash() > 0) {
            rect(x - 4, y + 31, 3, 7, Color.WHITE);
            rect(x + 25, y + 14, 6, 3, GameAssets.GOLD);
        }
        if (p.parryFlash() > 0) impactSparks(x + 12, y + 22, p.facing(),
            (float) ((.25 - p.parryFlash()) / .25));
    }

    private void impactSparks(double x, double y, int direction, float progress) {
        float distance = 4 + progress * 24;
        for (int i = 0; i < 5; i++) {
            double angle = direction == 0 ? Math.PI / 2 + (i - 2) * .35
                : (direction > 0 ? 0 : Math.PI) + (i - 2) * .4;
            rect(x + Math.cos(angle) * distance, y + Math.sin(angle) * distance,
                i % 2 == 0 ? 4 : 2, 2, i % 2 == 0 ? GameAssets.GOLD : Color.WHITE);
        }
    }

    private void sword(double x, double y, float angle, boolean golden) {
        // Keep the sprite's pixel scale constant across attack phases.
        // The grip sits at the hand; cardinal rotations preserve the pixel grid.
        batch.setColor(golden ? GOLDEN_BLADE : Color.WHITE);
        batch.draw(assets.swords[0], (float) Math.round(x) - 7,
            (float) Math.round(y) - 8, 7, 8, 40, 16, 1, 1, angle);
        batch.setColor(Color.WHITE);
    }

    private void sprite(
            TextureRegion region, double x, double y, float width, float height, int facing) {
        batch.draw(
                region,
                Math.round(x) + (facing < 0 ? width : 0),
                Math.round(y),
                facing < 0 ? -width : width,
                height);
    }

    private void rect(double x, double y, double width, double height, Color color) {
        batch.setColor(color);
        batch.draw(assets.white, Math.round(x), Math.round(y), (float) width, (float) height);
    }

    @Override
    public void dispose() {
        mapRenderer.dispose();
        batch.dispose();
    }
}
