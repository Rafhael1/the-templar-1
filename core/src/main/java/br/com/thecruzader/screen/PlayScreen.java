package br.com.thecruzader.screen;

import br.com.thecruzader.CrusaderGame;
import br.com.thecruzader.gameplay.GameEvent;
import br.com.thecruzader.gameplay.GameWorld;
import br.com.thecruzader.gameplay.Player;
import br.com.thecruzader.gameplay.SpecialAbility;
import br.com.thecruzader.input.InputMapper;
import br.com.thecruzader.level.LevelDefinition.Conversation;
import br.com.thecruzader.presentation.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;

import java.util.List;

public final class PlayScreen extends ScreenAdapter {
    private final CrusaderGame game;
    private final GameWorld world;
    private final InputMapper input = new InputMapper();
    private final WorldRenderer renderer;
    private final Hud hud;
    private final AudioPlayer audio;
    private double accumulator;
    private final LevelResources level;
    private final SceneryTransition scenery;
    private final boolean[] visitedRegions;
    private Conversation openConversation;

    public PlayScreen(CrusaderGame game, GameAssets assets, AudioPlayer audio) {
        this.game = game;
        this.audio = audio;
        level = new LevelResources(game.journey().currentLevel(), assets);
        world = game.journey().enterLevel(level.data());
        scenery = new SceneryTransition(level.definition());
        visitedRegions = new boolean[level.definition().regions().size()];
        renderer = new WorldRenderer(assets, level);
        hud = new Hud(assets, level.definition(), game.journey().hasNextLevel(), world.player());
    }

    public GameWorld world() {
        return world;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(world.level().objective().isPresent()
            ? new InputMultiplexer(input, hud.inputProcessor()) : input);
        audio.startLevel(game.journey().levelNumber());
    }

    @Override
    public void render(float delta) {
        if (input.takeMute()) {
            audio.toggleMute();
            audio.setPaused(world.paused() || openConversation != null);
        }
        if (input.takePause() && world.state() != GameWorld.State.WON) {
            world.setPaused(!world.paused());
            input.clear();
            accumulator = 0;
            audio.setPaused(world.paused() || openConversation != null);
        }
        if (input.takeRestart()) {
            if (world.state() == GameWorld.State.DEAD && renderer.deathElapsed() >= TemplarDeathAnimation.DURATION) {
                world.respawn();
                audio.startLevel(game.journey().levelNumber());
                input.clear();
                accumulator = 0;
            } else if (world.state() == GameWorld.State.WON) {
                game.continueAfterVictory();
                return;
            }
        }
        int choice = input.takeChoice();
        int clickedChoice = hud.takeChoice();
        if (choice == 0) choice = clickedChoice;
        if (choice != 0 && !world.paused() && world.state() == GameWorld.State.PLAYING
            && world.decisionPending()) {
            world.chooseDecision(choice);
            input.clear();
            accumulator = 0;
        }
        boolean choosing = world.decisionPending();
        audio.setPaused(world.paused() || openConversation != null || choosing);
        boolean interact = input.takeInteract();
        if (interact && choosing && !world.paused() && world.siege().isPresent()) {
            world.leaveSiegeNegotiation();
            choosing = false;
            audio.setPaused(false);
            input.clear();
            delta = 0;
        } else if (interact && !choosing && !world.paused() && world.state() == GameWorld.State.PLAYING
            && renderer.transitionOpacity() == 0) {
            if (world.siege().isPresent() && world.negotiateSiege()) {
                choosing = true;
                audio.setPaused(true);
            }
            Conversation next = openConversation == null ? nearbyConversation() : null;
            if (openConversation != next) {
                if (openConversation != null && openConversation.required()) {
                    world.confirmBriefing(openConversation.textKey());
                }
                openConversation = next;
                audio.setPaused(openConversation != null);
                accumulator = 0;
                input.consume();
                delta = 0;
            }
        }
        if (openConversation != null || choosing) {
            accumulator = 0;
            input.consume();
        } else if (!world.paused() && world.state() == GameWorld.State.PLAYING && renderer.transitionOpacity() == 0) {
            accumulator += Math.min(delta, .10f);
            while (accumulator >= GameWorld.STEP) {
                boolean inside = world.insideArena();
                world.update(GameWorld.STEP, input.consume());
                accumulator -= GameWorld.STEP;
                if (inside != world.insideArena() || world.decisionPending()) {
                    accumulator = 0;
                    input.clear();
                    break;
                }
            }
        } else {
            accumulator = 0;
            input.consume();
        }
        List<GameEvent> events = world.drainEvents();
        if (events.contains(GameEvent.VICTORY)) game.saveVictory();
        audio.play(events);
        int nextRegion = scenery.regionAt(world.player().x());
        if (!visitedRegions[nextRegion]) {
            visitedRegions[nextRegion] = true;
            hud.announce(level.definition().regions().get(nextRegion).announcementKey());
        }
        announceEvents(events);
        hud.showConversation(choosing ? null : nearbyConversation(), openConversation);
        renderer.render(world, openConversation == null && !choosing ? delta : 0,
            world.paused() || world.state() != GameWorld.State.PLAYING || openConversation != null || choosing
                ? 1 : (float) (accumulator / GameWorld.STEP));
        hud.render(world, openConversation == null && !choosing ? delta : 0, audio.muted(), renderer.deathElapsed());
    }

    private void announceEvents(List<GameEvent> events) {
        var definition = level.definition();
        var reward = definition.reward();
        for (GameEvent event : events) {
            switch (event) {
                case CHECKPOINT ->
                    hud.announce(world.crossing().isPresent() ? "notice.crossingCheckpoint" : "notice.checkpoint");
                case ARENA_START -> hud.announce(definition.texts().arenaNotice());
                case BOSS_DEFEATED -> reward.ifPresent(ability -> hud.announceReward(ability, world.player()));
                case GATES_OPEN -> {
                    if (reward.orElse(null) != SpecialAbility.BOW)
                        hud.announce(reward.isEmpty() ? definition.texts().exitObjective() : "notice.gatesOpen");
                }
                case REINFORCEMENTS -> {
                    if (!world.bossDefeated()) hud.announce("notice.reinforcements");
                }
                case SIEGE_SUPPLIES -> hud.announce("siege.supplies.secured");
                case SIEGE_SORTIE -> hud.announce("siege.sortie");
                case SIEGE_AGREEMENT -> hud.announce("siege.agreement");
                case CARAVAN_EVACUATION -> hud.announce("crossing.evacuation");
                case BANDAGE -> hud.announce("notice.bandage");
                default -> {
                }
            }
        }
    }

    private Conversation nearbyConversation() {
        if (world.paused() || world.state() != GameWorld.State.PLAYING || world.insideArena()) return null;
        var player = world.player();
        for (var conversation : level.definition().conversations())
            if (Math.abs(conversation.x() - player.x() - Player.WIDTH / 2) <= 76 && Math.abs(conversation.y() - player.y()) <= 44)
                return conversation;
        return null;
    }

    public boolean readingConversation() {
        return openConversation != null;
    }

    @Override
    public void resize(int width, int height) {
        renderer.resize(width, height);
        hud.resize(width, height);
    }

    @Override
    public void pause() {
        world.setPaused(true);
        input.clear();
        accumulator = 0;
        audio.setPaused(true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
        input.clear();
    }

    @Override
    public void dispose() {
        renderer.dispose();
        hud.dispose();
        level.dispose();
    }
}
