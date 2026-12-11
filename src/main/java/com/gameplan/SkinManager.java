package com.gameplan;

import javafx.collections.ListChangeListener;
import javafx.scene.Scene;
import javafx.stage.PopupWindow;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

public final class SkinManager {

    public enum Skin {
        DEFAULT("Default", null, 1),          // just style.css
        DARK("Dark", "dark.css", 1),
        GALAXY("Galaxy", "galaxy.css", 5),
        FOREST("Forest", "forest.css", 10),
        RETRO("Retro", "retro.css", 15);
        // To add a skin: make its .css file and add e.g. OCEAN("Ocean", "ocean.css", 6) here

        private final String label;
        private final String file;
        private final int unlockLevel;

        Skin(String label, String file, int unlockLevel) {
            this.label = label;
            this.file = file;
            this.unlockLevel = unlockLevel;
        }

        public int getUnlockLevel() {
            return unlockLevel;
        }

        public boolean isUnlocked(int level) {
            return level >= unlockLevel;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final String BASE_STYLESHEET = "style.css";
    private static final String SKIP_KEY = "SkinManager.skip";

    // Saved with the rest of the app's data (see Storage)
    private static Skin current = Skin.DEFAULT;
    private static boolean started = false;
    private static Runnable onChange = () -> {};

    private SkinManager() {}

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                for (Window window : change.getAddedSubList()) {
                    applyTo(window);
                }
            }
        });
        Window.getWindows().forEach(SkinManager::applyTo);
    }

    public static Skin getSkin() {
        return current;
    }

    public static void setSkin(Skin skin) {
        boolean changed = skin != current;
        current = skin;
        Window.getWindows().forEach(SkinManager::applyTo);
        if (changed) {
            onChange.run();
        }
    }

    // Called whenever the equipped skin changes (used to save it)
    public static void setOnChange(Runnable listener) {
        onChange = listener;
    }

    public static void validate(int level) {
        if (!current.isUnlocked(level)) {
            setSkin(Skin.DEFAULT);
        }
    }

    public static void exclude(Scene scene) {
        scene.getProperties().put(SKIP_KEY, true);
    }

    private static void applyTo(Window window) {
        // Popups (date picker, menus, tooltips) already use their owner window's stylesheets
        if (!(window instanceof PopupWindow)) {
            applyTo(window.getScene());
        }
    }

    private static void applyTo(Scene scene) {
        if (scene == null || scene.getProperties().containsKey(SKIP_KEY)) {
            return;
        }
        List<String> sheets = scene.getStylesheets();
        // Take off any of our stylesheets, then add the base and the current skin in order
        sheets.remove(url(BASE_STYLESHEET));
        for (Skin skin : Skin.values()) {
            if (skin.file != null) {
                sheets.remove(url(skin.file));
            }
        }
        sheets.addAll(stylesheetsFor(current));
    }

    private static List<String> stylesheetsFor(Skin skin) {
        List<String> sheets = new ArrayList<>();
        sheets.add(url(BASE_STYLESHEET));
        if (skin.file != null) {
            sheets.add(url(skin.file));
        }
        return sheets;
    }

    private static String url(String fileName) {
        return SkinManager.class.getResource("/" + fileName).toExternalForm();
    }
}
