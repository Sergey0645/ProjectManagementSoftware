// Забезпечує зберігання вимог проєктів та встановлення або видалення їхніх зв'язків із завданнями.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.Requirement;

import java.sql.*;
import java.util.*;

public class RequirementRepository {

    private final ProjectScope scope;

    public RequirementRepository() {
        this(null);
    }

    public RequirementRepository(Integer managerId) {
        scope = new ProjectScope(managerId);
    }

    // Отримання вимог
    public List<Requirement> findAll()
            throws SQLException {

        return find(null);
    }

    public Requirement findById(int id)
            throws SQLException {

        List<Requirement> rows = find(id);

        return rows.isEmpty()
                ? null
                : rows.getFirst();
    }

    private List<Requirement> find(Integer id)
            throws SQLException {

        String sql = """
                SELECT r.id, r.project_id, r.title,
                       r.description, r.priority, r.status,
                       p.name AS project_name,
                       t.id AS task_id
                FROM requirements r
                JOIN projects p ON p.id = r.project_id
                LEFT JOIN tasks t ON t.requirement_id = r.id
                                  AND t.project_id = r.project_id
                WHERE 1 = 1
                """
                + (id == null ? "" : " AND r.id = ?")
                + scope.filter("r.project_id")
                + " ORDER BY r.id DESC, t.id";

        Map<Integer, Requirement> rows =
                new LinkedHashMap<>();

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            int i = 1;

            if (id != null) {
                ps.setInt(i++, id);
            }

            scope.bind(ps, i);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    int key = rs.getInt("id");

                    Requirement r = rows.get(key);

                    if (r == null) {

                        r = new Requirement(
                                key,
                                rs.getInt("project_id"),
                                rs.getString("title"),
                                rs.getString("description"),
                                rs.getString("priority"),
                                rs.getString("status"),
                                rs.getString("project_name"),
                                new ArrayList<>()
                        );

                        rows.put(key, r);
                    }

                    Integer taskId = rs.getObject(
                            "task_id", Integer.class
                    );

                    if (taskId != null) {
                        r.taskIds().add(taskId);
                    }
                }
            }
        }

        return new ArrayList<>(rows.values());
    }

    // Створення вимоги
    public Requirement create(Requirement r)
            throws SQLException {

        String sql = """
                INSERT INTO requirements
                (project_id, title, description, priority, status)
                SELECT p.id, ?, ?, ?, ?
                FROM projects p
                WHERE p.id = ?
                """ + scope.filter("p.id");

        int id;

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            bindFields(ps, r);

            ps.setInt(5, r.projectId());

            scope.bind(ps, 6);

            if (ps.executeUpdate() == 0) {

                throw new IllegalArgumentException(
                        "Проєкт недоступний"
                );
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {

                if (!keys.next()) {

                    throw new SQLException(
                            "Не отримано ID вимоги"
                    );
                }

                id = keys.getInt(1);
            }
        }

        return findById(id);
    }

    // Редагування вимоги
    public boolean update(Requirement r)
            throws SQLException {

        String sql = """
                UPDATE requirements
                SET title = ?,
                    description = ?,
                    priority = ?,
                    status = ?
                WHERE id = ? AND project_id = ?
                """ + scope.filter("project_id");

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            bindFields(ps, r);

            ps.setInt(5, r.id());
            ps.setInt(6, r.projectId());

            scope.bind(ps, 7);

            return ps.executeUpdate() > 0;
        }
    }

    // Видалення вимоги
    public boolean delete(int id)
            throws SQLException {

        String sql = """
                DELETE FROM requirements
                WHERE id = ?
                AND NOT EXISTS (
                    SELECT 1 FROM tasks
                    WHERE requirement_id = ?
                )
                """ + scope.filter("project_id");

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.setInt(2, id);

            scope.bind(ps, 3);

            return ps.executeUpdate() > 0;
        }
    }

    // Прив'язування завдання до вимоги
    public boolean linkTask(
            int requirementId,
            int taskId
    ) throws SQLException {

        String sql = """
                UPDATE tasks t
                JOIN requirements r
                    ON r.project_id = t.project_id
                SET t.requirement_id = r.id
                WHERE r.id = ?
                  AND t.id = ?
                  AND t.requirement_id IS NULL
                """ + scope.filter("t.project_id");

        return changeLink(sql, requirementId, taskId);
    }

    // Відв'язування завдання
    public boolean unlinkTask(
            int requirementId,
            int taskId
    ) throws SQLException {

        String sql = """
                UPDATE tasks t
                JOIN requirements r
                    ON r.project_id = t.project_id
                SET t.requirement_id = NULL
                WHERE r.id = ?
                  AND t.id = ?
                  AND t.requirement_id = r.id
                """ + scope.filter("t.project_id");

        return changeLink(sql, requirementId, taskId);
    }

    private boolean changeLink(
            String sql,
            int requirementId,
            int taskId
    ) throws SQLException {

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement ps =
                     c.prepareStatement(sql)) {

            ps.setInt(1, requirementId);
            ps.setInt(2, taskId);

            scope.bind(ps, 3);

            return ps.executeUpdate() > 0;
        }
    }

    private void bindFields(
            PreparedStatement ps,
            Requirement r
    ) throws SQLException {

        ps.setString(1, r.title());
        ps.setString(2, r.description());
        ps.setString(3, r.priority());
        ps.setString(4, r.status());
    }
}
