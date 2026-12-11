package com.gameplan;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;


// Shows the player's level as a number inside a ring that fills up with EXP,
// with "Level N" and "x/y EXP" text beside it
public class SortLevelExp extends HBox {

    private static final double RING_RADIUS = 20;
    private static final Duration FILL_TIME = Duration.millis(500); // time for one fill animation step

    private final Label levelNumber = new Label("1");
    private final Label levelL = new Label("Level 1");
    private final Label expL = new Label("0/100 EXP");
    private final Arc progressArc = new Arc(0, 0, RING_RADIUS, RING_RADIUS, 90, 0);
    private final StackPane levelRing;
    private final Tooltip ringTooltip = new Tooltip();
    private final ExpSystem expSystem;
    private SequentialTransition ringAnimation; // the fill animation currently playing, if any
    private int shownLevel = -1;                // level the ring is showing; -1 until first update

    public SortLevelExp(ExpSystem expSystem) {

        this.expSystem = expSystem;

        setSpacing(10); //spacing between
        setAlignment(Pos.CENTER_LEFT);

        // Grey track: the full ring that the progress fills over
        Circle track = new Circle(0, 0, RING_RADIUS);
        track.getStyleClass().add("level-ring-track");

        // Progress: starts at the top (90 degrees) and runs clockwise (negative length)
        progressArc.setType(ArcType.OPEN);
        progressArc.setStrokeLineCap(StrokeLineCap.ROUND);
        progressArc.getStyleClass().add("level-ring-progress");

        // A Group keeps the arc and track centered on the same point; a StackPane would
        // re-center the arc by its own (partial) bounds and knock it out of line
        Group ring = new Group(track, progressArc);

        levelNumber.getStyleClass().add("level-number");
        levelRing = new StackPane(ring, levelNumber);
        levelRing.getStyleClass().add("level-ring");
        Tooltip.install(levelRing, ringTooltip);

        levelL.getStyleClass().add("level-title");
        expL.getStyleClass().add("level-exp");
        VBox textContainer = new VBox(2, levelL, expL);
        textContainer.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(levelRing, textContainer);
        updateDisplay();
    }

    public void updateDisplay() {
        int level = expSystem.getLevel();
        levelNumber.setText(String.valueOf(level));
        levelL.setText("Level " + level);

        if (expSystem.isMaxLevel()) {
            expL.setText("Max Level");
            ringTooltip.setText("Max level reached!");
            animateRing(level, -360); // full ring
            if (!levelRing.getStyleClass().contains("max-level")) {
                levelRing.getStyleClass().add("max-level");
            }
        } else {
            String exp = expSystem.getExpInLevel() + "/" + expSystem.getNextLevelExp() + " EXP";
            expL.setText(exp);
            ringTooltip.setText(exp + " to Level " + (level + 1));
            animateRing(level, -360 * expSystem.getProgressToNextLevel()); // fills clockwise
            levelRing.getStyleClass().remove("max-level"); // e.g. after an undo drops the level
        }
    }

    // Smoothly moves the ring to targetLength (0 = empty, -360 = full).
    // Level up: fill to full, then restart from empty. Level down (undo): drain to empty,
    // then restart from full. Same level: move straight to the new amount.
    private void animateRing(int level, double targetLength) {
        if (ringAnimation != null) {
            ringAnimation.stop(); // a new update interrupts any animation still playing
        }

        if (shownLevel == -1) {
            progressArc.setLength(targetLength); // first display: no animation on startup
            shownLevel = level;
            return;
        }

        ringAnimation = new SequentialTransition();
        if (level > shownLevel && targetLength == -360) {
            ringAnimation.getChildren().add(fillTo(-360)); // reached max level: just fill up and stay full
        } else {
            if (level > shownLevel) {
                ringAnimation.getChildren().add(fillTo(-360));
                ringAnimation.getChildren().add(jumpTo(0));
            } else if (level < shownLevel) {
                ringAnimation.getChildren().add(fillTo(0));
                ringAnimation.getChildren().add(jumpTo(-360));
            }
            ringAnimation.getChildren().add(fillTo(targetLength));
        }
        shownLevel = level;
        ringAnimation.play();
    }

    // One eased step from wherever the ring is to the given length
    private Timeline fillTo(double length) {
        return new Timeline(new KeyFrame(FILL_TIME,
                new KeyValue(progressArc.lengthProperty(), length, Interpolator.EASE_BOTH)));
    }

    // An instant reset of the ring (no visible movement)
    private Timeline jumpTo(double length) {
        return new Timeline(new KeyFrame(Duration.ONE,
                new KeyValue(progressArc.lengthProperty(), length)));
    }
}
