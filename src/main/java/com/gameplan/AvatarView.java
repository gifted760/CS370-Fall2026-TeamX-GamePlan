package com.gameplan;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

// The avatar in the header. It gently breathes, bounces when a task is finished,
// flashes into its new look when it evolves, and dozes off when the daily streak is at risk.
public class AvatarView extends StackPane {

    private final double size;
    private final StackPane mover = new StackPane();   // moved by bounces and evolutions
    private final StackPane breather = new StackPane(); // scaled by the idle breathing
    private final Circle flash;
    private final Label snore = new Label("z z");
    private final Tooltip tooltip = new Tooltip();
    private final ScaleTransition breathing;
    private final FadeTransition snoring;
    private Animation reaction; // the bounce or evolution playing, if any

    private Avatar shownAvatar;
    private int shownStage = -1;
    private boolean shownSleepy;

    public AvatarView(double size) {
        this.size = size;
        getStyleClass().add("avatar-view");

        Circle backdrop = new Circle(size / 2 + 2);
        backdrop.getStyleClass().add("avatar-backdrop");

        flash = new Circle(size / 2 + 2);
        flash.getStyleClass().add("avatar-flash");
        flash.setOpacity(0);
        flash.setMouseTransparent(true);

        snore.getStyleClass().add("avatar-snore");
        snore.setVisible(false);
        snore.setMouseTransparent(true);
        snore.setTranslateX(size / 2);
        snore.setTranslateY(-size / 2);

        mover.getChildren().add(breather);
        getChildren().addAll(backdrop, mover, flash, snore);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        Tooltip.install(this, tooltip);

        breathing = new ScaleTransition(Duration.seconds(1.6), breather);
        breathing.setFromY(1.0);
        breathing.setToY(1.04);
        breathing.setAutoReverse(true);
        breathing.setCycleCount(Animation.INDEFINITE);
        breathing.setInterpolator(Interpolator.EASE_BOTH);
        breathing.play();

        snoring = new FadeTransition(Duration.seconds(1.2), snore);
        snoring.setFromValue(0.2);
        snoring.setToValue(1);
        snoring.setAutoReverse(true);
        snoring.setCycleCount(Animation.INDEFINITE);
    }

    // Shows the avatar for this level. If the same avatar just reached a new stage, it evolves on screen.
    public void show(Avatar avatar, int level, boolean sleepy) {
        int stage = Avatar.stageFor(level);
        if (avatar == shownAvatar && stage == shownStage && sleepy == shownSleepy) {
            return;
        }
        boolean evolved = avatar == shownAvatar && stage > shownStage;
        boolean switched = shownAvatar != null && avatar != shownAvatar;
        shownAvatar = avatar;
        shownStage = stage;
        shownSleepy = sleepy;
        updateTooltip(avatar, stage, sleepy);

        snore.setVisible(sleepy);
        if (sleepy) snoring.play(); else snoring.stop();
        breathing.setRate(sleepy ? 0.6 : 1.0);

        if (evolved) {
            evolve(avatar, stage, sleepy);
        } else {
            redraw(avatar, stage, sleepy);
            if (switched) bounce();
        }
    }

    // A little hop, e.g. when a task is completed. Skipped while it's evolving.
    public void bounce() {
        if (reaction != null && reaction.getStatus() == Animation.Status.RUNNING) {
            return;
        }
        TranslateTransition up = new TranslateTransition(Duration.millis(140), mover);
        up.setToY(-size * 0.18);
        up.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition down = new TranslateTransition(Duration.millis(160), mover);
        down.setToY(0);
        down.setInterpolator(Interpolator.EASE_IN);
        // Squash on landing
        ScaleTransition squash = new ScaleTransition(Duration.millis(90), mover);
        squash.setToX(1.12);
        squash.setToY(0.88);
        ScaleTransition settle = new ScaleTransition(Duration.millis(120), mover);
        settle.setToX(1);
        settle.setToY(1);
        reaction = new SequentialTransition(up, down, squash, settle);
        reaction.play();
    }

    // Flash bright, swap in the new look at the peak, then pop back to size
    private void evolve(Avatar avatar, int stage, boolean sleepy) {
        if (reaction != null) reaction.stop();
        mover.setTranslateY(0);

        FadeTransition flashIn = new FadeTransition(Duration.millis(300), flash);
        flashIn.setToValue(0.95);
        ScaleTransition grow = new ScaleTransition(Duration.millis(300), mover);
        grow.setToX(1.3);
        grow.setToY(1.3);
        ParallelTransition charge = new ParallelTransition(flashIn, grow);
        charge.setOnFinished(e -> redraw(avatar, stage, sleepy));

        FadeTransition flashOut = new FadeTransition(Duration.millis(500), flash);
        flashOut.setToValue(0);
        // Shrinks a little past normal size, then settles: a springy "pop"
        ScaleTransition shrink = new ScaleTransition(Duration.millis(280), mover);
        shrink.setToX(0.9);
        shrink.setToY(0.9);
        ScaleTransition settle = new ScaleTransition(Duration.millis(220), mover);
        settle.setToX(1);
        settle.setToY(1);
        settle.setInterpolator(Interpolator.EASE_OUT);
        reaction = new SequentialTransition(charge,
                new ParallelTransition(flashOut, new SequentialTransition(shrink, settle)));
        reaction.setOnFinished(e -> { flash.setOpacity(0); mover.setScaleX(1); mover.setScaleY(1); });
        reaction.play();
    }

    private void redraw(Avatar avatar, int stage, boolean sleepy) {
        Pane art = AvatarArt.draw(avatar, stage, sleepy, size);
        breather.getChildren().setAll(art);
    }

    private void updateTooltip(Avatar avatar, int stage, boolean sleepy) {
        StringBuilder text = new StringBuilder(avatar + " · stage " + (stage + 1) + " of " + Avatar.stageCount());
        if (stage < Avatar.maxStage()) {
            text.append("\nNext evolution at level ").append(Avatar.levelForStage(stage + 1))
                    .append(": ").append(avatar.getStagePart(stage + 1));
        } else {
            text.append("\nFully evolved!");
        }
        if (sleepy) {
            text.append("\nIt's getting sleepy: finish a task today to keep your streak.");
        }
        text.append("\nClick to change your avatar in the Shop.");
        tooltip.setText(text.toString());
    }
}
