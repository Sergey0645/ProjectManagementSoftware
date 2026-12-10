// Отримує з бази даних облікові дані користувачів, хеші паролів та інформацію про активні облікові записи.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.security.AuthenticatedUser;
import com.projectmanagement.security.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class AuthRepository {

    public record LoginData(
            AuthenticatedUser user,
            String passwordHash
    ) {
    }

    public Optional<LoginData> findByEmail(String email)
            throws SQLException {

        String sql = """
                SELECT id, full_name, email, role, password_hash
                FROM users
                WHERE email = ?
                  AND is_active = TRUE
                  AND password_hash IS NOT NULL
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return Optional.empty();
                }

                AuthenticatedUser user = mapUser(result);

                return Optional.of(
                        new LoginData(
                                user,
                                result.getString("password_hash")
                        )
                );
            }
        }
    }

    public Optional<AuthenticatedUser> findActiveById(int id)
            throws SQLException {

        String sql = """
                SELECT id, full_name, email, role
                FROM users
                WHERE id = ?
                  AND is_active = TRUE
                  AND password_hash IS NOT NULL
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapUser(result));
            }
        }
    }

    private AuthenticatedUser mapUser(ResultSet result)
            throws SQLException {

        return new AuthenticatedUser(
                result.getInt("id"),
                result.getString("full_name"),
                result.getString("email"),
                UserRole.valueOf(result.getString("role"))
        );
    }
}