// Зберігає та отримує інформацію про файлові вкладення завдань і файли версій у базі даних.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.StoredFile;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FileRepository {

    private final ProjectScope scope;
    private final Integer developerId;

    public FileRepository() {
        this(null);
    }

    public FileRepository(Integer managerId) {
        this(managerId, null);
    }

    public FileRepository(
            Integer managerId,
            Integer developerId
    ) {

        if (developerId != null &&
                (developerId <= 0 || managerId != null)) {

            throw new IllegalArgumentException(
                    "Некоректна область доступу"
            );
        }

        scope = new ProjectScope(managerId);

        this.developerId = developerId;
    }

    public enum FileType {

        ATTACHMENT(
                "attachments",
                "task_id",
                "tasks"
        ),

        VERSION_FILE(
                "version_files",
                "version_id",
                "software_versions"
        );

        private final String table;
        private final String parentColumn;
        private final String parentTable;

        FileType(
                String table,
                String parentColumn,
                String parentTable
        ) {

            this.table = table;
            this.parentColumn = parentColumn;
            this.parentTable = parentTable;
        }
    }

    // Розмежування доступу
    private String accessFilter(FileType type) {

        if (developerId == null) {

            return scope.filter("p.project_id");
        }

        if (type != FileType.ATTACHMENT) {

            throw new IllegalArgumentException(
                    "Файли версій недоступні"
            );
        }

        return " AND p.assignee_id = ? "
                + "AND EXISTS (SELECT 1 FROM users u "
                + "WHERE u.id = p.assignee_id "
                + "AND u.role = 'DEVELOPER' "
                + "AND u.is_active = TRUE)";
    }

    private void bindAccess(
            PreparedStatement s,
            int index
    ) throws SQLException {

        if (developerId == null) {

            scope.bind(s, index);

        } else {

            s.setInt(index, developerId);
        }
    }

    // Перевірка належності файлу
    private String parentFilter(FileType type) {

        return " AND " + type.parentColumn
                + " IN (SELECT p.id FROM "
                + type.parentTable
                + " p WHERE 1 = 1"
                + accessFilter(type)
                + ")";
    }

    // Отримання списку файлів
    public List<StoredFile> findAll(FileType type)
            throws SQLException {

        String sql =
                "SELECT * FROM " + type.table
                        + " WHERE 1 = 1"
                        + parentFilter(type)
                        + " ORDER BY id DESC";

        List<StoredFile> files = new ArrayList<>();

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement s =
                     c.prepareStatement(sql)) {

            bindAccess(s, 1);

            try (ResultSet r = s.executeQuery()) {

                while (r.next()) {

                    files.add(mapFile(r, type));
                }
            }
        }

        return files;
    }

    // Отримання окремого файлу
    public StoredFile findById(
            FileType type,
            int id
    ) throws SQLException {

        String sql =
                "SELECT * FROM " + type.table
                        + " WHERE id = ?"
                        + parentFilter(type);

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement s =
                     c.prepareStatement(sql)) {

            s.setInt(1, id);

            bindAccess(s, 2);

            try (ResultSet r = s.executeQuery()) {

                return r.next()
                        ? mapFile(r, type)
                        : null;
            }
        }
    }

    // Перевірка доступності завдання або версії
    public boolean parentExists(
            FileType type,
            int parentId
    ) throws SQLException {

        String sql =
                "SELECT p.id FROM " + type.parentTable
                        + " p WHERE p.id = ?"
                        + accessFilter(type);

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement s =
                     c.prepareStatement(sql)) {

            s.setInt(1, parentId);

            bindAccess(s, 2);

            try (ResultSet r = s.executeQuery()) {

                return r.next();
            }
        }
    }

    // Збереження інформації про файл
    public int create(
            FileType type,
            int parentId,
            String fileName,
            String filePath,
            long fileSize
    ) throws SQLException {

        String sql =
                "INSERT INTO " + type.table
                        + " (" + type.parentColumn
                        + ", file_name, file_path, file_size)"
                        + " SELECT p.id, ?, ?, ? FROM "
                        + type.parentTable
                        + " p WHERE p.id = ?"
                        + accessFilter(type);

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement s =
                     c.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            c.setAutoCommit(false);

            try {

                s.setString(1, fileName);
                s.setString(2, filePath);
                s.setLong(3, fileSize);
                s.setInt(4, parentId);

                bindAccess(s, 5);

                if (s.executeUpdate() == 0) {

                    throw new IllegalArgumentException(
                            "Завдання або версія недоступні"
                    );
                }

                try (ResultSet r = s.getGeneratedKeys()) {

                    if (!r.next()) {

                        throw new SQLException(
                                "Не отримано ID файлу"
                        );
                    }

                    int id = r.getInt(1);

                    c.commit();

                    return id;
                }

            } catch (SQLException | RuntimeException e) {

                c.rollback();

                throw e;
            }
        }
    }

    // Видалення файлу
    public boolean delete(
            FileType type,
            int id
    ) throws SQLException {

        if (developerId != null) {
            return false;
        }

        String sql =
                "DELETE FROM " + type.table
                        + " WHERE id = ?"
                        + parentFilter(type);

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement s =
                     c.prepareStatement(sql)) {

            s.setInt(1, id);

            bindAccess(s, 2);

            return s.executeUpdate() > 0;
        }
    }

    // Перетворення запису БД на об'єкт
    private StoredFile mapFile(
            ResultSet r,
            FileType type
    ) throws SQLException {

        return new StoredFile(
                r.getInt("id"),
                r.getInt(type.parentColumn),
                r.getString("file_name"),
                r.getString("file_path"),
                r.getLong("file_size"),
                r.getString("uploaded_at")
        );
    }
}
