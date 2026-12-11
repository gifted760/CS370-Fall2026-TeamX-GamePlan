package com.gameplan;

// How important a task is. Each level suggests a default number of points.
public enum Priority {
    LOW("Low", 10),
    MEDIUM("Medium", 20),
    HIGH("High", 30);

    private final String label;
    private final int defaultPoints;

    Priority(String label, int defaultPoints) {
        this.label = label;
        this.defaultPoints = defaultPoints;
    }

    public int getDefaultPoints() {
        return defaultPoints;
    }

    @Override
    public String toString() {
        return label;
    }
}
