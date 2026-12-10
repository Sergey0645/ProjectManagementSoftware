// Зберігає та повертає три спільні об'єкти статусів завдань без їх повторного створення (патерн Flyweight).
package com.projectmanagement.flyweight;

import java.util.List;
import java.util.Map;

// Flyweight Factory
public final class TaskStatusFactory {

    private static final TaskStatus TODO =
            new TaskStatus(
                    "TODO",
                    "До виконання"
            );

    private static final TaskStatus IN_PROGRESS =
            new TaskStatus(
                    "IN_PROGRESS",
                    "У процесі"
            );

    private static final TaskStatus DONE =
            new TaskStatus(
                    "DONE",
                    "Виконано"
            );

    // Сховище спільних об'єктів
    private static final Map<String, TaskStatus> CACHE =
            Map.of(
                    TODO.code(), TODO,
                    IN_PROGRESS.code(), IN_PROGRESS,
                    DONE.code(), DONE
            );

    // Порядок відображення статусів
    private static final List<TaskStatus> ORDERED =
            List.of(
                    TODO,
                    IN_PROGRESS,
                    DONE
            );

    private TaskStatusFactory() {
    }

    // Отримання наявного об'єкта статусу
    public static TaskStatus find(String code) {

        return code == null
                ? null
                : CACHE.get(code);
    }

    // Отримання всіх спільних статусів
    public static List<TaskStatus> all() {

        return ORDERED;
    }
}