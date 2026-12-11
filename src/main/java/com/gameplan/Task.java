package com.gameplan;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// A single task. Only the name, due date and points are required; everything else is optional.
//
// Dates: the due date is when the task must be done. The planned date is the day you mean to
// work on it, if that's different. Start/end times are optional and apply to the planned date
// (or to the due date when no planned date is set).
public class Task {
    private final String id;          // stable id, used for saving and to match calendar entries
    private String name;
    private String description = "";
    private LocalDate dueDate;
    private LocalDate plannedDate;    // optional
    private LocalTime startTime;      // optional
    private LocalTime endTime;        // optional, only used with a start time
    private Priority priority = Priority.MEDIUM;
    private String category = "";     // "" = no category
    private Recurrence recurrence = Recurrence.NONE;
    private int points;
    private int earnedXp;             // EXP already given out for checked-off subtasks
    private final List<Subtask> subtasks = new ArrayList<>();

    public Task(String name, LocalDate dueDate, int points) {
        this(UUID.randomUUID().toString(), name, dueDate, points);
    }

    public Task(String id, String name, LocalDate dueDate, int points) {
        this.id = id;
        this.name = name;
        this.dueDate = dueDate;
        this.points = points;
    }

    // A full copy with the same id (subtasks are copied too)
    public Task copy() {
        Task copy = new Task(id, name, dueDate, points);
        copy.copyDetailsFrom(this);
        copy.earnedXp = earnedXp;
        for (Subtask subtask : subtasks) {
            copy.subtasks.add(subtask.copy());
        }
        return copy;
    }

    // The next task in a repeating series: dates move forward, subtasks start unchecked
    public Task nextOccurrence() {
        LocalDate nextDue = recurrence.next(dueDate);
        Task next = new Task(name, nextDue, points);
        next.copyDetailsFrom(this);
        if (plannedDate != null) {
            // Keep the same gap between the planned day and the due date
            next.plannedDate = nextDue.plusDays(ChronoUnit.DAYS.between(dueDate, plannedDate));
        }
        for (Subtask subtask : subtasks) {
            next.subtasks.add(new Subtask(subtask.getName()));
        }
        return next;
    }

    private void copyDetailsFrom(Task other) {
        description = other.description;
        plannedDate = other.plannedDate;
        startTime = other.startTime;
        endTime = other.endTime;
        priority = other.priority;
        category = other.category;
        recurrence = other.recurrence;
    }

    // The day the task shows up on: the planned date if there is one, otherwise the due date
    public LocalDate getScheduledDate() {
        return plannedDate != null ? plannedDate : dueDate;
    }

    public boolean isOverdue(LocalDate today) {
        return dueDate.isBefore(today);
    }

    public boolean hasTime() {
        return startTime != null;
    }

    public boolean isRepeating() {
        return recurrence != Recurrence.NONE;
    }

    public boolean hasDescription() {
        return !description.isEmpty();
    }

    public boolean hasCategory() {
        return !category.isEmpty();
    }

    public long getSubtasksDone() {
        return subtasks.stream().filter(Subtask::isDone).count();
    }

    // EXP one subtask is worth: the task's points are split between its subtasks and the task itself
    public int getSubtaskXp() {
        return subtasks.isEmpty() ? 0 : points / (subtasks.size() + 1);
    }

    // EXP left to earn by completing the task, before streak and early bonuses
    public int getRemainingXp() {
        return Math.max(0, points - earnedXp);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getPlannedDate() { return plannedDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public Priority getPriority() { return priority; }
    public String getCategory() { return category; }
    public Recurrence getRecurrence() { return recurrence; }
    public int getPoints() { return points; }
    public int getEarnedXp() { return earnedXp; }
    public List<Subtask> getSubtasks() { return subtasks; }

    public void setName(String name) { this.name = name.trim(); }
    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public void setPlannedDate(LocalDate plannedDate) { this.plannedDate = plannedDate; }
    public void setTimes(LocalTime start, LocalTime end) {
        startTime = start;
        endTime = start == null ? null : end;
    }
    public void setPriority(Priority priority) { this.priority = priority; }
    public void setCategory(String category) { this.category = category == null ? "" : category.trim(); }
    public void setRecurrence(Recurrence recurrence) { this.recurrence = recurrence; }
    public void setPoints(int points) { this.points = points; }
    public void setEarnedXp(int earnedXp) { this.earnedXp = Math.max(0, earnedXp); }

    @Override
    public String toString() {
        return name + " | Due: " + dueDate + " | Points: " + points;
    }
}
