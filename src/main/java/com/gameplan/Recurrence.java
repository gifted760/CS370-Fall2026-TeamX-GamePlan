package com.gameplan;

import java.time.DayOfWeek;
import java.time.LocalDate;

// How often a task repeats. Completing a repeating task adds its next one.
public enum Recurrence {
    NONE("Doesn't repeat"),
    DAILY("Every day"),
    WEEKDAYS("Every weekday"),
    WEEKLY("Every week"),
    MONTHLY("Every month");

    private final String label;

    Recurrence(String label) {
        this.label = label;
    }

    // The due date after this one
    public LocalDate next(LocalDate date) {
        return switch (this) {
            case NONE -> date;
            case DAILY -> date.plusDays(1);
            case WEEKDAYS -> {
                LocalDate next = date.plusDays(1);
                while (next.getDayOfWeek() == DayOfWeek.SATURDAY || next.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    next = next.plusDays(1);
                }
                yield next;
            }
            case WEEKLY -> date.plusWeeks(1);
            case MONTHLY -> date.plusMonths(1);
        };
    }

    @Override
    public String toString() {
        return label;
    }
}
