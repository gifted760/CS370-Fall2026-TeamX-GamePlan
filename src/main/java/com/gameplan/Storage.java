package com.gameplan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Saves and loads GamePlan's data as a JSON file:
//   macOS:  ~/Library/Application Support/GamePlan/gameplan.json
//   others: ~/.gameplan/gameplan.json
// Start the app with -Dgameplan.data=/some/file.json to use a different file.
public final class Storage {

    private static final int VERSION = 1;

    private Storage() {}

    public static Path file() {
        String override = System.getProperty("gameplan.data");
        if (override != null && !override.isBlank()) {
            return Path.of(override);
        }
        Path home = Path.of(System.getProperty("user.home"));
        if (System.getProperty("os.name", "").toLowerCase().contains("mac")) {
            return home.resolve("Library/Application Support/GamePlan/gameplan.json");
        }
        return home.resolve(".gameplan/gameplan.json");
    }

    // Reads the save file into data. A missing file just means a fresh start.
    // Throws if the file exists but can't be read, so the caller can keep a copy of it.
    public static void load(AppData data) throws IOException {
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        Map<String, Object> root = map(Json.parse(Files.readString(file, StandardCharsets.UTF_8)));

        data.categories.putAll(castMap(map(root.get("categories"))));
        data.exp.setTotalExp(num(root.get("totalExp"), 0));
        data.streak.setState(readStreak(map(root.get("streak"))));
        for (Object item : list(root.get("tasks"))) {
            data.tasks.add(readTask(map(item)));
        }
        for (Object item : list(root.get("completed"))) {
            Map<String, Object> c = map(item);
            data.completed.add(new CompletedTask(readTask(map(c.get("task"))),
                    date(c.get("completedOn")), (int) num(c.get("xp"), 0)));
        }
        data.avatar = enumValue(Avatar.class, root.get("avatar"), Avatar.DEFAULT);
        String skin = str(root.get("skin"));
        for (SkinManager.Skin s : SkinManager.Skin.values()) {
            if (s.name().equals(skin)) {
                SkinManager.setSkin(s);
            }
        }
    }

    // Writes to a temporary file first, so a crash mid-save can't leave a half-written file
    public static void save(AppData data) throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("version", VERSION);
        root.put("totalExp", data.exp.getTotalExp());
        root.put("skin", SkinManager.getSkin().name());
        root.put("avatar", data.avatar.name());
        root.put("streak", writeStreak(data.streak.getState()));
        root.put("categories", new LinkedHashMap<>(data.categories.asMap()));
        List<Object> tasks = new ArrayList<>();
        for (Task task : data.tasks) {
            tasks.add(writeTask(task));
        }
        root.put("tasks", tasks);
        List<Object> completed = new ArrayList<>();
        for (CompletedTask c : data.completed) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("completedOn", c.completedOn().toString());
            m.put("xp", c.xp());
            m.put("task", writeTask(c.task()));
            completed.add(m);
        }
        root.put("completed", completed);

        Path file = file();
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, Json.write(root), StandardCharsets.UTF_8);
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    // Moves an unreadable save file aside so it isn't overwritten; returns where it went
    public static Path backUpBrokenFile() throws IOException {
        Path file = file();
        Path backup = file.resolveSibling(file.getFileName() + ".broken-" + System.currentTimeMillis());
        Files.move(file, backup);
        return backup;
    }

    // ---- Tasks ----

    private static Map<String, Object> writeTask(Task task) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", task.getId());
        m.put("name", task.getName());
        m.put("description", task.getDescription());
        m.put("dueDate", task.getDueDate().toString());
        m.put("plannedDate", text(task.getPlannedDate()));
        m.put("startTime", text(task.getStartTime()));
        m.put("endTime", text(task.getEndTime()));
        m.put("priority", task.getPriority().name());
        m.put("category", task.getCategory());
        m.put("recurrence", task.getRecurrence().name());
        m.put("points", task.getPoints());
        m.put("earnedXp", task.getEarnedXp());
        List<Object> subtasks = new ArrayList<>();
        for (Subtask subtask : task.getSubtasks()) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("name", subtask.getName());
            s.put("done", subtask.isDone());
            s.put("awardedXp", subtask.getAwardedXp());
            subtasks.add(s);
        }
        m.put("subtasks", subtasks);
        return m;
    }

    private static Task readTask(Map<String, Object> m) {
        String id = str(m.get("id"));
        String name = str(m.get("name")) == null ? "Untitled task" : str(m.get("name"));
        LocalDate due = date(m.get("dueDate")) == null ? LocalDate.now() : date(m.get("dueDate"));
        int points = (int) num(m.get("points"), 0);
        Task task = id == null
                ? new Task(name, due, points)
                : new Task(id, name, due, points);
        task.setDescription(str(m.get("description")));
        task.setPlannedDate(date(m.get("plannedDate")));
        task.setTimes(time(m.get("startTime")), time(m.get("endTime")));
        task.setPriority(enumValue(Priority.class, m.get("priority"), Priority.MEDIUM));
        task.setCategory(str(m.get("category")));
        task.setRecurrence(enumValue(Recurrence.class, m.get("recurrence"), Recurrence.NONE));
        task.setEarnedXp((int) num(m.get("earnedXp"), 0));
        for (Object item : list(m.get("subtasks"))) {
            Map<String, Object> s = map(item);
            Subtask subtask = new Subtask(String.valueOf(str(s.get("name"))));
            subtask.setDone(Boolean.TRUE.equals(s.get("done")));
            subtask.setAwardedXp((int) num(s.get("awardedXp"), 0));
            task.getSubtasks().add(subtask);
        }
        return task;
    }

    // ---- Streak ----

    private static Map<String, Object> writeStreak(TaskStreak.State s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tasksToday", s.tasksToday());
        m.put("countDate", text(s.countDate()));
        m.put("dayStreak", s.dayStreak());
        m.put("lastActiveDay", text(s.lastActiveDay()));
        m.put("bestStreak", s.bestStreak());
        return m;
    }

    private static TaskStreak.State readStreak(Map<String, Object> m) {
        return new TaskStreak.State((int) num(m.get("tasksToday"), 0), date(m.get("countDate")),
                (int) num(m.get("dayStreak"), 0), date(m.get("lastActiveDay")),
                (int) num(m.get("bestStreak"), 0));
    }

    // ---- Small helpers for reading loosely-typed JSON ----

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return value instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static List<?> list(Object value) {
        return value instanceof List<?> l ? l : List.of();
    }

    private static Map<String, Integer> castMap(Map<String, Object> m) {
        Map<String, Integer> out = new LinkedHashMap<>();
        m.forEach((k, v) -> out.put(k, (int) num(v, 0)));
        return out;
    }

    private static String str(Object value) {
        return value instanceof String s ? s : null;
    }

    private static long num(Object value, long fallback) {
        return value instanceof Number n ? n.longValue() : fallback;
    }

    private static LocalDate date(Object value) {
        return value instanceof String s && !s.isEmpty() ? LocalDate.parse(s) : null;
    }

    private static LocalTime time(Object value) {
        return value instanceof String s && !s.isEmpty() ? LocalTime.parse(s) : null;
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, Object value, E fallback) {
        try {
            return value instanceof String s ? Enum.valueOf(type, s) : fallback;
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
