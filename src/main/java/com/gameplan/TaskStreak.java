package com.gameplan;

import java.time.LocalDate;

// Two kinds of streak:
//  - the per-day multiplier: each task finished today adds 0.1x EXP to the next one, up to 1.5x
//  - the daily streak: how many days in a row at least one task was finished
public class TaskStreak {
    private static final double MaxMultiplier = 1.5;

    // Everything the streak remembers; saved to disk and used to undo a completion exactly
    public record State(int tasksToday, LocalDate countDate, int dayStreak,
                        LocalDate lastActiveDay, int bestStreak) {
        public static final State EMPTY = new State(0, null, 0, null, 0);
    }

    private State state = State.EMPTY;

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state == null ? State.EMPTY : state;
    }

    // Records a completed task and returns its EXP with today's multiplier applied
    public int completeTask(int points, LocalDate today) {
        double multiplier = getNextMultiplier(today);

        int dayStreak;
        if (today.equals(state.lastActiveDay())) {
            dayStreak = state.dayStreak();                 // already counted today
        } else if (today.minusDays(1).equals(state.lastActiveDay())) {
            dayStreak = state.dayStreak() + 1;             // kept the streak going
        } else {
            dayStreak = 1;                                 // first day, or the streak was broken
        }

        state = new State(getTasksCompletedToday(today) + 1, today, dayStreak, today,
                Math.max(state.bestStreak(), dayStreak));
        return (int) Math.round(points * multiplier);
    }

    public int getTasksCompletedToday(LocalDate today) {
        return today.equals(state.countDate()) ? state.tasksToday() : 0;
    }

    public double getNextMultiplier(LocalDate today) {
        double multiplier = 1.0 + getTasksCompletedToday(today) * 0.1; //increases multiplier by .1x each task
        return Math.min(multiplier, MaxMultiplier); //stops adding more xp if max reached
    }

    // Days in a row with a finished task. Still counts if nothing's done yet today,
    // as long as something was done yesterday.
    public int getDayStreak(LocalDate today) {
        LocalDate last = state.lastActiveDay();
        if (last == null || last.isBefore(today.minusDays(1))) {
            return 0;
        }
        return state.dayStreak();
    }

    public int getBestStreak() {
        return state.bestStreak();
    }
}
