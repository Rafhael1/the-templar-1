package br.com.thecruzader.presentation;

import br.com.thecruzader.gameplay.GameWorld;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;

/**
 * Campaign resources and paused two-option decisions.
 */
final class ScenarioHud {
    private final GameAssets assets;
    private final Table resources = new Table(), decision = new Table();
    private final Label supplies, status, cargo, title, body, stocks, hint;
    private final Label[] optionTitles = new Label[2];
    private final Label[] optionDetails = new Label[2];
    private final Label[] optionEffects = new Label[2];
    private int clickedChoice;

    ScenarioHud(GameAssets assets, Stage stage) {
        this.assets = assets;
        resources.setFillParent(true);
        resources.bottom().padBottom(2);
        resources.setTouchable(Touchable.disabled);
        Table card = new Table();
        card.setBackground(assets.frame);
        card.pad(6, 18, 6, 18);
        supplies = line(card, 660, .8f, Color.SKY);
        status = line(card, 660, .7f, GameAssets.GOLD);
        cargo = line(card, 660, .65f, GameAssets.PAPER);
        resources.add(card);
        stage.addActor(resources);
        decision.setFillParent(true);
        decision.setBackground(assets.panel(new Color(.06f, .07f, .08f, .68f)));
        Table choices = new Table();
        choices.setBackground(assets.frame);
        choices.pad(24);
        title = label(1.18f, GameAssets.GOLD, Align.left);
        choices.add(title).colspan(2).width(656).left().row();
        body = label(.84f, GameAssets.PAPER, Align.left);
        choices.add(body).colspan(2).width(656).padTop(7).left().row();
        stocks = label(.72f, Color.SKY, Align.left);
        choices.add(stocks).colspan(2).width(656).padTop(12).left().row();
        choices.add(option(0)).size(320, 144).padTop(15).padRight(16);
        choices.add(option(1)).size(320, 144).padTop(15).row();
        hint = label(.69f, GameAssets.PAPER, Align.center);
        choices.add(hint).colspan(2).width(656).padTop(14);
        decision.add(choices);
        stage.addActor(decision);
        resources.setVisible(false);
        decision.setVisible(false);
    }

    private Button option(int index) {
        Button.ButtonStyle style = new Button.ButtonStyle();
        style.up = assets.frame.tint(Color.valueOf("b9c5c9"));
        style.over = assets.frame.tint(Color.valueOf("ffdb94"));
        style.down = assets.frame.tint(Color.valueOf("d9ae63"));
        Button button = new Button(style);
        button.pad(12, 14, 12, 14).top().left();
        Label key = label(.85f, GameAssets.GOLD, Align.center);
        key.setText(index + 1);
        key.setStyle(new Label.LabelStyle(key.getStyle()));
        key.getStyle().background = assets.panel(Color.valueOf("3d3529"));
        optionTitles[index] = label(.93f, GameAssets.PAPER, Align.left);
        optionDetails[index] = label(.73f, GameAssets.PAPER, Align.left);
        optionEffects[index] = label(.75f, Color.SKY, Align.left);
        button.add(key).size(29);
        button.add(optionTitles[index]).width(254).padLeft(9).left().row();
        button.add(optionDetails[index]).colspan(2).width(292).padTop(8).left().expandY().top().row();
        button.add(optionEffects[index]).colspan(2).width(292).padTop(7).left();
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                clickedChoice = index + 1;
            }
        });
        return button;
    }

    int takeChoice() {
        int choice = clickedChoice;
        clickedChoice = 0;
        return choice;
    }

    private Label label(float scale, Color color, int alignment) {
        Label label = new Label("", assets.skin);
        label.setWrap(true);
        label.setAlignment(alignment);
        label.setColor(color);
        label.setFontScale(scale * GameAssets.UI_FONT_SCALE);
        return label;
    }

    private Label line(Table table, int width, float scale, Color color) {
        Label label = label(scale, color, Align.center);
        table.add(label).width(width).row();
        return label;
    }

    void update(GameWorld world) {
        boolean playing = world.level().objective().isPresent() && !world.paused() && world.state() == GameWorld.State.PLAYING;
        resources.setVisible(playing);
        decision.setVisible(false);
        if (!playing) return;
        if (world.siege().isPresent()) {
            updateSiege(world);
            return;
        }
        updateCrossing(world);
    }

    private void updateSiege(GameWorld world) {
        var siege = world.siege().orElseThrow();
        String reserve = assets.texts.format("siege.status.reserve", siege.recovered(), siege.reserves());
        supplies.setText(reserve);
        cargo.setText("");
        cargo.setVisible(false);
        status.setColor(GameAssets.GOLD);
        if (siege.agreement() != null) {
            status.setText(assets.texts.format("siege.status.final", siege.remaining(), siege.departing()));
        } else if (siege.nearDefender(world.player())) {
            status.setText(assets.texts.text(siege.ready() ? "siege.interact" : "siege.missing"));
        } else if (siege.atUnsecuredDepot(world.player())) {
            status.setText(assets.texts.text("siege.depot"));
        } else {
            status.setText(assets.texts.format("siege.status.camp", siege.remaining()));
        }
        if (siege.negotiating())
            showDecision("siege.deal", reserve + "    "
                + assets.texts.format("siege.status.preview", siege.remaining(), siege.departing()), "siege.choose");
    }

    private void updateCrossing(GameWorld world) {
        cargo.setVisible(true);
        var crossing = world.crossing().orElseThrow();
        supplies.setText(assets.texts.format("crossing.supplies", (int) Math.ceil(crossing.water()),
            (int) Math.ceil(crossing.food()), (int) Math.ceil(crossing.heat())));
        String state = crossing.atWater(world.player()) ? "crossing.drinking"
            : crossing.shaded(world.player()) ? "crossing.shade"
            : crossing.storm(world.player()) ? "crossing.storm" : "crossing.sun";
        status.setColor(crossing.inDanger() ? Color.SALMON : GameAssets.GOLD);
        status.setText(crossing.inDanger() ? assets.texts.format(crossing.water() <= 0 ? "crossing.danger.thirst"
            : crossing.food() <= 0 ? "crossing.danger.hunger" : "crossing.danger.heat", (int) Math.ceil(crossing.harmInSeconds()))
            : assets.texts.text(crossing.heat() >= 80 ? "crossing.hot" : state));
        cargo.setText(assets.texts.format("crossing.cargo", crossing.animals(), crossing.wounded(), crossing.equipment()));
        if (crossing.pendingDecision() == null) return;
        showDecision("crossing." + crossing.pendingDecision().name().toLowerCase(java.util.Locale.ROOT),
            supplies.getText(), "decision.choose");
    }

    private void showDecision(String key, CharSequence reserve, String hintKey) {
        resources.setVisible(false);
        decision.setVisible(true);
        stocks.setText(reserve);
        hint.setText(assets.texts.text(hintKey));
        title.setText(assets.texts.text(key + ".title"));
        body.setText(assets.texts.text(key + ".body"));
        for (int i = 0; i < optionTitles.length; i++) {
            String option = key + "." + (i + 1);
            optionTitles[i].setText(assets.texts.text(option));
            optionDetails[i].setText(assets.texts.text(option + ".detail"));
            optionEffects[i].setText(assets.texts.text(option + ".effect"));
        }
    }
}
