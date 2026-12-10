// Модель завдання проєкту: назва, опис, пріоритет, статус, виконавець та термін виконання. Використовує Flyweight.
package com.projectmanagement.model;

import com.projectmanagement.flyweight.TaskStatus;
import com.projectmanagement.flyweight.TaskStatusFactory;

public record Task(
        int id,
        int projectId,
        String title,
        String description,
        String priority,
        String status,
        Integer assigneeId,
        String dueDate,
        String projectName,
        String assigneeName
) {

    // Повторне використання спільного коду статусу
    public Task {

        TaskStatus shared =
                TaskStatusFactory.find(status);

        if (shared != null) {

            status = shared.code();
        }
    }

    // Отримання спільного об'єкта статусу
    public TaskStatus statusInfo() {

        return TaskStatusFactory.find(status);
    }
}