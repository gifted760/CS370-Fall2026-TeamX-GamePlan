import javafx.collections.ListChangeListener;
import javafx.scene.Scene;
import javafx.stage.PopupWindow;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

public final class ThemeManager {

    public enum Theme {
        LIGHT("Light", null), // just style.css
        DARK("Dark", "style2.css"),
        RETRO("Retro", "style3.css");
        // To add a theme: make style4.css and add e.g. OCEAN("Ocean", "style4.css") here

        private final String label;
        private final String file;

        Theme(String label, String file) {
            this.label = label;
            this.file = file;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final String BASE_STYLESHEET = "style.css";
    private static final String SKIP_KEY = "ThemeManager.skip";

    // Remembers the chosen theme between launches
    private static final Preferences PREFS = Preferences.userRoot().node("gameplan");
    private static final String PREF_KEY = "theme";

    private static Theme current = loadSavedTheme();
    private static boolean started = false;

    private ThemeManager() {}

    /** Call once at startup: themes every window as it opens. */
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
        Window.getWindows().forEach(ThemeManager::applyTo);
    }

    public static Theme getTheme() {
        return current;
    }

    /** Switches every open window to the given theme and remembers it for next time. */
    public static void setTheme(Theme theme) {
        current = theme;
        PREFS.put(PREF_KEY, theme.name());
        Window.getWindows().forEach(ThemeManager::applyTo);
    }

    /** The stylesheet URLs for a theme, in load order: style.css, then the theme's own file. */
    public static List<String> stylesheetsFor(Theme theme) {
        List<String> sheets = new ArrayList<>();
        sheets.add(url(BASE_STYLESHEET));
        if (theme.file != null) {
            sheets.add(url(theme.file));
        }
        return sheets;
    }

    /** Leaves a scene with its own look (e.g. the CalendarFX calendar, which has its own styles). */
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
        // Take off any of our stylesheets, then add the base and the current theme in order
        sheets.remove(url(BASE_STYLESHEET));
        for (Theme theme : Theme.values()) {
            if (theme.file != null) {
                sheets.remove(url(theme.file));
            }
        }
        sheets.addAll(stylesheetsFor(current));
    }

    private static String url(String fileName) {
        return ThemeManager.class.getResource(fileName).toExternalForm();
    }

    private static Theme loadSavedTheme() {
        try {
            return Theme.valueOf(PREFS.get(PREF_KEY, Theme.LIGHT.name()));
        } catch (IllegalArgumentException e) {
            return Theme.LIGHT; // saved theme no longer exists
        }
    }
}
