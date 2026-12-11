package com.gameplan;

import java.time.LocalDate;

// A single task: its name, due date, points, and optional description
public class Task {
    private final String name;
    private final LocalDate dueDate;
    private final int points;
    private final String description; // optional, empty if none given

    public Task(String taskName, LocalDate taskDate, int taskPoints) {
        this(taskName, taskDate, taskPoints, "");
    }

    public Task(String taskName, LocalDate taskDate, int taskPoints, String taskDescription) {
        name = taskName;
        dueDate = taskDate;
        points = taskPoints;
        description = taskDescription == null ? "" : taskDescription.trim();
    }

    public String getName() {
        return name;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public int getPoints() {
        return points;
    }

    public String getDescription() {
        return description;
    }

    public boolean hasDescription() {
        return !description.isEmpty();
    }

    @Override
    public String toString() {
        return name + " | Due: " + dueDate + " | Points: " + points;
    }
}
