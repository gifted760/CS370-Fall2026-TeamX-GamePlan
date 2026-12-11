package com.gameplan;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

// Small notices that slide in at the bottom-right corner and fade away on their own,
// instead of pop-up windows that have to be clicked closed. Click one to close it early.
public class Toast extends VBox {

    private static final Duration SHOW_TIME = Duration.seconds(3.5);

    public Toast() {
        super(8);
        setAlignment(Pos.BOTTOM_RIGHT);
        setPadding(new Insets(16));
        setPickOnBounds(false);              // clicks on empty space reach the window below
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
    }

    public void show(String iconCode, String title, String message) {
        show(iconCode, title, message, false);
    }

    // highlight: the gold style, for level-ups
    public void show(String iconCode, String title, String message, boolean highlight) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("toast-title");
        VBox card = new VBox(2, titleLabel);
        if (message != null && !message.isEmpty()) {
            Label messageLabel = new Label(message);
            messageLabel.getStyleClass().add("toast-message");
            messageLabel.setWrapText(true);
            card.getChildren().add(messageLabel);
        }
        titleLabel.setGraphic(new FontIcon(iconCode));
        card.getStyleClass().add("toast");
        if (highlight) {
            card.getStyleClass().add("toast-highlight");
        }
        card.setMaxWidth(320);
        card.setMinWidth(220);
        getChildren().add(card);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(180), card);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(180), card);
        slideIn.setFromY(12);
        slideIn.setToY(0);
        FadeTransition fadeOut = new FadeTransition(Duration.millis(400), card);
        fadeOut.setToValue(0);

        SequentialTransition life = new SequentialTransition(new PauseTransition(SHOW_TIME), fadeOut);
        life.setOnFinished(e -> getChildren().remove(card));
        card.setOnMouseClicked(e -> {
            life.stop();
            getChildren().remove(card);
        });
        fadeIn.play();
        slideIn.play();
        life.play();
    }
}
