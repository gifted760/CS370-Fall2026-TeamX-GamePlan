package com.gameplan;

import java.time.LocalDate;

public class TaskStreak {
    private static final double MaxMultiplier = 1.5;
    private int tasksCompletedToday = 0;
    private LocalDate lastCompletionDate;

    private void checkDate(LocalDate today){
        if (!today.equals(lastCompletionDate)){
            tasksCompletedToday = 0;
            lastCompletionDate = today;
        }
    }

    public int completeTask(int points, LocalDate today){
        checkDate(today);
        double multiplier = getNextMultiplier(today);
        tasksCompletedToday++;

        return (int) Math.round(points * multiplier);
    }

    public int getTasksCompletedToday(LocalDate today){
        checkDate(today);
        return tasksCompletedToday;
    }

    public double getNextMultiplier(LocalDate today){
        checkDate(today);

        double multiplier = 1.0 + tasksCompletedToday * 0.1; //increases multiplier by .1x each task
        if (multiplier > MaxMultiplier){
            multiplier = MaxMultiplier; //stops adding more xp if max reached
        }
        return multiplier;
    }

    public void undoTask(LocalDate completionDate, LocalDate today){
        checkDate(today);

        if (today.equals(completionDate)){
            if (tasksCompletedToday > 0){
                tasksCompletedToday--;
            }
        }
    }


}
