// Виконує SQL-операції зі спринтами, ітераціями, прив'язуванням завдань та оновленням їхніх статусів.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.Iteration;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class IterationRepository {

    private final ProjectScope scope;

    public IterationRepository() {
        this(null);
    }

    public IterationRepository(Integer managerId) {
        scope = new ProjectScope(managerId);
    }

    public record TaskItem(
            int id,
            Integer iterationId,
            String title,
            String priority,
            String status
    ) {}

    // Отримання методології проєкту
    public String findMethodology(int projectId)
            throws SQLException {

        String sql =
                "SELECT methodology FROM projects WHERE id = ?"
                        + scope.filter("id");

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            ps.setInt(1, projectId);

            scope.bind(ps, 2);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next()
                        ? rs.getString("methodology")
                        : null;
            }
        }
    }

    // Отримання ітерацій проєкту
    public List<Iteration> findByProject(int projectId)
            throws SQLException {

        String sql =
                "SELECT * FROM iterations WHERE project_id = ?"

                        + scope.filter("project_id")

                        + " ORDER BY start_date IS NULL, start_date, id";

        return findIterations(sql, projectId);
    }

    // Отримання окремої ітерації
    public Iteration findById(int id)
            throws SQLException {

        String sql =
                "SELECT * FROM iterations WHERE id = ?"

                        + scope.filter("project_id");

        List<Iteration> rows = findIterations(sql, id);

        return rows.isEmpty()
                ? null
                : rows.getFirst();
    }

    private List<Iteration> findIterations(
            String sql,
            int id
    ) throws SQLException {

        List<Iteration> rows = new ArrayList<>();

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            ps.setInt(1, id);

            scope.bind(ps, 2);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    rows.add(mapIteration(rs));
                }
            }
        }

        return rows;
    }

    // Створення ітерації
    public int create(Iteration iteration)
            throws SQLException {

        String sql = """
                INSERT INTO iterations
                (project_id, name, description, phase,
                 start_date, end_date, status)

                SELECT p.id, ?, ?, ?, ?, ?, ?
                FROM projects p
                WHERE p.id = ?
                """ + scope.filter("p.id");

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            bindFields(ps, iteration);

            ps.setInt(7, iteration.projectId());

            scope.bind(ps, 8);

            if (ps.executeUpdate() == 0) {

                throw new IllegalArgumentException(
                        "Проєкт недоступний"
                );
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {

                if (keys.next()) {
                    return keys.getInt(1);
                }

                throw new SQLException(
                        "Не отримано ID ітерації"
                );
            }
        }
    }

    // Редагування ітерації
    public boolean update(Iteration iteration)
            throws SQLException {

        String sql = """
                UPDATE iterations
                SET name = ?,
                    description = ?,
                    phase = ?,
                    start_date = ?,
                    end_date = ?,
                    status = ?
                WHERE id = ? AND project_id = ?
                """ + scope.filter("project_id");

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            bindFields(ps, iteration);

            ps.setInt(7, iteration.id());
            ps.setInt(8, iteration.projectId());

            scope.bind(ps, 9);

            return ps.executeUpdate() > 0;
        }
    }

    // Видалення ітерації
    public boolean delete(int id)
            throws SQLException {

        String sql = """
                DELETE FROM iterations
                WHERE id = ?
                AND NOT EXISTS (
                    SELECT 1 FROM tasks
                    WHERE iteration_id = ?
                )
                """ + scope.filter("project_id");

        return changeLink(sql, id, id);
    }

    // Отримання завдань проєкту
    public List<TaskItem> findTasks(int projectId)
            throws SQLException {

        String sql = """
                SELECT id, iteration_id, title,
                       priority, status
                FROM tasks
                WHERE project_id = ?
                """
                + scope.filter("project_id")
                + " ORDER BY id";

        List<TaskItem> rows = new ArrayList<>();

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            ps.setInt(1, projectId);

            scope.bind(ps, 2);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    rows.add(new TaskItem(
                            rs.getInt("id"),
                            rs.getObject(
                                    "iteration_id",
                                    Integer.class
                            ),
                            rs.getString("title"),
                            rs.getString("priority"),
                            rs.getString("status")
                    ));
                }
            }
        }

        return rows;
    }

    // Прив'язування завдання до ітерації
    public boolean attachTask(
            int iterationId,
            int taskId
    ) throws SQLException {

        String sql = """
                UPDATE tasks t
                JOIN iterations i
                    ON i.project_id = t.project_id
                SET t.iteration_id = i.id
                WHERE i.id = ?
                  AND t.id = ?
                  AND (
                      t.iteration_id IS NULL
                      OR t.iteration_id = i.id
                  )
                """ + scope.filter("t.project_id");

        return changeLink(sql, iterationId, taskId);
    }

    // Відв'язування завдання
    public boolean detachTask(
            int iterationId,
            int taskId
    ) throws SQLException {

        String sql = """
                UPDATE tasks t
                JOIN iterations i
                    ON i.project_id = t.project_id
                SET t.iteration_id = NULL
                WHERE i.id = ?
                  AND t.id = ?
                  AND t.iteration_id = i.id
                """ + scope.filter("t.project_id");

        return changeLink(sql, iterationId, taskId);
    }

    private boolean changeLink(
            String sql,
            int firstId,
            int secondId
    ) throws SQLException {

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            ps.setInt(1, firstId);
            ps.setInt(2, secondId);

            scope.bind(ps, 3);

            return ps.executeUpdate() > 0;
        }
    }

    // Зміна статусу завдання Kanban
    public boolean updateTaskStatus(
            int projectId,
            int taskId,
            String status
    ) throws SQLException {

        String sql =
                "UPDATE tasks SET status = ? " +
                        "WHERE id = ? AND project_id = ?"

                        + scope.filter("project_id");

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, taskId);
            ps.setInt(3, projectId);

            scope.bind(ps, 4);

            return ps.executeUpdate() > 0;
        }
    }

    private void bindFields(
            PreparedStatement ps,
            Iteration i
    ) throws SQLException {

        ps.setString(1, i.name());
        ps.setString(2, i.description());
        ps.setString(3, i.phase());
        ps.setString(4, i.startDate());
        ps.setString(5, i.endDate());
        ps.setString(6, i.status());
    }

    // Перетворення запису БД на об'єкт
    private Iteration mapIteration(ResultSet rs)
            throws SQLException {

        return new Iteration(
                rs.getInt("id"),
                rs.getInt("project_id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("phase"),
                rs.getString("start_date"),
                rs.getString("end_date"),
                rs.getString("status")
        );
    }
}
