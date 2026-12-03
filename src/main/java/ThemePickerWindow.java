import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;

public class ThemePickerWindow {

    private final Stage stage = new Stage();
    private final List<VBox> cards = new ArrayList<>();

    public ThemePickerWindow(Window owner) {
        stage.setTitle("Choose Theme");
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setResizable(false);

        Label title = new Label("Choose a theme");
        title.getStyleClass().add("theme-picker-title");

        // One preview card per theme, side by side
        HBox cardRow = new HBox(15);
        for (ThemeManager.Theme theme : ThemeManager.Theme.values()) {
            VBox card = createCard(theme);
            cards.add(card);
            cardRow.getChildren().add(card);
        }
        updateCurrentCard();

        Button doneButton = new Button("Done");
        doneButton.setDefaultButton(true); // Enter closes the window
        doneButton.setOnAction(e -> stage.close());
        HBox buttons = new HBox(doneButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox layout = new VBox(15, title, cardRow, buttons);
        layout.setPadding(new Insets(20));

        Scene scene = new Scene(layout);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });
        stage.setScene(scene); // styled automatically by ThemeManager when shown
    }

    public void show() {
        stage.show();
    }

    // A small preview of a theme: its name, sample text, and its main colors
    private VBox createCard(ThemeManager.Theme theme) {
        Label name = new Label(theme.toString());
        name.getStyleClass().add("theme-card-name");

        Label sampleTask = new Label("Finish homework");
        Label sampleDetails = new Label("Due Dec 3  -  50 points");
        sampleDetails.getStyleClass().add("theme-card-muted");

        HBox swatches = new HBox(6,
                swatch("primary"), swatch("success"), swatch("danger"), swatch("gold"));

        // "Current" tag, only shown on the theme in use (see updateCurrentCard)
        Label currentTag = new Label("Current", new FontIcon("fa-check-circle"));
        currentTag.getStyleClass().add("theme-card-current");
        currentTag.managedProperty().bind(currentTag.visibleProperty()); // hidden = takes no space

        // Name on the left, "Current" tag on the right
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(name, spacer, currentTag);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(header, sampleTask, sampleDetails, swatches);
        card.getProperties().put("currentTag", currentTag);
        // "root" makes this card use its own theme's color variables
        card.getStyleClass().addAll("root", "theme-card");
        card.getStylesheets().setAll(ThemeManager.stylesheetsFor(theme));
        card.setUserData(theme);

        card.setOnMouseClicked(e -> {
            ThemeManager.setTheme(theme);
            updateCurrentCard();
        });
        return card;
    }

    private static Region swatch(String colorName) {
        Region swatch = new Region();
        swatch.getStyleClass().addAll("theme-swatch", colorName);
        return swatch;
    }

    // Outline the card of the theme that's currently in use
    private void updateCurrentCard() {
        for (VBox card : cards) {
            boolean current = card.getUserData() == ThemeManager.getTheme();
            card.getStyleClass().remove("current-theme");
            if (current) {
                card.getStyleClass().add("current-theme");
            }
            ((Label) card.getProperties().get("currentTag")).setVisible(current);
        }
    }
}
