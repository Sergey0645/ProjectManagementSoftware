// Забезпечує зберігання версій програмного забезпечення та їхніх зв'язків із завданнями.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.SoftwareVersion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VersionRepository {

    private final ProjectScope scope;

    public VersionRepository() {
        this(null);
    }

    public VersionRepository(Integer managerId) {
        scope = new ProjectScope(managerId);
    }

    public record VersionTask(
            int id,
            int projectId,
            Integer versionId,
            String title,
            String status
    ) {}

    // Отримання версій
    public List<SoftwareVersion> findAll()
            throws SQLException {

        return find(null);
    }

    public SoftwareVersion findById(int id)
            throws SQLException {

        var rows = find(id);

        return rows.isEmpty()
                ? null
                : rows.getFirst();
    }

    private List<SoftwareVersion> find(Integer id)
            throws SQLException {

        String sql = """
                SELECT v.*, p.name AS project_name
                FROM software_versions v
                JOIN projects p ON p.id = v.project_id
                WHERE 1 = 1
                """
                + (id == null ? "" : " AND v.id = ?")
                + scope.filter("v.project_id")
                + " ORDER BY v.id DESC";

        List<SoftwareVersion> rows = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            int i = 1;

            if (id != null) {
                s.setInt(i++, id);
            }

            scope.bind(s, i);

            try (ResultSet r = s.executeQuery()) {

                while (r.next()) {
                    rows.add(mapVersion(r));
                }
            }
        }

        return rows;
    }

    // Створення версії
    public int create(SoftwareVersion v)
            throws SQLException {

        String sql = """
                INSERT INTO software_versions
                (version_number, description,
                 release_date, status, project_id)

                SELECT ?, ?, ?, ?, p.id
                FROM projects p
                WHERE p.id = ?
                """ + scope.filter("p.id");

        try (Connection c = DatabaseConnection.getConnection();

             PreparedStatement s = c.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            bindFields(s, v);

            s.setInt(5, v.projectId());

            scope.bind(s, 6);

            if (s.executeUpdate() == 0) {

                throw new IllegalArgumentException(
                        "Проєкт недоступний"
                );
            }

            try (ResultSet r = s.getGeneratedKeys()) {

                if (r.next()) {
                    return r.getInt(1);
                }
            }
        }

        throw new SQLException(
                "Не вдалося отримати ID версії"
        );
    }

    // Редагування версії
    public boolean update(SoftwareVersion v)
            throws SQLException {

        String sql = """
                UPDATE software_versions
                SET version_number = ?,
                    description = ?,
                    release_date = ?,
                    status = ?
                WHERE id = ? AND project_id = ?
                """ + scope.filter("project_id");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            bindFields(s, v);

            s.setInt(5, v.id());
            s.setInt(6, v.projectId());

            scope.bind(s, 7);

            return s.executeUpdate() > 0;
        }
    }

    // Видалення версії
    public boolean delete(int id)
            throws SQLException {

        String sql = """
                DELETE FROM software_versions
                WHERE id = ?
                AND NOT EXISTS (
                    SELECT 1 FROM tasks
                    WHERE version_id = ?
                )
                AND NOT EXISTS (
                    SELECT 1 FROM version_files
                    WHERE version_id = ?
                )
                """ + scope.filter("project_id");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, id);
            s.setInt(2, id);
            s.setInt(3, id);

            scope.bind(s, 4);

            return s.executeUpdate() > 0;
        }
    }

    // Перевірка доступності проєкту
    public boolean projectExists(int projectId)
            throws SQLException {

        String sql =
                "SELECT id FROM projects WHERE id = ?"
                        + scope.filter("id");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, projectId);

            scope.bind(s, 2);

            try (ResultSet r = s.executeQuery()) {

                return r.next();
            }
        }
    }

    // Перевірка унікальності номера версії
    public boolean versionExists(
            int projectId,
            String number,
            int excludedId
    ) throws SQLException {

        String sql = """
                SELECT id FROM software_versions
                WHERE project_id = ?
                  AND version_number = ?
                  AND id <> ?
                """ + scope.filter("project_id");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, projectId);
            s.setString(2, number);
            s.setInt(3, excludedId);

            scope.bind(s, 4);

            try (ResultSet r = s.executeQuery()) {

                return r.next();
            }
        }
    }

    // Отримання завдань доступних проєктів
    public List<VersionTask> findTasks()
            throws SQLException {

        String sql = """
                SELECT id, project_id, version_id,
                       title, status
                FROM tasks WHERE 1 = 1
                """
                + scope.filter("project_id")
                + " ORDER BY id DESC";

        List<VersionTask> rows = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            scope.bind(s, 1);

            try (ResultSet r = s.executeQuery()) {

                while (r.next()) {

                    rows.add(new VersionTask(
                            r.getInt("id"),
                            r.getInt("project_id"),
                            r.getObject(
                                    "version_id",
                                    Integer.class
                            ),
                            r.getString("title"),
                            r.getString("status")
                    ));
                }
            }
        }

        return rows;
    }

    // Прив'язування завдання до версії
    public boolean attachTask(
            int versionId,
            int taskId
    ) throws SQLException {

        String sql = """
                UPDATE tasks t
                JOIN software_versions v
                    ON v.project_id = t.project_id
                SET t.version_id = v.id
                WHERE v.id = ?
                  AND t.id = ?
                  AND t.version_id IS NULL
                """ + scope.filter("t.project_id");

        return changeLink(sql, versionId, taskId);
    }

    // Відв'язування завдання від версії
    public boolean detachTask(
            int versionId,
            int taskId
    ) throws SQLException {

        String sql = """
                UPDATE tasks t
                JOIN software_versions v
                    ON v.project_id = t.project_id
                SET t.version_id = NULL
                WHERE v.id = ?
                  AND t.id = ?
                  AND t.version_id = v.id
                """ + scope.filter("t.project_id");

        return changeLink(sql, versionId, taskId);
    }

    private boolean changeLink(
            String sql,
            int versionId,
            int taskId
    ) throws SQLException {

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, versionId);
            s.setInt(2, taskId);

            scope.bind(s, 3);

            return s.executeUpdate() > 0;
        }
    }

    private void bindFields(
            PreparedStatement s,
            SoftwareVersion v
    ) throws SQLException {

        s.setString(1, v.versionNumber());
        s.setString(2, v.description());

        if (v.releaseDate() == null ||
                v.releaseDate().isBlank()) {

            s.setNull(3, Types.DATE);

        } else {

            s.setDate(3, Date.valueOf(v.releaseDate()));
        }

        s.setString(4, v.status());
    }

    private SoftwareVersion mapVersion(ResultSet r)
            throws SQLException {

        return new SoftwareVersion(
                r.getInt("id"),
                r.getInt("project_id"),
                r.getString("version_number"),
                r.getString("description"),
                r.getString("release_date"),
                r.getString("status"),
                r.getString("project_name")
        );
    }
}
