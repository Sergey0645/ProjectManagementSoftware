// Виконує операції із завданнями в базі даних та перевіряє існування проєкту і належність виконавця до команди.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.Task;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TaskRepository {

    private final Integer managerId;

    public TaskRepository() {
        this.managerId = null;
    }

    public TaskRepository(int managerId) {

        if (managerId <= 0) {
            throw new IllegalArgumentException(
                    "Некоректний ID керівника"
            );
        }

        this.managerId = managerId;
    }

    private static final String SELECT_TASKS = """
            SELECT t.id, t.project_id, t.title,
                   t.description, t.priority, t.status,
                   t.assignee_id, t.due_date,
                   p.name AS project_name,
                   u.full_name AS assignee_name
            FROM tasks t
            JOIN projects p ON p.id = t.project_id
            LEFT JOIN users u ON u.id = t.assignee_id
            """;

    private static final String ELIGIBLE_ASSIGNEE = """
            AND (? IS NULL OR EXISTS (
                SELECT 1 FROM team_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.team_id = p.team_id AND u.id = ?
                  AND u.role = 'DEVELOPER'
                  AND u.is_active = TRUE
                  AND u.password_hash IS NOT NULL
            ))
            """;

    // Отримання завдань
    public List<Task> findAll() throws SQLException {

        String sql = SELECT_TASKS
                + (managerId == null
                ? ""
                : " WHERE p.manager_id = ?")
                + " ORDER BY t.id DESC";

        List<Task> tasks = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            if (managerId != null) {
                s.setInt(1, managerId);
            }

            try (ResultSet r = s.executeQuery()) {

                while (r.next()) {
                    tasks.add(mapTask(r));
                }
            }
        }

        return tasks;
    }

    public Task findById(int id) throws SQLException {

        String sql = SELECT_TASKS + " WHERE t.id = ?"
                + (managerId == null
                ? ""
                : " AND p.manager_id = ?");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, id);

            if (managerId != null) {
                s.setInt(2, managerId);
            }

            try (ResultSet r = s.executeQuery()) {

                return r.next() ? mapTask(r) : null;
            }
        }
    }

    // Створення завдання
    public Task create(Task task) throws SQLException {

        String sql = """
                INSERT INTO tasks
                (title, description, priority, status,
                 assignee_id, due_date, project_id)
                """ + (managerId == null

                ? "VALUES (?, ?, ?, ?, ?, ?, ?)"

                : """
                SELECT ?, ?, ?, ?, ?, ?, p.id
                FROM projects p
                WHERE p.id = ? AND p.manager_id = ?
                """ + ELIGIBLE_ASSIGNEE);

        int id;

        try (Connection c = DatabaseConnection.getConnection();

             PreparedStatement s = c.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            setParameters(s, task);

            s.setInt(7, task.projectId());

            if (managerId != null) {

                s.setInt(8, managerId);

                s.setObject(
                        9, task.assigneeId(), Types.INTEGER
                );

                s.setObject(
                        10, task.assigneeId(), Types.INTEGER
                );
            }

            if (s.executeUpdate() == 0) {

                throw new IllegalArgumentException(
                        "Проєкт або виконавець недоступний"
                );
            }

            try (ResultSet r = s.getGeneratedKeys()) {

                if (!r.next()) {

                    throw new SQLException(
                            "Не вдалося отримати ID завдання"
                    );
                }

                id = r.getInt(1);
            }
        }

        return findById(id);
    }

    // Редагування завдання
    public boolean update(Task task) throws SQLException {

        String sql = (managerId == null

                ? "UPDATE tasks t "

                : "UPDATE tasks t JOIN projects p "
                + "ON p.id = t.project_id ")

                + """
                SET t.title = ?,
                    t.description = ?,
                    t.priority = ?,
                    t.status = ?,
                    t.assignee_id = ?,
                    t.due_date = ?
                WHERE t.id = ? AND t.project_id = ?
                """

                + (managerId == null
                ? ""
                : " AND p.manager_id = ? "
                + ELIGIBLE_ASSIGNEE);

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            setParameters(s, task);

            s.setInt(7, task.id());
            s.setInt(8, task.projectId());

            if (managerId != null) {

                s.setInt(9, managerId);

                s.setObject(
                        10, task.assigneeId(), Types.INTEGER
                );

                s.setObject(
                        11, task.assigneeId(), Types.INTEGER
                );
            }

            return s.executeUpdate() > 0;
        }
    }

    // Видалення завдання
    public boolean delete(int id) throws SQLException {

        String sql = managerId == null

                ? "DELETE FROM tasks WHERE id = ?"

                : """
                DELETE t FROM tasks t
                JOIN projects p ON p.id = t.project_id
                WHERE t.id = ? AND p.manager_id = ?
                """;

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, id);

            if (managerId != null) {
                s.setInt(2, managerId);
            }

            return s.executeUpdate() > 0;
        }
    }

    // Перевірка доступності проєкту
    public boolean projectExists(int projectId)
            throws SQLException {

        String sql = "SELECT id FROM projects WHERE id = ?"
                + (managerId == null
                ? ""
                : " AND manager_id = ?");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, projectId);

            if (managerId != null) {
                s.setInt(2, managerId);
            }

            try (ResultSet r = s.executeQuery()) {

                return r.next();
            }
        }
    }

    // Перевірка належності виконавця до команди
    public boolean isProjectMember(int projectId, int userId)
            throws SQLException {

        String sql = """
                SELECT tm.user_id FROM projects p
                JOIN team_members tm ON tm.team_id = p.team_id
                JOIN users u ON u.id = tm.user_id
                WHERE p.id = ? AND tm.user_id = ?
                """

                + (managerId == null ? "" : """
                AND p.manager_id = ?
                AND u.role = 'DEVELOPER'
                AND u.is_active = TRUE
                AND u.password_hash IS NOT NULL
                """);

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, projectId);
            s.setInt(2, userId);

            if (managerId != null) {
                s.setInt(3, managerId);
            }

            try (ResultSet r = s.executeQuery()) {

                return r.next();
            }
        }
    }

    private void setParameters(
            PreparedStatement s,
            Task task
    ) throws SQLException {

        s.setString(1, task.title());
        s.setString(2, task.description());
        s.setString(3, task.priority());
        s.setString(4, task.status());

        s.setObject(
                5, task.assigneeId(), Types.INTEGER
        );

        s.setDate(
                6,
                task.dueDate() == null
                        ? null
                        : Date.valueOf(task.dueDate())
        );
    }

    private Task mapTask(ResultSet r)
            throws SQLException {

        return new Task(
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
        );
    }
}
