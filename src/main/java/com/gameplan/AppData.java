package com.gameplan;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

// Everything GamePlan remembers between launches (the equipped skin is kept in SkinManager)
public class AppData {
    public final ObservableList<Task> tasks = FXCollections.observableArrayList();
    public final ObservableList<CompletedTask> completed = FXCollections.observableArrayList();
    public final ExpSystem exp = new ExpSystem();
    public final TaskStreak streak = new TaskStreak();
    public final Categories categories = new Categories();
    public Avatar avatar = Avatar.DEFAULT;
}
