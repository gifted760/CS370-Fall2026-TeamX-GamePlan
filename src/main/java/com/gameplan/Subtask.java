package com.gameplan;

// One step of a task. Checking it off gives part of the task's EXP right away.
public class Subtask {
    private String name;
    private boolean done;
    private int awardedXp; // EXP given when it was checked, taken back if it's unchecked

    public Subtask(String name) {
        this.name = name.trim();
    }

    public Subtask copy() {
        Subtask copy = new Subtask(name);
        copy.done = done;
        copy.awardedXp = awardedXp;
        return copy;
    }

    public String getName() { return name; }
    public boolean isDone() { return done; }
    public int getAwardedXp() { return awardedXp; }

    public void setName(String name) { this.name = name.trim(); }
    public void setDone(boolean done) { this.done = done; }
    public void setAwardedXp(int awardedXp) { this.awardedXp = awardedXp; }
}
