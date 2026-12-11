package com.gameplan;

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

        int playerLevel = expSystem.getLevel();
        Label level = new Label("Current Level: " + playerLevel);

        VBox layout = new VBox(20, title, subtitle, level);

        // One button per skin, locked until the player reaches its level
        for (SkinManager.Skin skin : SkinManager.Skin.values()) {
            Button skinButton = new Button(buttonText(skin, playerLevel));
            skinButton.setPrefWidth(280);
            skinButton.setDisable(!skin.isUnlocked(playerLevel));
            // e.g. "galaxy-button", colored in shop.css
            skinButton.getStyleClass().add(skin.name().toLowerCase() + "-button");

            skinButton.setOnAction(e -> {
                SkinManager.setSkin(skin);
                shopStage.close();
            });
            layout.getChildren().add(skinButton);
        }

        // Close the shop
        Button closeButton = new Button("Close Shop");
        closeButton.setOnAction(e -> shopStage.close());
        layout.getChildren().add(closeButton);

        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(25));

        Scene shopScene = new Scene(layout, 450, 600);

        // The shop keeps its own look instead of the equipped skin
        SkinManager.exclude(shopScene);
        shopScene.getStylesheets().add(
            ShopWindow.class.getResource("/shop.css")
                .toExternalForm()
        );

        shopStage.setScene(shopScene);
        shopStage.setResizable(false);
        shopStage.showAndWait();
    }

    private static String buttonText(SkinManager.Skin skin, int playerLevel) {
        if (!skin.isUnlocked(playerLevel)) {
            return skin + " Skin - Locked (Level " + skin.getUnlockLevel() + ")";
        }
        if (skin == SkinManager.getSkin()) {
            return skin + " Skin - Equipped";
        }
        return "Equip " + skin + " Skin";
    }
}
