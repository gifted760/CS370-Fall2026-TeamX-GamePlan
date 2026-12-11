package com.gameplan;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

// Gives each category a color that stays the same between launches.
// The colors match CalendarFX's calendar styles 1-7, so a category looks the same
// in the task list and in the calendar.
public class Categories {

    // CalendarFX style1 ... style7 colors (index 0 = style1)
    private static final String[] COLORS = {
            "#77C04B", "#418FCB", "#F7D15B", "#9D5B9F", "#D0525F", "#F9844B", "#AE663E"
    };
    // Tasks with no category use style2 (blue); categories use the other six in turn
    private static final int UNCATEGORIZED_STYLE = 2;
    private static final int[] CATEGORY_STYLES = {1, 5, 4, 6, 3, 7};

    private final Map<String, Integer> styles = new LinkedHashMap<>(); // category -> style 1-7

    // CalendarFX style number (1-7) for a category, picking a new one the first time it's seen
    public int styleOf(String category) {
        if (category == null || category.isEmpty()) {
            return UNCATEGORIZED_STYLE;
        }
        return styles.computeIfAbsent(category,
                c -> CATEGORY_STYLES[styles.size() % CATEGORY_STYLES.length]);
    }

    public String colorOf(String category) {
        return COLORS[styleOf(category) - 1];
    }

    public Collection<String> names() {
        return styles.keySet();
    }

    public Map<String, Integer> asMap() {
        return styles;
    }

    public void putAll(Map<String, Integer> saved) {
        saved.forEach((name, style) -> {
            if (style >= 1 && style <= 7) {
                styles.put(name, style);
            }
        });
    }
}
