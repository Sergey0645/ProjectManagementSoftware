// Отримує призначені розробнику завдання та дозволяє змінювати статуси лише його власних завдань.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.Task;
import com.projectmanagement.flyweight.TaskStatusFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DeveloperTaskRepository {

    // Отримання власних завдань розробника
    public List<Task> findAll(int userId)
            throws SQLException {

        String sql = """
                SELECT t.id, t.project_id, t.title,
                       t.description, t.priority, t.status,
                       t.assignee_id, t.due_date,
                       p.name AS project_name,
                       u.full_name AS assignee_name
                FROM tasks t
                JOIN projects p ON p.id = t.project_id
                JOIN users u ON u.id = t.assignee_id
                WHERE t.assignee_id = ?
                  AND u.role = 'DEVELOPER'
                  AND u.is_active = TRUE
                ORDER BY t.id DESC
                """;

        List<Task> result = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, userId);

            try (ResultSet r = s.executeQuery()) {

                while (r.next()) {

                    result.add(new Task(
                            r.getInt("id"),
                            r.getInt("project_id"),
                            r.getString("title"),
                            r.getString("description"),
                            r.getString("priority"),
                            r.getString("status"),
                            r.getObject("assignee_id", Integer.class),
                            r.getString("due_date"),
                            r.getString("project_name"),
                            r.getString("assignee_name")
                    ));
                }
            }
        }

        return result;
    }

    // Зміна статусу власного завдання
    public boolean updateStatus(
            int userId,
            int taskId,
            String status
    ) throws SQLException {

        if (TaskStatusFactory.find(status) == null) {

            throw new IllegalArgumentException(
                    "Некоректний статус завдання"
            );
        }

        String sql = """
                UPDATE tasks t
                JOIN users u ON u.id = t.assignee_id
                SET t.status = ?
                WHERE t.id = ?
                  AND t.assignee_id = ?
                  AND u.role = 'DEVELOPER'
                  AND u.is_active = TRUE
                """;

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setString(1, status);
            s.setInt(2, taskId);
            s.setInt(3, userId);

            return s.executeUpdate() > 0;
        }
    }
}
