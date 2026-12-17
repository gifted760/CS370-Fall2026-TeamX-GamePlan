package com.gameplan;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.function.Consumer;

public class ShopWindow {

    private static final double PREVIEW_SIZE = 84;

    // onEquipAvatar is called with the avatar the player picks
    public static void open(Stage owner, AppData data, Consumer<Avatar> onEquipAvatar) {

        Stage shopStage = new Stage();
        shopStage.setTitle("GamePlan - Shop");
        shopStage.initOwner(owner);
        shopStage.initModality(Modality.WINDOW_MODAL);

        Label title = new Label("GamePlan Shop");
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");

        int playerLevel = data.exp.getLevel();
        Label level = new Label("Current Level: " + playerLevel);

        // ---- Avatars ----
        Label avatarsTitle = sectionTitle("Avatars");
        Label avatarsHint = new Label("Your avatar evolves at levels 5, 10, 25 and 50. Hover over one to see its next look.");
        avatarsHint.setWrapText(true);
        avatarsHint.getStyleClass().add("shop-hint");

        TilePane avatarGrid = new TilePane(12, 12);
        avatarGrid.setPrefColumns(3);
        avatarGrid.setAlignment(Pos.CENTER);
        Runnable[] fillGrid = new Runnable[1];
        fillGrid[0] = () -> {
            avatarGrid.getChildren().clear();
            for (Avatar avatar : Avatar.values()) {
                avatarGrid.getChildren().add(avatarCard(avatar, data.avatar, playerLevel, picked -> {
                    onEquipAvatar.accept(picked);
                    fillGrid[0].run();
                }));
            }
        };
        fillGrid[0].run();

        // ---- Skins ----
        Label skinsTitle = sectionTitle("Skins");
        Label skinsHint = new Label("Complete tasks to unlock new skins!");
        skinsHint.getStyleClass().add("shop-hint");
        VBox skins = new VBox(12);
        skins.setAlignment(Pos.CENTER);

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
            skins.getChildren().add(skinButton);
        }

        // Close the shop
        Button closeButton = new Button("Close Shop");
        closeButton.setOnAction(e -> shopStage.close());

        VBox layout = new VBox(14, title, level, avatarsTitle, avatarsHint, avatarGrid,
                skinsTitle, skinsHint, skins, closeButton);
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setPadding(new Insets(25));

        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        Scene shopScene = new Scene(scroll, 560, 720);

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

    // A card with a preview of the avatar as it looks at the player's level
    private static VBox avatarCard(Avatar avatar, Avatar equipped, int playerLevel, Consumer<Avatar> onEquip) {
        boolean unlocked = avatar.isUnlocked(playerLevel);
        int stage = Avatar.stageFor(playerLevel);

        Pane preview = AvatarArt.draw(avatar, stage, false, PREVIEW_SIZE);
        if (!unlocked) {
            preview.setEffect(new ColorAdjust(0, 0, -1, 0)); // a dark silhouette until it's unlocked
            preview.setOpacity(0.35);
        }
        HBox previewBox = new HBox(preview);
        previewBox.setAlignment(Pos.CENTER);

        Label name = new Label(unlocked ? avatar.toString() : "???");
        name.getStyleClass().add("avatar-card-name");
        Label stageLabel = new Label(unlocked
                ? "Stage " + (stage + 1) + ": " + avatar.getStagePart(stage)
                : "Unlocks at level " + avatar.getUnlockLevel());
        stageLabel.getStyleClass().add("shop-hint");
        stageLabel.setWrapText(true);
        stageLabel.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Button button = new Button(avatar == equipped ? "Equipped" : unlocked ? "Equip" : "Locked");
        button.getStyleClass().add("avatar-card-button");
        button.setDisable(!unlocked || avatar == equipped);
        button.setOnAction(e -> onEquip.accept(avatar));

        VBox card = new VBox(6, previewBox, name, stageLabel, button);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(150);
        card.getStyleClass().add("avatar-card");
        if (avatar == equipped) {
            card.getStyleClass().add("equipped");
        }

        // Hover: what it turns into next
        if (unlocked && stage < Avatar.maxStage()) {
            Tooltip next = new Tooltip("At level " + Avatar.levelForStage(stage + 1) + ": "
                    + avatar.getStagePart(stage + 1));
            next.setGraphic(AvatarArt.draw(avatar, stage + 1, false, PREVIEW_SIZE));
            next.setShowDelay(Duration.millis(250));
            Tooltip.install(card, next);
        }
        return card;
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("shop-section-title");
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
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
