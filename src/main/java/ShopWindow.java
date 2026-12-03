import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ShopWindow {

    public static void open(Stage owner, ExpSystem expSystem) {

        Stage shopStage = new Stage();
        shopStage.setTitle("GamePlan - Shop");
        shopStage.initOwner(owner);
        shopStage.initModality(Modality.WINDOW_MODAL);

        Label title = new Label("GamePlan Shop");
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");

        Label subtitle = new Label("Complete tasks to unlock new skins!");

        Label level = new Label(
            "Current Level: " + expSystem.getLevel()
        );

        // Galaxy skin unlocks at Level 2
        Button galaxyButton = new Button(
            expSystem.getLevel() >= 2
                ? "Equip Galaxy Skin"
                : "Galaxy Skin - Locked (Level 2)"
        );

        galaxyButton.setDisable(expSystem.getLevel() < 2);
        galaxyButton.getStyleClass().add("galaxy-button");

        // Forest skin unlocks at Level 3
        Button forestButton = new Button(
            expSystem.getLevel() >= 3
                ? "Equip Forest Skin"
                : "Forest Skin - Locked (Level 3)"
        );

        forestButton.setDisable(expSystem.getLevel() < 3);
        forestButton.getStyleClass().add("forest-button");

        // Apply Galaxy skin
        galaxyButton.setOnAction(e -> {
            applySkin(owner, "galaxy.css");
            shopStage.close();
        });

        // Apply Forest skin
        forestButton.setOnAction(e -> {
            applySkin(owner, "forest.css");
            shopStage.close();
        });

        // Return to the default appearance
        Button defaultButton = new Button("Default Skin");
        defaultButton.setPrefWidth(280);
        defaultButton.getStyleClass().add("default-button");

        defaultButton.setOnAction(e -> {
            applySkin(owner, null);
            shopStage.close();
        });

        // Close the shop
        Button closeButton = new Button("Close Shop");
        closeButton.setOnAction(e -> shopStage.close());

        galaxyButton.setPrefWidth(280);
        forestButton.setPrefWidth(280);

        // Arrange the shop elements
        VBox layout = new VBox(
            20,
            title,
            subtitle,
            level,
            galaxyButton,
            forestButton,
            defaultButton,
            closeButton
        );

        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(25));

        Scene shopScene = new Scene(layout, 450, 480);

        // Apply the shop stylesheet
        shopScene.getStylesheets().add(
            ShopWindow.class.getResource("/shop.css")
                .toExternalForm()
        );

        shopStage.setScene(shopScene);
        shopStage.setResizable(false);
        shopStage.showAndWait();
    }

    // Change the skin of the main GamePlan window
    private static void applySkin(Stage owner, String skinFile) {

        Scene mainScene = owner.getScene();

        // Remove previously equipped shop skins
        mainScene.getStylesheets().removeIf(css ->
            css.endsWith("/galaxy.css") ||
            css.endsWith("/forest.css")
        );

        // Apply the selected skin
        if (skinFile != null) {
            mainScene.getStylesheets().add(
                ShopWindow.class.getResource("/" + skinFile)
                    .toExternalForm()
            );
        }
    }

    // Check if the current skin is still unlocked
    public static void validateSkin(Scene scene, int currentLevel) {
        if (scene == null) {
            return;
        }

        scene.getStylesheets().removeIf(stylesheet ->
            (stylesheet.endsWith("galaxy.css") && currentLevel < 2)
            ||
            (stylesheet.endsWith("forest.css") && currentLevel < 3)
        );
    }
}