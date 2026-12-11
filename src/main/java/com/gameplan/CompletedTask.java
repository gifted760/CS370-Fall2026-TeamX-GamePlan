package com.gameplan;

import java.time.LocalDate;

// A finished task, the day it was finished and the EXP it earned (subtasks included)
public record CompletedTask(Task task, LocalDate completedOn, int xp) {
}
