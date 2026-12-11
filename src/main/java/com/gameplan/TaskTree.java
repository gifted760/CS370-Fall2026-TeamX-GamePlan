package com.gameplan;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import javafx.beans.property.ReadOnlyObjectWrapper;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

// The task list, grouped by when things need doing: Overdue, Today, Next 7 Days, Later.
// A task with subtasks has an arrow that shows them underneath, each with its own checkbox.
// Clicking a column header sorts the tasks inside each group.
public class TaskTree extends TreeTableView<TaskTree.Row> {

    // What one line of the list shows
    public sealed interface Row permits GroupRow, TaskRow, SubtaskRow {}
    public record GroupRow(Group group, int count) implements Row {}
    public record TaskRow(Task task) implements Row {}
    public record SubtaskRow(Task task, Subtask subtask) implements Row {}

    public enum Group {
        OVERDUE("Overdue"),
        TODAY("Today"),
        WEEK("Next 7 Days"),
        LATER("Later");

        final String title;

        Group(String title) {
            this.title = title;
        }
    }

    // What the list asks the main window to do
    public interface Actions {
        void complete(Task task);
        void toggleSubtask(Task task, Subtask subtask);
        void edit(Task task);
        void delete(Task task);
    }

    // Default order inside a group: scheduled day, then time (untimed last), then priority
    private static final Comparator<Task> DEFAULT_ORDER = Comparator
            .comparing(Task::getScheduledDate)
            .thenComparing(Task::getStartTime, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Task::getPriority, Comparator.reverseOrder())
            .thenComparing(Task::getName, String.CASE_INSENSITIVE_ORDER);

    private final Actions actions;
    private final Categories categories;
    private LocalDate today = LocalDate.now();
    private final Set<String> expandedTasks = new HashSet<>();      // task ids showing their subtasks
    private final Set<Group> collapsedGroups = EnumSet.noneOf(Group.class);

    public TaskTree(Actions actions, Categories categories) {
        this.actions = actions;
        this.categories = categories;

        setShowRoot(false);
        setRoot(new TreeItem<>());
        setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        getStyleClass().add("task-tree");

        TreeTableColumn<Row, Row> doneColumn = column("", 44, 44, this::checkCell);
        doneColumn.setSortable(false);
        doneColumn.setReorderable(false);
        doneColumn.setResizable(false);

        TreeTableColumn<Row, Row> nameColumn = column("Task", 420, 5000, this::nameCell); // JavaFX's default max width; Double.MAX_VALUE breaks the resize policy
        nameColumn.setComparator(byTask(Comparator.comparing(Task::getName, String.CASE_INSENSITIVE_ORDER)));

        TreeTableColumn<Row, Row> scheduleColumn = column("Scheduled", 190, 260, this::scheduleCell);
        scheduleColumn.setComparator(byTask(Comparator.comparing(Task::getScheduledDate)
                .thenComparing(Task::getStartTime, Comparator.nullsLast(Comparator.<LocalTime>naturalOrder()))));

        TreeTableColumn<Row, Row> dueColumn = column("Due", 130, 170, this::dueCell);
        dueColumn.setComparator(byTask(Comparator.comparing(Task::getDueDate)));

        TreeTableColumn<Row, Row> priorityColumn = column("Priority", 100, 120, this::priorityCell);
        priorityColumn.setComparator(byTask(Comparator.comparing(Task::getPriority)));

        TreeTableColumn<Row, Row> pointsColumn = column("Points", 80, 100, this::pointsCell);
        pointsColumn.setComparator(byTask(Comparator.comparingInt(Task::getPoints)));

        getColumns().setAll(List.of(doneColumn, nameColumn, scheduleColumn, dueColumn, priorityColumn, pointsColumn));
        setTreeColumn(nameColumn); // the expand arrow goes next to the task name

        // Sort only the tasks inside each group; groups keep their order and subtasks theirs
        setSortPolicy(table -> {
            Comparator<TreeItem<Row>> comparator = getComparator();
            if (comparator != null) {
                for (TreeItem<Row> group : getRoot().getChildren()) {
                    FXCollections.sort(group.getChildren(), comparator);
                }
            }
            return true;
        });

        setRowFactory(table -> new TaskRowCell());
    }

    // Rebuilds the list from these tasks, keeping the selection and what's expanded
    public void setTasks(List<Task> tasks, LocalDate today) {
        this.today = today;
        String selectedId = getSelectedTask().map(Task::getId).orElse(null);

        Map<Group, List<Task>> grouped = new EnumMap<>(Group.class);
        for (Task task : tasks) {
            grouped.computeIfAbsent(groupOf(task, today), g -> new ArrayList<>()).add(task);
        }

        TreeItem<Row> root = new TreeItem<>();
        TreeItem<Row> toSelect = null;
        for (Group group : Group.values()) {
            List<Task> groupTasks = grouped.get(group);
            if (groupTasks == null) {
                continue;
            }
            groupTasks.sort(DEFAULT_ORDER);
            TreeItem<Row> groupItem = new TreeItem<>(new GroupRow(group, groupTasks.size()));
            groupItem.setExpanded(!collapsedGroups.contains(group));
            groupItem.expandedProperty().addListener((obs, was, open) -> {
                if (open) collapsedGroups.remove(group); else collapsedGroups.add(group);
            });

            for (Task task : groupTasks) {
                TreeItem<Row> taskItem = new TreeItem<>(new TaskRow(task));
                for (Subtask subtask : task.getSubtasks()) {
                    taskItem.getChildren().add(new TreeItem<>(new SubtaskRow(task, subtask)));
                }
                taskItem.setExpanded(expandedTasks.contains(task.getId()));
                taskItem.expandedProperty().addListener((obs, was, open) -> {
                    if (open) expandedTasks.add(task.getId()); else expandedTasks.remove(task.getId());
                });
                groupItem.getChildren().add(taskItem);
                if (task.getId().equals(selectedId)) {
                    toSelect = taskItem;
                }
            }
            root.getChildren().add(groupItem);
        }
        root.setExpanded(true);
        setRoot(root);
        sort();
        if (toSelect != null) {
            getSelectionModel().select(toSelect);
        }
    }

    public static Group groupOf(Task task, LocalDate today) {
        if (task.isOverdue(today)) return Group.OVERDUE;
        LocalDate day = task.getScheduledDate();
        if (!day.isAfter(today)) return Group.TODAY;
        if (!day.isAfter(today.plusDays(7))) return Group.WEEK;
        return Group.LATER;
    }

    // The selected task (for a selected subtask, the task it belongs to)
    public Optional<Task> getSelectedTask() {
        TreeItem<Row> item = getSelectionModel().getSelectedItem();
        return item == null ? Optional.empty() : Optional.ofNullable(taskOf(item.getValue()));
    }

    public void select(Task task) {
        for (TreeItem<Row> group : getRoot().getChildren()) {
            for (TreeItem<Row> item : group.getChildren()) {
                if (item.getValue() instanceof TaskRow row && row.task() == task) {
                    group.setExpanded(true);
                    getSelectionModel().select(item);
                    scrollTo(getRow(item));
                    return;
                }
            }
        }
    }

    private static Task taskOf(Row row) {
        return switch (row) {
            case TaskRow r -> r.task();
            case SubtaskRow r -> r.task();
            case GroupRow r -> null;
            case null -> null;
        };
    }

    // ---- Columns and cells ----

    private TreeTableColumn<Row, Row> column(String title, double prefWidth, double maxWidth,
                                             Function<TreeTableColumn<Row, Row>, TreeTableCell<Row, Row>> cells) {
        TreeTableColumn<Row, Row> column = new TreeTableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getValue()));
        column.setCellFactory(cells::apply);
        column.setPrefWidth(prefWidth);
        column.setMinWidth(Math.min(prefWidth, 44));
        column.setMaxWidth(maxWidth);
        return column;
    }

    // Compares task rows by a task comparator (other rows don't get sorted against each other)
    private static Comparator<Row> byTask(Comparator<Task> comparator) {
        return (a, b) -> {
            Task x = taskOf(a);
            Task y = taskOf(b);
            return x == null || y == null ? 0 : comparator.compare(x, y);
        };
    }

    // A cell that draws a Row with the given function (null = empty)
    private abstract static class RowCell extends TreeTableCell<Row, Row> {
        RowCell() {
            setAlignment(Pos.CENTER_LEFT); // line every column up with the task name
        }

        @Override
        protected void updateItem(Row row, boolean empty) {
            super.updateItem(row, empty);
            setText(null);
            setGraphic(empty || row == null ? null : render(row));
        }

        abstract javafx.scene.Node render(Row row);
    }

    // Checkbox: completes a task, or checks/unchecks a subtask
    private TreeTableCell<Row, Row> checkCell(TreeTableColumn<Row, Row> column) {
        return new RowCell() {
            private final CheckBox box = new CheckBox();

            {
                setAlignment(Pos.CENTER);
                box.setOnAction(e -> {
                    switch (getItem()) {
                        case TaskRow r -> {
                            box.setSelected(false); // the task leaves the list; the box is reused
                            actions.complete(r.task());
                        }
                        case SubtaskRow r -> actions.toggleSubtask(r.task(), r.subtask());
                        case null, default -> {}
                    }
                });
            }

            @Override
            javafx.scene.Node render(Row row) {
                return switch (row) {
                    case TaskRow r -> {
                        box.setSelected(false);
                        box.setTooltip(new javafx.scene.control.Tooltip("Complete task"));
                        yield box;
                    }
                    case SubtaskRow r -> {
                        box.setSelected(r.subtask().isDone());
                        box.setTooltip(null);
                        yield box;
                    }
                    case GroupRow r -> null;
                };
            }
        };
    }

    // Name, category, description, and little badges for repeating tasks and subtasks
    private TreeTableCell<Row, Row> nameCell(TreeTableColumn<Row, Row> column) {
        return new RowCell() {
            @Override
            javafx.scene.Node render(Row row) {
                return switch (row) {
                    case GroupRow r -> {
                        Label title = new Label(r.group().title);
                        title.getStyleClass().addAll("group-title", "group-" + r.group().name().toLowerCase());
                        Label count = new Label(String.valueOf(r.count()));
                        count.getStyleClass().add("group-count");
                        HBox box = new HBox(8, title, count);
                        box.setAlignment(Pos.CENTER_LEFT);
                        yield box;
                    }
                    case TaskRow r -> taskName(r.task(), column);
                    case SubtaskRow r -> {
                        Label name = new Label(r.subtask().getName());
                        name.getStyleClass().add("subtask-name");
                        if (r.subtask().isDone()) {
                            name.getStyleClass().add("subtask-done");
                        }
                        int xp = r.subtask().isDone() ? r.subtask().getAwardedXp() : r.task().getSubtaskXp();
                        Label reward = new Label("+" + xp + " EXP");
                        reward.getStyleClass().add("muted-label");
                        HBox box = new HBox(10, name, reward);
                        box.setAlignment(Pos.CENTER_LEFT);
                        yield box;
                    }
                };
            }
        };
    }

    private javafx.scene.Node taskName(Task task, TreeTableColumn<Row, Row> column) {
        Label name = new Label(task.getName());
        name.getStyleClass().add("task-name");
        HBox titleLine = new HBox(8, name);
        titleLine.setAlignment(Pos.CENTER_LEFT);

        if (task.hasCategory()) {
            Circle dot = new Circle(4, Color.web(categories.colorOf(task.getCategory())));
            Label category = new Label(task.getCategory(), dot);
            category.getStyleClass().add("category-tag");
            titleLine.getChildren().add(category);
        }
        if (task.isRepeating()) {
            Label repeat = new Label(null, new FontIcon("fa-repeat"));
            repeat.getStyleClass().add("badge");
            repeat.setTooltip(new javafx.scene.control.Tooltip(task.getRecurrence().toString()));
            titleLine.getChildren().add(repeat);
        }
        if (!task.getSubtasks().isEmpty()) {
            Label progress = new Label(task.getSubtasksDone() + "/" + task.getSubtasks().size(),
                    new FontIcon("fa-check-square-o"));
            progress.getStyleClass().add("badge");
            titleLine.getChildren().add(progress);
        }

        VBox box = new VBox(2, titleLine);
        box.setAlignment(Pos.CENTER_LEFT);
        if (task.hasDescription()) {
            // A Text node (not a wrapping Label) so the row is only as tall as the wrapped lines
            Text description = new Text(task.getDescription());
            description.getStyleClass().add("task-description");
            description.wrappingWidthProperty().bind(column.widthProperty().subtract(60));
            box.getChildren().add(description);
        }
        return box;
    }

    private TreeTableCell<Row, Row> scheduleCell(TreeTableColumn<Row, Row> column) {
        return new RowCell() {
            @Override
            javafx.scene.Node render(Row row) {
                if (!(row instanceof TaskRow r)) return null;
                String text = Formats.schedule(r.task(), today);
                if (text.isEmpty()) return null;
                Label label = new Label(text, new FontIcon(r.task().hasTime() ? "fa-clock-o" : "fa-calendar-o"));
                label.getStyleClass().add("schedule-label");
                return label;
            }
        };
    }

    private TreeTableCell<Row, Row> dueCell(TreeTableColumn<Row, Row> column) {
        return new RowCell() {
            @Override
            javafx.scene.Node render(Row row) {
                if (!(row instanceof TaskRow r)) return null;
                Task task = r.task();
                Label label = new Label(Formats.day(task.getDueDate(), today));
                if (task.isOverdue(today)) {
                    label.setGraphic(new FontIcon("fa-exclamation-circle"));
                    label.getStyleClass().add("overdue");
                } else if (task.getDueDate().equals(today)) {
                    label.getStyleClass().add("due-today");
                }
                return label;
            }
        };
    }

    private TreeTableCell<Row, Row> priorityCell(TreeTableColumn<Row, Row> column) {
        return new RowCell() {
            @Override
            javafx.scene.Node render(Row row) {
                if (!(row instanceof TaskRow r)) return null;
                Priority priority = r.task().getPriority();
                Label label = new Label(priority.toString(), new FontIcon("fa-flag"));
                label.getStyleClass().add("priority-" + priority.name().toLowerCase());
                return label;
            }
        };
    }

    private TreeTableCell<Row, Row> pointsCell(TreeTableColumn<Row, Row> column) {
        return new RowCell() {
            @Override
            javafx.scene.Node render(Row row) {
                if (!(row instanceof TaskRow r)) return null;
                return new Label(String.valueOf(r.task().getPoints()));
            }
        };
    }

    // ---- Rows: styling, double-click to edit, right-click menu ----

    private class TaskRowCell extends TreeTableRow<Row> {
        private final ContextMenu menu = new ContextMenu();

        TaskRowCell() {
            MenuItem complete = new MenuItem("Complete", new FontIcon("fa-check"));
            MenuItem edit = new MenuItem("Edit…", new FontIcon("fa-pencil"));
            MenuItem delete = new MenuItem("Delete", new FontIcon("fa-trash"));
            complete.setOnAction(e -> withTask(actions::complete));
            edit.setOnAction(e -> withTask(actions::edit));
            delete.setOnAction(e -> withTask(actions::delete));
            menu.getItems().addAll(complete, edit, new SeparatorMenuItem(), delete);

            setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                    withTask(actions::edit);
                }
            });
        }

        private void withTask(java.util.function.Consumer<Task> action) {
            Task task = getItem() == null ? null : taskOf(getItem());
            if (task != null) {
                action.accept(task);
            }
        }

        @Override
        protected void updateItem(Row row, boolean empty) {
            super.updateItem(row, empty);
            getStyleClass().removeAll("group-row", "task-row", "subtask-row");
            setContextMenu(null);
            if (!empty && row != null) {
                switch (row) {
                    case GroupRow r -> getStyleClass().add("group-row");
                    case TaskRow r -> {
                        getStyleClass().add("task-row");
                        setContextMenu(menu);
                    }
                    case SubtaskRow r -> getStyleClass().add("subtask-row");
                }
            }
        }
    }
}
