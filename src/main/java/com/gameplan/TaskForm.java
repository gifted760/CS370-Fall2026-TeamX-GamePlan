package com.gameplan;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Optional;

// The window for adding a new task or editing one. Only the name and due date are required.
public final class TaskForm {

    private TaskForm() {}

    // existing: the task to edit, or null to add a new one.
    // Returns the finished task (an edited copy keeps the same id), or empty if canceled.
    public static Optional<Task> show(Window owner, Task existing, Collection<String> categories,
                                      LocalDate defaultDueDate) {
        boolean editing = existing != null;
        Task start = editing ? existing.copy() : new Task("", defaultDueDate, com.gameplan.Priority.MEDIUM.getDefaultPoints());

        Stage window = new Stage();
        window.setTitle(editing ? "Edit Task" : "Add Task");
        window.initOwner(owner);
        window.initModality(Modality.WINDOW_MODAL);

        // ---- Fields ----
        TextField nameField = new TextField(start.getName());
        nameField.setPromptText("What needs doing?");

        TextArea descriptionField = new TextArea(start.getDescription());
        descriptionField.setPromptText("Optional: add any extra details");
        descriptionField.setPrefRowCount(2);
        descriptionField.setPrefColumnCount(20);
        descriptionField.setWrapText(true);

        ComboBox<String> categoryField = new ComboBox<>(FXCollections.observableArrayList(categories));
        categoryField.setEditable(true);
        categoryField.setPromptText("None (type to add one)");
        categoryField.setValue(start.hasCategory() ? start.getCategory() : null);
        categoryField.setMaxWidth(Double.MAX_VALUE);

        ComboBox<com.gameplan.Priority> priorityField =
                new ComboBox<>(FXCollections.observableArrayList(com.gameplan.Priority.values()));
        priorityField.setValue(start.getPriority());

        Spinner<Integer> pointsField = new Spinner<>(0, 1000, start.getPoints(), 5);
        pointsField.setEditable(true);
        pointsField.setPrefWidth(100);
        // Points follow the priority until you type your own number
        priorityField.valueProperty().addListener((obs, oldPriority, newPriority) -> {
            if (oldPriority != null && pointsField.getValue() == oldPriority.getDefaultPoints()) {
                pointsField.getValueFactory().setValue(newPriority.getDefaultPoints());
            }
        });
        HBox priorityRow = new HBox(10, priorityField, new Label("Points:"), pointsField);
        priorityRow.setAlignment(Pos.CENTER_LEFT);

        DatePicker dueField = new DatePicker(start.getDueDate());

        // Optional schedule: a day to work on it (if not the due date) and a time
        DatePicker plannedField = new DatePicker(start.getPlannedDate());
        plannedField.setPromptText("Same as due date");
        ComboBox<LocalTime> startTimeField = timePicker("Start time");
        ComboBox<LocalTime> endTimeField = timePicker("End time");
        startTimeField.setValue(start.getStartTime());
        endTimeField.setValue(start.getEndTime());
        // Picking a start time suggests an hour-long slot
        startTimeField.valueProperty().addListener((obs, old, time) -> {
            if (time != null && (endTimeField.getValue() == null || !endTimeField.getValue().isAfter(time))
                    && time.isBefore(LocalTime.of(23, 0))) {
                endTimeField.setValue(time.plusHours(1));
            }
        });
        Button clearSchedule = new Button("Clear");
        clearSchedule.getStyleClass().add("link-button");
        clearSchedule.setOnAction(e -> {
            plannedField.setValue(null);
            plannedField.getEditor().clear();
            startTimeField.setValue(null);
            endTimeField.setValue(null);
        });
        HBox timeRow = new HBox(8, startTimeField, new Label("to"), endTimeField, clearSchedule);
        timeRow.setAlignment(Pos.CENTER_LEFT);

        ComboBox<Recurrence> repeatField = new ComboBox<>(FXCollections.observableArrayList(Recurrence.values()));
        repeatField.setValue(start.getRecurrence());

        // Subtasks: a list you can add to and remove from (they're checked off in the main list)
        ObservableList<Subtask> subtasks = FXCollections.observableArrayList(start.getSubtasks());
        ListView<Subtask> subtaskList = new ListView<>(subtasks);
        subtaskList.setPrefHeight(110);
        subtaskList.setPlaceholder(new Label("No subtasks"));
        subtaskList.setCellFactory(list -> new ListCell<>() {
            private final Label label = new Label();
            private final Button remove = new Button(null, new FontIcon("fa-times"));
            private final Region spacer = new Region();
            private final HBox row = new HBox(8, label, spacer, remove);

            {
                HBox.setHgrow(spacer, Priority.ALWAYS);
                row.setAlignment(Pos.CENTER_LEFT);
                remove.getStyleClass().addAll("link-button", "subtask-remove");
                remove.setOnAction(e -> subtasks.remove(getItem()));
            }

            @Override
            protected void updateItem(Subtask subtask, boolean empty) {
                super.updateItem(subtask, empty);
                if (empty || subtask == null) {
                    setGraphic(null);
                } else {
                    label.setText((subtask.isDone() ? "✓ " : "") + subtask.getName());
                    setGraphic(row);
                }
            }
        });
        TextField newSubtaskField = new TextField();
        newSubtaskField.setPromptText("Add a step and press Enter");
        Runnable addSubtask = () -> {
            String text = newSubtaskField.getText().trim();
            if (!text.isEmpty()) {
                subtasks.add(new Subtask(text));
                newSubtaskField.clear();
            }
        };
        newSubtaskField.setOnAction(e -> addSubtask.run());
        Button addSubtaskButton = new Button(null, new FontIcon("fa-plus"));
        addSubtaskButton.getStyleClass().add("icon-button");
        addSubtaskButton.setOnAction(e -> addSubtask.run());
        HBox.setHgrow(newSubtaskField, Priority.ALWAYS);
        VBox subtaskBox = new VBox(6, subtaskList, new HBox(8, newSubtaskField, addSubtaskButton));

        // ---- Layout ----
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setFillWidth(true);
        grid.getColumnConstraints().addAll(labels, fields);

        int row = 0;
        grid.addRow(row++, new Label("Task:"), nameField);
        grid.addRow(row++, new Label("Description:"), descriptionField);
        grid.addRow(row++, new Label("Category:"), categoryField);
        grid.addRow(row++, new Label("Priority:"), priorityRow);
        grid.addRow(row++, new Label("Due date:"), dueField);
        grid.add(sectionLabel("Schedule (optional)"), 0, row++, 2, 1);
        grid.addRow(row++, new Label("Work on:"), plannedField);
        grid.addRow(row++, new Label("Time:"), timeRow);
        grid.addRow(row++, new Label("Repeats:"), repeatField);
        grid.add(sectionLabel("Subtasks (optional)"), 0, row++, 2, 1);
        grid.add(subtaskBox, 0, row, 2, 1);

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setWrapText(true);

        Button saveButton = new Button(editing ? "Save Changes" : "Add Task");
        saveButton.setDefaultButton(true);
        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("secondary-button");
        cancelButton.setCancelButton(true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(10, error, spacer, cancelButton, saveButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox layout = new VBox(16, grid, buttons);
        layout.setPadding(new Insets(20));
        layout.setPrefWidth(500);

        // ---- Saving ----
        Task[] result = new Task[1];
        cancelButton.setOnAction(e -> window.close());
        saveButton.setOnAction(e -> {
            commitEditors(dueField, plannedField, categoryField, pointsField);
            String name = nameField.getText().trim();
            LocalTime startTime = parseTime(startTimeField.getEditor().getText());
            LocalTime endTime = parseTime(endTimeField.getEditor().getText());
            boolean badTime = (startTime == null && !startTimeField.getEditor().getText().isBlank())
                    || (endTime == null && !endTimeField.getEditor().getText().isBlank());

            String problem = null;
            if (name.isEmpty()) {
                problem = "Please give the task a name.";
            } else if (dueField.getValue() == null) {
                problem = "Please pick a due date.";
            } else if (badTime) {
                problem = "Times look like 3:30 PM or 15:30.";
            } else if (startTime == null && endTime != null) {
                problem = "Pick a start time too, or clear the end time.";
            } else if (startTime != null && endTime != null && !endTime.isAfter(startTime)) {
                problem = "The end time needs to be after the start time.";
            }
            if (problem != null) {
                error.setText(problem);
                return;
            }

            Task task = editing ? existing.copy() : new Task(name, dueField.getValue(), 0);
            task.setName(name);
            task.setDescription(descriptionField.getText());
            task.setCategory(categoryField.getValue());
            task.setPriority(priorityField.getValue());
            task.setPoints(pointsField.getValue());
            task.setDueDate(dueField.getValue());
            LocalDate planned = plannedField.getValue();
            task.setPlannedDate(planned == null || planned.equals(task.getDueDate()) ? null : planned);
            task.setTimes(startTime, endTime);
            task.setRecurrence(repeatField.getValue());
            task.getSubtasks().clear();
            task.getSubtasks().addAll(subtasks);
            result[0] = task;
            window.close();
        });

        window.setScene(new Scene(layout));
        window.setResizable(false);
        nameField.requestFocus();
        window.showAndWait();
        return Optional.ofNullable(result[0]);
    }

    // A drop-down of times every 15 minutes, shown like "3:15 PM"; you can also type one
    private static ComboBox<LocalTime> timePicker(String prompt) {
        ObservableList<LocalTime> times = FXCollections.observableArrayList();
        for (LocalTime t = LocalTime.MIDNIGHT; ; t = t.plusMinutes(15)) {
            times.add(t);
            if (t.equals(LocalTime.of(23, 45))) break;
        }
        ComboBox<LocalTime> picker = new ComboBox<>(times);
        picker.setPromptText(prompt);
        picker.setEditable(true);
        picker.setPrefWidth(120);
        picker.setVisibleRowCount(8);
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalTime time) {
                return time == null ? "" : Formats.time(time);
            }

            @Override
            public LocalTime fromString(String text) {
                return parseTime(text);
            }
        });
        // Open the list near the working day, not at midnight
        picker.setOnShown(e -> {
            if (picker.getValue() == null && picker.getSkin() instanceof ComboBoxListViewSkin<?> skin
                    && skin.getPopupContent() instanceof ListView<?> list) {
                list.scrollTo(4 * 8); // 8:00 AM
            }
        });
        return picker;
    }

    // Accepts "3pm", "3:30 pm", "15:30", "9" (9 AM); returns null for blank or unreadable text
    static LocalTime parseTime(String text) {
        if (text == null) return null;
        String t = text.trim().toLowerCase().replace(" ", "").replace(".", "");
        if (t.isEmpty()) return null;
        boolean pm = t.endsWith("pm") || t.endsWith("p");
        boolean am = t.endsWith("am") || t.endsWith("a");
        t = t.replaceAll("[apm]+$", "");
        try {
            String[] parts = t.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            if (pm && hour < 12) hour += 12;
            if (am && hour == 12) hour = 0;
            return LocalTime.of(hour, minute);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // Typed-in values only count once committed; make sure they are before reading them
    private static void commitEditors(DatePicker due, DatePicker planned, ComboBox<String> category,
                                      Spinner<Integer> points) {
        commitDate(due);
        commitDate(planned);
        category.setValue(category.getEditor().getText().isBlank() ? null : category.getEditor().getText().trim());
        try {
            points.getValueFactory().setValue(Integer.parseInt(points.getEditor().getText().trim()));
        } catch (NumberFormatException e) {
            points.getEditor().setText(String.valueOf(points.getValue()));
        }
    }

    private static void commitDate(DatePicker picker) {
        String text = picker.getEditor().getText();
        if (text == null || text.isBlank()) {
            picker.setValue(null);
            return;
        }
        try {
            picker.setValue(picker.getConverter().fromString(text));
        } catch (RuntimeException e) {
            // leave the last good value
        }
    }

    private static Label sectionLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("form-section");
        GridPane.setMargin(label, new Insets(6, 0, 0, 0));
        return label;
    }
}
