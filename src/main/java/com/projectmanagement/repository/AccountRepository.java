// Виконує SQL-запити для перегляду, створення та оновлення облікових записів користувачів.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.UserAccount;
import com.projectmanagement.security.UserRole;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

public class AccountRepository {

    private static final String SELECT_USERS = """
            SELECT id, full_name, email, role, is_active,
                   password_hash IS NOT NULL AS has_password
            FROM users
            """;

    public List<UserAccount> findAll() throws SQLException {

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(
                     SELECT_USERS + " ORDER BY full_name, id");
             ResultSet r = s.executeQuery()) {

            List<UserAccount> users = new ArrayList<>();

            while (r.next()) users.add(map(r));

            return users;
        }
    }

    public UserAccount create(
            String name,
            String email,
            String hash,
            UserRole role
    ) throws SQLException {

        String sql = """
                INSERT INTO users
                (full_name, email, password_hash, role, is_active)
                VALUES (?, ?, ?, ?, TRUE)
                """;

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            s.setString(1, name);
            s.setString(2, email);
            s.setString(3, hash);
            s.setString(4, role.name());

            s.executeUpdate();

            try (ResultSet r = s.getGeneratedKeys()) {

                if (!r.next()) {
                    throw new SQLException("Не отримано ID");
                }

                return new UserAccount(
                        r.getInt(1), name, email,
                        role, true, true
                );
            }
        }
    }

    public UserAccount update(
            int actorId,
            int id,
            String name,
            String email,
            String hash,
            UserRole role,
            boolean active
    ) throws SQLException {

        try (Connection c = DatabaseConnection.getConnection()) {

            c.setAutoCommit(false);

            try {

                List<UserAccount> users = new ArrayList<>();

                try (PreparedStatement s = c.prepareStatement(
                        SELECT_USERS + " ORDER BY id FOR UPDATE");
                     ResultSet r = s.executeQuery()) {

                    while (r.next()) users.add(map(r));
                }

                UserAccount actor = users.stream()
                        .filter(u -> u.id() == actorId)
                        .findFirst()
                        .orElseThrow(SecurityException::new);

                if (actor.role() != UserRole.ADMIN
                        || !actor.active()
                        || !actor.hasPassword()) {

                    throw new SecurityException();
                }

                UserAccount old = users.stream()
                        .filter(u -> u.id() == id)
                        .findFirst()
                        .orElseThrow(() ->
                                new NoSuchElementException(
                                        "Користувача не знайдено"
                                ));

                // Заборона блокування самого себе
                if (id == actorId
                        && (!active || role != UserRole.ADMIN)) {

                    throw new IllegalArgumentException(
                            "Не можна заблокувати себе або змінити власну роль"
                    );
                }

                boolean hasPassword =
                        old.hasPassword() || hash != null;

                if (active
                        && role != UserRole.DEVELOPER
                        && !hasPassword) {

                    throw new IllegalArgumentException(
                            "Спочатку встановіть пароль користувача"
                    );
                }

                // Захист останнього адміністратора
                long admins = users.stream()
                        .filter(u ->
                                u.role() == UserRole.ADMIN
                                        && u.active()
                                        && u.hasPassword())
                        .count();

                if (old.role() == UserRole.ADMIN
                        && old.active()
                        && old.hasPassword()
                        && admins <= 1
                        && (!active || role != UserRole.ADMIN)) {

                    throw new IllegalArgumentException(
                            "Не можна деактивувати останнього адміністратора"
                    );
                }

                // Перевірка призначених проєктів
                if (!active || role != UserRole.PROJECT_MANAGER) {

                    try (PreparedStatement s = c.prepareStatement(
                            """
                            SELECT id FROM projects
                            WHERE manager_id = ?
                            FOR UPDATE
                            """)) {

                        s.setInt(1, id);

                        try (ResultSet r = s.executeQuery()) {

                            if (r.next()) {

                                throw new IllegalArgumentException(
                                        "Спочатку призначте іншого керівника проєкту"
                                );
                            }
                        }
                    }
                }

                // Оновлення облікового запису
                String sql = """
                        UPDATE users
                        SET full_name = ?,
                            email = ?,
                            password_hash = COALESCE(?, password_hash),
                            role = ?,
                            is_active = ?
                        WHERE id = ?
                        """;

                try (PreparedStatement s = c.prepareStatement(sql)) {

                    s.setString(1, name);
                    s.setString(2, email);
                    s.setString(3, hash);
                    s.setString(4, role.name());
                    s.setBoolean(5, active);
                    s.setInt(6, id);

                    s.executeUpdate();
                }

                c.commit();

                return new UserAccount(
                        id, name, email, role,
                        active, hasPassword
                );

            } catch (SQLException | RuntimeException e) {

                try {

                    c.rollback();

                } catch (SQLException rollbackError) {

                    e.addSuppressed(rollbackError);
                }

                throw e;
            }
        }
    }

    private UserAccount map(ResultSet r) throws SQLException {

        return new UserAccount(
                r.getInt("id"),
                r.getString("full_name"),
                r.getString("email"),
                UserRole.valueOf(r.getString("role")),
                r.getBoolean("is_active"),
                r.getBoolean("has_password")
        );
    }
}
