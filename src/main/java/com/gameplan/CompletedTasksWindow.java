package com.gameplan;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;

// Your progress: this week's numbers, a chart of the last 7 days, and every finished task
public class CompletedTasksWindow extends BorderPane {

    private static final DateTimeFormatter CHART_DAY = DateTimeFormatter.ofPattern("EEE d");

    public static void open(Window owner, AppData data) {
        Stage stage = new Stage();
        stage.setTitle("GamePlan - Progress");
        stage.initOwner(owner);
        stage.setScene(new Scene(new CompletedTasksWindow(data), 760, 640));
        stage.show();
    }

    public CompletedTasksWindow(AppData data) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);
        getStyleClass().add("gameplan-dashboard");

        // ---- Summary tiles ----
        int weekTasks = 0;
        int weekXp = 0;
        for (CompletedTask c : data.completed) {
            if (!c.completedOn().isBefore(weekStart)) {
                weekTasks++;
                weekXp += c.xp();
            }
        }
        HBox tiles = new HBox(12,
                tile("fa-check-circle", String.valueOf(weekTasks), "tasks done in the last 7 days"),
                tile("fa-star", String.valueOf(weekXp), "EXP earned in the last 7 days"),
                tile("fa-fire", data.streak.getDayStreak(today) + " days",
                        "daily streak (best: " + data.streak.getBestStreak() + ")"),
                tile("fa-trophy", String.valueOf(data.completed.size()), "tasks done all time"));

        // ---- Last 7 days chart ----
        CategoryAxis days = new CategoryAxis();
        NumberAxis xpAxis = new NumberAxis();
        xpAxis.setLabel("EXP");
        xpAxis.setMinorTickVisible(false);
        BarChart<String, Number> chart = new BarChart<>(days, xpAxis);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setTitle("Last 7 days");
        chart.setPrefHeight(240);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (LocalDate day = weekStart; !day.isAfter(today); day = day.plusDays(1)) {
            int xp = 0;
            int count = 0;
            for (CompletedTask c : data.completed) {
                if (c.completedOn().equals(day)) {
                    xp += c.xp();
                    count++;
                }
            }
            XYChart.Data<String, Number> bar = new XYChart.Data<>(
                    day.equals(today) ? "Today" : day.format(CHART_DAY), xp);
            series.getData().add(bar);
            String tip = count + (count == 1 ? " task, " : " tasks, ") + xp + " EXP";
            bar.nodeProperty().addListener((obs, old, node) -> {
                if (node != null) Tooltip.install(node, new Tooltip(tip));
            });
        }
        chart.getData().add(series);

        // ---- All completed tasks, newest first ----
        SortedList<CompletedTask> newestFirst = new SortedList<>(data.completed,
                Comparator.comparing(CompletedTask::completedOn).reversed());
        TableView<CompletedTask> table = new TableView<>(newestFirst);
        table.setPlaceholder(new Label("Finished tasks will show up here."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        TableColumn<CompletedTask, String> nameColumn = new TableColumn<>("Task");
        nameColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().task().getName()));
        nameColumn.setPrefWidth(300);
        TableColumn<CompletedTask, String> categoryColumn = new TableColumn<>("Category");
        categoryColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().task().getCategory()));
        TableColumn<CompletedTask, String> doneColumn = new TableColumn<>("Completed");
        doneColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(Formats.day(c.getValue().completedOn(), today)));
        TableColumn<CompletedTask, Integer> xpColumn = new TableColumn<>("EXP");
        xpColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().xp()));
        xpColumn.setMaxWidth(90);
        table.getColumns().setAll(java.util.List.of(nameColumn, categoryColumn, doneColumn, xpColumn));

        Label tableTitle = new Label("Completed tasks");
        tableTitle.getStyleClass().add("section-title");
        VBox content = new VBox(14, tiles, chart, tableTitle, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        content.setPadding(new Insets(4));
        setCenter(content);
    }

    private static VBox tile(String icon, String value, String caption) {
        Label valueLabel = new Label(value, new FontIcon(icon));
        valueLabel.getStyleClass().add("stat-value");
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("stat-caption");
        captionLabel.setWrapText(true);
        VBox tile = new VBox(4, valueLabel, captionLabel);
        tile.getStyleClass().add("stat-tile");
        tile.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(tile, Priority.ALWAYS);
        tile.setMaxWidth(Double.MAX_VALUE);
        tile.setPrefWidth(170);
        return tile;
    }
}
