package com.gameplan;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

public class MainWindow extends Application {

    // Finishing a task before the day it's due earns this much extra (of its base EXP)
    private static final double EARLY_BONUS = 0.25;
    private static final String ALL_CATEGORIES = "All categories";
    private static final DateTimeFormatter HEADER_DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d");

    // Something Undo can take back. Completing remembers enough to reverse the EXP and streak exactly.
    private sealed interface UndoStep permits Completed, Deleted {}
    private record Completed(Task task, int index, CompletedTask record, int xp,
                             TaskStreak.State streakBefore, Task nextOccurrence) implements UndoStep {}
    private record Deleted(Task task, int index) implements UndoStep {}

    private final Deque<UndoStep> undoStack = new ArrayDeque<>();

    private AppData data = new AppData();
    private Stage stage;
    private LocalDate today = LocalDate.now();

    private TaskTree taskTree;
    private TaskCalendar taskCalendar;
    private SortLevelExp levelExp;
    private final AvatarView avatarView = new AvatarView(52);
    private final Toast toast = new Toast();
    private final Label dateLabel = new Label();
    private final Label streakLabel = new Label();
    private final Tooltip streakTooltip = new Tooltip();
    private final TextField searchField = new TextField();
    private final ComboBox<String> categoryFilter = new ComboBox<>();
    private final Button undoButton = iconButton("Undo (⌘Z)", "fa-undo");
    private final Label listPlaceholder = new Label();

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        loadData();

        // Style every window with the equipped skin (see SkinManager / style.css), and save it when it changes
        SkinManager.start();
        SkinManager.validate(data.exp.getLevel());
        SkinManager.setOnChange(this::save);

        levelExp = new SortLevelExp(data.exp);
        taskTree = new TaskTree(new TaskTree.Actions() {
            public void complete(Task task) { completeTask(task); }
            public void toggleSubtask(Task task, Subtask subtask) { toggleSubtask(task, subtask); }
            public void edit(Task task) { editTask(task); }
            public void delete(Task task) { deleteTask(task); }
        }, data.categories);
        taskTree.setPlaceholder(listPlaceholder);
        taskTree.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                taskTree.getSelectedTask().ifPresent(this::deleteTask);
            } else if (e.getCode() == KeyCode.ENTER) {
                taskTree.getSelectedTask().ifPresent(this::editTask);
            }
        });
        taskCalendar = new TaskCalendar(new TaskCalendar.Actions() {
            public void reschedule(Task task, LocalDate day, LocalTime start, LocalTime end) {
                rescheduleTask(task, day, start, end);
            }
            public void edit(Task task) { editTask(task); }
        }, data.categories);

        BorderPane main = new BorderPane();
        main.getStyleClass().add("gameplan-dashboard");
        main.setTop(new VBox(12, buildHeader(), buildToolbar()));

        Tab listTab = new Tab("Tasks", taskTree);
        listTab.setGraphic(new FontIcon("fa-list-ul"));
        Tab calendarTab = new Tab("Calendar", taskCalendar);
        calendarTab.setGraphic(new FontIcon("fa-calendar"));
        TabPane tabs = new TabPane(listTab, calendarTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        BorderPane.setMargin(tabs, new Insets(12, 0, 0, 0));
        main.setCenter(tabs);

        // Notices float over the bottom-right corner of the window
        StackPane root = new StackPane(main, toast);
        StackPane.setAlignment(toast, Pos.BOTTOM_RIGHT);

        Scene scene = new Scene(root, 1250, 780);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.Z, KeyCombination.SHORTCUT_DOWN), this::undo);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN), this::addTask);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN),
                () -> { tabs.getSelectionModel().select(listTab); searchField.requestFocus(); });

        // If the app is left open past midnight, move tasks into the right groups
        Timeline clock = new Timeline(new KeyFrame(Duration.minutes(1), e -> {
            if (!LocalDate.now().equals(today)) {
                refresh();
            }
        }));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();

        refresh();
        stage.setTitle("GamePlan");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(560);
        stage.show();
    }

    // ---- Layout ----

    private StackPane buildHeader() {
        Label title = new Label("Welcome to GamePlan!");
        title.getStyleClass().add("app-title");
        dateLabel.getStyleClass().add("muted-label");
        VBox titleBox = new VBox(2, title, dateLabel);
        titleBox.setAlignment(Pos.CENTER);
        titleBox.setMaxSize(VBox.USE_PREF_SIZE, VBox.USE_PREF_SIZE);

        streakLabel.getStyleClass().add("streak-label");
        streakLabel.setTooltip(streakTooltip);
        avatarView.setOnMouseClicked(e -> openShop());
        HBox left = new HBox(18, avatarView, levelExp, streakLabel);
        left.setAlignment(Pos.CENTER_LEFT);

        Button progressButton = iconButton("Progress", "fa-bar-chart");
        progressButton.setOnAction(e -> CompletedTasksWindow.open(stage, data));
        Button shopButton = iconButton("Shop", "fa-shopping-cart");
        shopButton.setOnAction(e -> openShop());
        HBox right = new HBox(10, progressButton, shopButton);
        right.setAlignment(Pos.CENTER_RIGHT);

        BorderPane sides = new BorderPane();
        sides.setLeft(left);
        sides.setRight(right);
        sides.setPickOnBounds(false);

        // Title stacked over the sides, so it's centered on the whole window
        StackPane header = new StackPane(sides, titleBox);
        header.setPickOnBounds(false);
        return header;
    }

    private HBox buildToolbar() {
        TextField quickAdd = new TextField();
        quickAdd.setPromptText("Quick add: type a task and press Enter (try \"Read chapter 4 tomorrow\")");
        quickAdd.getStyleClass().add("quick-add");
        quickAdd.setOnAction(e -> {
            if (quickAddTask(quickAdd.getText())) {
                quickAdd.clear();
            }
        });
        HBox.setHgrow(quickAdd, Priority.ALWAYS);

        Button addButton = iconButton("Add Task (⌘N)", "fa-plus");
        addButton.getStyleClass().add("add-button"); // green, see style.css
        addButton.setOnAction(e -> addTask());
        Button editButton = iconButton("Edit Task", "fa-pencil");
        editButton.setOnAction(e -> withSelectedTask("edit", this::editTask));
        Button deleteButton = iconButton("Delete Task", "fa-trash");
        deleteButton.getStyleClass().add("delete-button"); // red, see style.css
        deleteButton.setOnAction(e -> withSelectedTask("delete", this::deleteTask));
        undoButton.setOnAction(e -> undo());

        searchField.setPromptText("Search tasks");
        searchField.setPrefWidth(200);
        searchField.textProperty().addListener((obs, old, text) -> refreshViews());
        Label searchIcon = new Label(null, new FontIcon("fa-search"));
        searchIcon.getStyleClass().add("muted-label");

        categoryFilter.setValue(ALL_CATEGORIES);
        categoryFilter.setPrefWidth(170);
        categoryFilter.valueProperty().addListener((obs, old, value) -> {
            if (value != null) refreshViews();
        });

        HBox toolbar = new HBox(10, quickAdd, addButton, editButton, deleteButton, undoButton,
                new Separator(javafx.geometry.Orientation.VERTICAL), searchIcon, searchField, categoryFilter);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        return toolbar;
    }

    // ---- Task actions ----

    private void addTask() {
        TaskForm.show(stage, null, categoryNames(), today).ifPresent(task -> {
            data.tasks.add(task);
            changed();
            taskTree.select(task);
        });
    }

    // Quick add: the text is the task name; a last word like "tomorrow" or "friday" sets the due date
    private boolean quickAddTask(String text) {
        String name = text.trim();
        if (name.isEmpty()) {
            return false;
        }
        LocalDate due = today;
        int space = name.lastIndexOf(' ');
        if (space > 0) {
            LocalDate parsed = parseDayWord(name.substring(space + 1));
            if (parsed != null) {
                due = parsed;
                name = name.substring(0, space).trim();
            }
        }
        Task task = new Task(name, due, com.gameplan.Priority.MEDIUM.getDefaultPoints());
        data.tasks.add(task);
        changed();
        taskTree.select(task);
        toast.show("fa-plus-circle", "Added \"" + name + "\"",
                "Due: " + Formats.day(due, today) + ". Double-click it to add details.");
        return true;
    }

    private LocalDate parseDayWord(String word) {
        String w = word.toLowerCase(Locale.ROOT);
        if (w.equals("today")) return today;
        if (w.equals("tomorrow") || w.equals("tmrw")) return today.plusDays(1);
        for (DayOfWeek day : DayOfWeek.values()) {
            String full = day.name().toLowerCase(Locale.ROOT);
            if (w.equals(full) || w.equals(full.substring(0, 3))) {
                return today.with(TemporalAdjusters.next(day));
            }
        }
        return null;
    }

    private void editTask(Task task) {
        TaskForm.show(stage, task, categoryNames(), today).ifPresent(updated -> {
            int index = data.tasks.indexOf(task);
            if (index >= 0) {
                data.tasks.set(index, updated);
                changed();
                taskTree.select(updated);
            }
        });
    }

    private void deleteTask(Task task) {
        int index = data.tasks.indexOf(task);
        if (index < 0) return;
        data.tasks.remove(index);
        undoStack.push(new Deleted(task, index));
        changed();
        toast.show("fa-trash", "Deleted \"" + task.getName() + "\"", "Press ⌘Z or Undo to bring it back.");
    }

    private void completeTask(Task task) {
        int index = data.tasks.indexOf(task);
        if (index < 0) return;
        int previousLevel = data.exp.getLevel();
        TaskStreak.State streakBefore = data.streak.getState();
        int streakDaysBefore = data.streak.getDayStreak(today);

        int base = task.getRemainingXp();                       // subtasks already paid part of it
        double multiplier = data.streak.getNextMultiplier(today);
        int xp = data.streak.completeTask(base, today);
        int earlyBonus = task.getDueDate().isAfter(today) ? (int) Math.round(base * EARLY_BONUS) : 0;
        xp += earlyBonus;
        data.exp.earnExp(xp);

        CompletedTask record = new CompletedTask(task, today, xp + task.getEarnedXp());
        data.completed.add(record);
        data.tasks.remove(index);
        Task next = null;
        if (task.isRepeating()) {
            next = task.nextOccurrence();
            data.tasks.add(next);
        }
        undoStack.push(new Completed(task, index, record, xp, streakBefore, next));
        changed();

        // One notice with everything, instead of a confirm box and two pop-ups
        StringBuilder details = new StringBuilder("+" + xp + " EXP");
        if (multiplier > 1.0) details.append(String.format(" · ×%.1f streak bonus", multiplier));
        if (earlyBonus > 0) details.append(" · +").append(earlyBonus).append(" for finishing early");
        int streakDays = data.streak.getDayStreak(today);
        if (streakDays > streakDaysBefore && streakDays > 1) {
            details.append("\n").append(streakDays).append("-day streak! Keep it going tomorrow.");
        }
        if (next != null) {
            details.append("\nNext one due: ").append(Formats.day(next.getDueDate(), today));
        }
        toast.show("fa-check-circle", "Completed \"" + task.getName() + "\"", details.toString());
        avatarView.bounce();
        checkLevelUp(previousLevel);
    }

    private void toggleSubtask(Task task, Subtask subtask) {
        int previousLevel = data.exp.getLevel();
        if (!subtask.isDone()) {
            int xp = Math.min(task.getSubtaskXp(), task.getRemainingXp());
            subtask.setDone(true);
            subtask.setAwardedXp(xp);
            task.setEarnedXp(task.getEarnedXp() + xp);
            data.exp.earnExp(xp);
            if (task.getSubtasksDone() == task.getSubtasks().size()) {
                toast.show("fa-check-square-o", "All steps done!",
                        "Tick \"" + task.getName() + "\" to finish it and collect the rest of its EXP.");
            }
        } else {
            data.exp.removeExp(subtask.getAwardedXp());
            task.setEarnedXp(task.getEarnedXp() - subtask.getAwardedXp());
            subtask.setDone(false);
            subtask.setAwardedXp(0);
            SkinManager.validate(data.exp.getLevel());
        }
        changed();
        checkLevelUp(previousLevel);
    }

    // Called when a task is dragged in the calendar
    private void rescheduleTask(Task task, LocalDate day, LocalTime start, LocalTime end) {
        if (!data.tasks.contains(task)) return;
        task.setPlannedDate(day.equals(task.getDueDate()) ? null : day);
        task.setTimes(start, end);
        changed();
        String when = Formats.day(day, today) + (start != null ? ", " + Formats.timeRange(start, end) : "");
        toast.show("fa-calendar-check-o", "Moved \"" + task.getName() + "\"",
                "Planned for " + when + (day.isAfter(task.getDueDate()) ? " (after its due date!)" : "."));
    }

    // Puts back the most recently completed or deleted task
    private void undo() {
        UndoStep step = undoStack.poll();
        if (step == null) return;
        switch (step) {
            case Completed c -> {
                data.completed.remove(c.record());
                data.exp.removeExp(c.xp());
                data.streak.setState(c.streakBefore());
                if (c.nextOccurrence() != null) {
                    data.tasks.remove(c.nextOccurrence());
                }
                data.tasks.add(Math.min(c.index(), data.tasks.size()), c.task());
                SkinManager.validate(data.exp.getLevel()); // the equipped skin may no longer be unlocked
                toast.show("fa-undo", "Undid completing \"" + c.task().getName() + "\"",
                        "-" + c.xp() + " EXP");
            }
            case Deleted d -> {
                data.tasks.add(Math.min(d.index(), data.tasks.size()), d.task());
                toast.show("fa-undo", "Restored \"" + d.task().getName() + "\"", null);
            }
        }
        changed();
        taskTree.select(step instanceof Completed c ? c.task() : ((Deleted) step).task());
    }

    private void checkLevelUp(int previousLevel) {
        int level = data.exp.getLevel();
        if (level <= previousLevel) return;
        StringBuilder message = new StringBuilder("You reached level " + level + ".");
        for (SkinManager.Skin skin : SkinManager.Skin.values()) {
            if (skin.getUnlockLevel() > previousLevel && skin.getUnlockLevel() <= level) {
                message.append("\nNew skin unlocked: ").append(skin).append(" (open the Shop)");
            }
        }
        int stage = Avatar.stageFor(level);
        if (stage > Avatar.stageFor(previousLevel)) {
            message.append("\nYour ").append(data.avatar).append(" evolved! New: ").append(data.avatar.getStagePart(stage));
        }
        for (Avatar avatar : Avatar.values()) {
            if (avatar.getUnlockLevel() > previousLevel && avatar.getUnlockLevel() <= level) {
                message.append("\nNew avatar unlocked: ").append(avatar).append(" (open the Shop)");
            }
        }
        toast.show("fa-trophy", "Level up!", message.toString(), true);
    }

    private void openShop() {
        ShopWindow.open(stage, data, avatar -> {
            data.avatar = avatar;
            changed();
        });
    }

    private void withSelectedTask(String verb, java.util.function.Consumer<Task> action) {
        taskTree.getSelectedTask().ifPresentOrElse(action, () ->
                toast.show("fa-info-circle", "Select a task first", "Click a task in the list to " + verb + " it."));
    }

    // ---- Refreshing and saving ----

    // After any change: redraw and save
    private void changed() {
        refresh();
        save();
    }

    private void refresh() {
        today = LocalDate.now();
        dateLabel.setText(today.format(HEADER_DATE));
        levelExp.updateDisplay();
        updateStreakLabel();
        updateAvatar();
        updateCategoryFilter();
        undoButton.setDisable(undoStack.isEmpty());
        refreshViews();
    }

    // Applies the search box and category filter to the list and the calendar
    private void refreshViews() {
        String search = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String category = categoryFilter.getValue();
        boolean allCategories = category == null || category.equals(ALL_CATEGORIES);
        List<Task> shown = data.tasks.stream()
                .filter(t -> allCategories || t.getCategory().equals(category))
                .filter(t -> search.isEmpty() || matches(t, search))
                .toList();

        listPlaceholder.setText(data.tasks.isEmpty()
                ? "No tasks yet. Type one in the Quick add box above and press Enter."
                : "No tasks match your search or filter.");
        taskTree.setTasks(shown, today);
        taskCalendar.setTasks(shown);
    }

    private static boolean matches(Task task, String search) {
        return task.getName().toLowerCase(Locale.ROOT).contains(search)
                || task.getDescription().toLowerCase(Locale.ROOT).contains(search)
                || task.getCategory().toLowerCase(Locale.ROOT).contains(search)
                || task.getSubtasks().stream().anyMatch(s -> s.getName().toLowerCase(Locale.ROOT).contains(search));
    }

    private void updateStreakLabel() {
        int days = data.streak.getDayStreak(today);
        boolean doneToday = data.streak.getTasksCompletedToday(today) > 0;
        streakLabel.setGraphic(new FontIcon("fa-fire"));
        streakLabel.setText(days == 0 ? "No streak yet" : days + "-day streak");
        streakLabel.getStyleClass().removeAll("streak-active", "streak-at-risk");
        if (days > 0) {
            streakLabel.getStyleClass().add(doneToday ? "streak-active" : "streak-at-risk");
        }
        streakTooltip.setText((days > 0 && !doneToday
                ? "Finish a task today to keep your streak going!\n"
                : "Finish at least one task every day to build a streak.\n")
                + "Best streak: " + data.streak.getBestStreak() + " days\n"
                + String.format("Next task today earns ×%.1f EXP", data.streak.getNextMultiplier(today)));
    }

    // Dozes off when there's a streak to lose and nothing's been finished today
    private void updateAvatar() {
        int level = data.exp.getLevel();
        if (!data.avatar.isUnlocked(level)) {
            data.avatar = Avatar.DEFAULT; // e.g. an undo dropped below its unlock level
        }
        boolean sleepy = data.streak.getDayStreak(today) > 0 && data.streak.getTasksCompletedToday(today) == 0;
        avatarView.show(data.avatar, level, sleepy);
    }

    private void updateCategoryFilter() {
        String selected = categoryFilter.getValue();
        List<String> items = new java.util.ArrayList<>();
        items.add(ALL_CATEGORIES);
        items.addAll(categoryNames());
        if (!items.equals(categoryFilter.getItems())) {
            categoryFilter.setItems(FXCollections.observableArrayList(items));
            categoryFilter.setValue(items.contains(selected) ? selected : ALL_CATEGORIES);
        }
    }

    // Categories used by any open task, A-Z
    private List<String> categoryNames() {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Task task : data.tasks) {
            if (task.hasCategory()) names.add(task.getCategory());
        }
        return List.copyOf(names);
    }

    private void loadData() {
        try {
            Storage.load(data);
        } catch (Exception e) {
            data = new AppData();
            String where;
            try {
                Path backup = Storage.backUpBrokenFile();
                where = "Your old file was kept here:\n" + backup;
            } catch (Exception moveFailed) {
                where = "The file is at:\n" + Storage.file();
            }
            Alert alert = new Alert(Alert.AlertType.WARNING,
                    "GamePlan couldn't read your saved tasks (" + e.getMessage() + "), so it's starting fresh.\n\n" + where);
            alert.setHeaderText("Saved data couldn't be loaded");
            alert.showAndWait();
        }
    }

    private void save() {
        try {
            Storage.save(data);
        } catch (Exception e) {
            toast.show("fa-exclamation-triangle", "Couldn't save your tasks", e.getMessage());
        }
    }

    // A button that shows only an icon; its text is kept for the hover tooltip and screen readers
    private static Button iconButton(String text, String iconCode) {
        Button button = new Button(text, new FontIcon(iconCode));
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setTooltip(new Tooltip(text));
        button.getStyleClass().add("icon-button");
        return button;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
