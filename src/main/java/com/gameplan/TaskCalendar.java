package com.gameplan;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.model.Interval;
import com.calendarfx.view.CalendarView;
import com.calendarfx.view.DateControl;

import javafx.application.Platform;
import javafx.scene.layout.BorderPane;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The planner calendar. Each category gets its own color, and the list on the left
// can hide or show categories. Drag a task to another day or time to reschedule it;
// double-click it to edit it.
public class TaskCalendar extends BorderPane {

    public interface Actions {
        // The task was dragged: the new day, and its times (null for an all-day task)
        void reschedule(Task task, LocalDate day, LocalTime start, LocalTime end);
        void edit(Task task);
    }

    private static final String NO_CATEGORY = "No category";

    private final Actions actions;
    private final Categories categories;
    private final CalendarView calendarView = new CalendarView();
    private final CalendarSource source = new CalendarSource("Categories");
    private final Map<String, Calendar> calendars = new HashMap<>();   // category -> calendar
    private final Map<Entry<?>, Task> tasksByEntry = new HashMap<>();
    private final Set<Entry<?>> pendingMoves = new LinkedHashSet<>();
    private boolean updating;

    public TaskCalendar(Actions actions, Categories categories) {
        this.actions = actions;
        this.categories = categories;
        getStyleClass().add("task-calendar");

        // CalendarFX normally styles itself with its own stylesheet, which the app's skins
        // would override. Adding it here (after a reset sheet) keeps the calendar looking right.
        getStylesheets().addAll(
                TaskCalendar.class.getResource("/calendar-reset.css").toExternalForm(),
                CalendarView.class.getResource("calendar.css").toExternalForm());

        calendarView.getCalendarSources().setAll(source);
        calendarView.setShowAddCalendarButton(false);
        calendarView.setShowPrintButton(false);
        calendarView.setShowDeveloperConsole(false);
        calendarView.showMonthPage();

        // Tasks are made in GamePlan, not by clicking in the calendar, and are deleted from the list
        calendarView.setEntryFactory(param -> null);
        calendarView.setContextMenuCallback(param -> null);
        calendarView.setEntryContextMenuCallback(param -> null);
        calendarView.setEntryEditPolicy(param -> param.getEditOperation() != DateControl.EditOperation.DELETE);
        calendarView.setEntryDetailsCallback(param -> {
            Task task = tasksByEntry.get(param.getEntry());
            if (task != null) {
                actions.edit(task);
            }
            return true;
        });

        setCenter(calendarView);
    }

    // Shows these tasks, replacing whatever was shown before
    public void setTasks(List<Task> tasks) {
        updating = true;
        try {
            for (Calendar calendar : calendars.values()) {
                calendar.clear();
            }
            tasksByEntry.clear();

            Set<String> used = new LinkedHashSet<>();
            for (Task task : tasks) {
                String category = task.hasCategory() ? task.getCategory() : NO_CATEGORY;
                used.add(category);
                Entry<String> entry = entryFor(task);
                calendarFor(category, task.getCategory()).addEntry(entry);
                tasksByEntry.put(entry, task);
            }

            // Drop calendars for categories no task uses any more
            calendars.entrySet().removeIf(e -> {
                if (!used.contains(e.getKey())) {
                    source.getCalendars().remove(e.getValue());
                    return true;
                }
                return false;
            });
        } finally {
            updating = false;
        }
    }

    private Calendar calendarFor(String name, String category) {
        return calendars.computeIfAbsent(name, n -> {
            Calendar calendar = new Calendar(n);
            calendar.setStyle(Calendar.Style.getStyle(categories.styleOf(category) - 1));
            source.getCalendars().add(calendar);
            return calendar;
        });
    }

    private Entry<String> entryFor(Task task) {
        String title = task.getName();
        if (task.getPlannedDate() != null && !task.getPlannedDate().equals(task.getDueDate())) {
            title += " (due " + Formats.day(task.getDueDate(), LocalDate.now()) + ")";
        }
        Entry<String> entry = new Entry<>(title);
        LocalDate day = task.getScheduledDate();
        if (task.hasTime()) {
            LocalTime end = task.getEndTime() != null ? task.getEndTime()
                    : task.getStartTime().isBefore(LocalTime.of(23, 0)) ? task.getStartTime().plusHours(1)
                    : LocalTime.of(23, 59);
            entry.setInterval(new Interval(day, task.getStartTime(), day, end));
        } else {
            entry.setInterval(day);
            entry.setFullDay(true);
        }
        entry.setLocation(task.getDescription());

        // A drag changes the interval and sometimes the all-day flag; handle both once
        entry.intervalProperty().addListener((obs, old, now) -> moved(entry));
        entry.fullDayProperty().addListener((obs, old, now) -> moved(entry));
        return entry;
    }

    private void moved(Entry<?> entry) {
        if (updating || !pendingMoves.add(entry)) {
            return;
        }
        Platform.runLater(() -> {
            pendingMoves.remove(entry);
            Task task = tasksByEntry.get(entry);
            if (task == null) {
                return;
            }
            Interval interval = entry.getInterval();
            LocalDate day = interval.getStartDate();
            if (entry.isFullDay()) {
                actions.reschedule(task, day, null, null);
            } else {
                LocalTime end = interval.getEndDate().equals(day) ? interval.getEndTime() : LocalTime.of(23, 59);
                actions.reschedule(task, day, interval.getStartTime(), end);
            }
        });
    }
}
