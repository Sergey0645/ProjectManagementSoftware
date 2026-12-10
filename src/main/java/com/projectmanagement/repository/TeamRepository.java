// Виконує SQL-запити створення, перегляду, редагування та видалення команд.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.Team;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TeamRepository {

    public List<Team> findAll() throws SQLException {

        List<Team> teams = new ArrayList<>();

        String sql = """
                SELECT id, name, description
                FROM teams
                ORDER BY id DESC
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                teams.add(new Team(
                        result.getInt("id"),
                        result.getString("name"),
                        result.getString("description")
                ));
            }
        }

        return teams;
    }

    public Team create(Team team) throws SQLException {

        String sql = """
                INSERT INTO teams (name, description)
                VALUES (?, ?)
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS
                     )) {

            statement.setString(1, team.name());
            statement.setString(2, team.description());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (keys.next()) {
                    return new Team(
                            keys.getInt(1),
                            team.name(),
                            team.description()
                    );
                }
            }
        }

        throw new SQLException(
                "Не вдалося отримати ID нової команди"
        );
    }

    public boolean update(Team team) throws SQLException {

        String sql = """
                UPDATE teams
                SET name = ?, description = ?
                WHERE id = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, team.name());
            statement.setString(2, team.description());
            statement.setInt(3, team.id());

            return statement.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM teams WHERE id = ?";

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            return statement.executeUpdate() > 0;
        }
    }
}