package com.gameplan;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// How dates and times are written across the app
final class Formats {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d");
    private static final DateTimeFormatter DAY_WITH_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("h a", Locale.US);

    private Formats() {}

    // "Today", "Tomorrow", "Yesterday", "Mon, Dec 14", or "Dec 14, 2027" outside this year
    static String day(LocalDate date, LocalDate today) {
        if (date.equals(today)) return "Today";
        if (date.equals(today.plusDays(1))) return "Tomorrow";
        if (date.equals(today.minusDays(1))) return "Yesterday";
        return date.format(date.getYear() == today.getYear() ? DAY : DAY_WITH_YEAR);
    }

    // "3:30 PM"
    static String time(LocalTime time) {
        return time.format(TIME);
    }

    // Short form for ranges: "3 PM", "3:30 PM"
    private static String shortTime(LocalTime time) {
        return time.format(time.getMinute() == 0 ? HOUR : TIME);
    }

    // "3 PM", "3 – 5 PM", "11:30 AM – 1 PM"
    static String timeRange(LocalTime start, LocalTime end) {
        if (end == null) {
            return shortTime(start);
        }
        boolean sameHalf = (start.getHour() < 12) == (end.getHour() < 12);
        String from = shortTime(start);
        if (sameHalf) {
            from = from.substring(0, from.length() - 3); // drop " AM"/" PM", the end time says it
        }
        return from + " – " + shortTime(end);
    }

    // When the task is scheduled, if it's planned for a different day or has a time; otherwise ""
    static String schedule(Task task, LocalDate today) {
        boolean planned = task.getPlannedDate() != null && !task.getPlannedDate().equals(task.getDueDate());
        if (!planned && !task.hasTime()) {
            return "";
        }
        String text = day(task.getScheduledDate(), today);
        if (task.hasTime()) {
            text += ", " + timeRange(task.getStartTime(), task.getEndTime());
        }
        return text;
    }
}
