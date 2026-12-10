// Виконує операції отримання інформації та призначення керівників проєктів у базі даних.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

public class ProjectManagerRepository {

    public record Assignment(
            int projectId,
            String projectName,
            Integer managerId,
            String managerName
    ) {
    }

    private static final String SELECT = """
            SELECT p.id, p.name, p.manager_id,
                   u.full_name AS manager_name
            FROM projects p
            LEFT JOIN users u ON u.id = p.manager_id
            """;

    public List<Assignment> findAll()
            throws SQLException {

        List<Assignment> result = new ArrayList<>();

        try (Connection c =
                     DatabaseConnection.getConnection();

             PreparedStatement s =
                     c.prepareStatement(
                             SELECT + " ORDER BY p.id DESC"
                     );

             ResultSet r = s.executeQuery()) {

            while (r.next()) {
                result.add(map(r));
            }
        }

        return result;
    }

    public void assign(
            int projectId,
            Integer managerId
    ) throws SQLException {

        try (Connection c =
                     DatabaseConnection.getConnection()) {

            c.setAutoCommit(false);

            try {

                // Перевірка облікового запису керівника

                if (managerId != null) {

                    try (PreparedStatement s =
                                 c.prepareStatement("""
                            SELECT id FROM users
                            WHERE id = ?
                              AND role = 'PROJECT_MANAGER'
                              AND is_active = TRUE
                              AND password_hash IS NOT NULL
                            FOR UPDATE
                            """)) {

                        s.setInt(1, managerId);

                        try (ResultSet r = s.executeQuery()) {

                            if (!r.next()) {

                                throw new IllegalArgumentException(
                                        "Оберіть активного керівника з установленим паролем"
                                );
                            }
                        }
                    }
                }

                // Перевірка існування проєкту
                try (PreparedStatement s =
                             c.prepareStatement(
                                     """
                                     SELECT id FROM projects
                                     WHERE id = ?
                                     FOR UPDATE
                                     """
                             )) {

                    s.setInt(1, projectId);

                    try (ResultSet r = s.executeQuery()) {

                        if (!r.next()) {

                            throw new NoSuchElementException(
                                    "Проєкт не знайдено"
                            );
                        }
                    }
                }

                // Призначення керівника
                try (PreparedStatement s =
                             c.prepareStatement(
                                     """
                                     UPDATE projects
                                     SET manager_id = ?
                                     WHERE id = ?
                                     """
                             )) {

                    s.setObject(
                            1, managerId, Types.INTEGER
                    );

                    s.setInt(2, projectId);

                    s.executeUpdate();
                }

                c.commit();

            } catch (SQLException | RuntimeException e) {

                try {

                    c.rollback();

                } catch (SQLException error) {

                    e.addSuppressed(error);
                }

                throw e;
            }
        }
    }

    private Assignment map(ResultSet r)
            throws SQLException {

        return new Assignment(
                r.getInt("id"),
                r.getString("name"),
                r.getObject("manager_id", Integer.class),
                r.getString("manager_name")
        );
    }
}
