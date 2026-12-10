// Виконує SQL-запити створення, перегляду, редагування та видалення проєктів.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.Project;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProjectRepository {

    private static final String SELECT_PROJECTS = """
            SELECT id, name, description, methodology,
                   status, team_id, start_date, end_date
            FROM projects
            """;

    // Отримання всіх проєктів
    public List<Project> findAll() throws SQLException {

        return findProjects(null);
    }

    // Отримання проєктів конкретного керівника
    public List<Project> findByManagerId(int managerId)
            throws SQLException {

        if (managerId <= 0) {
            throw new IllegalArgumentException(
                    "Некоректний ID керівника"
            );
        }

        return findProjects(managerId);
    }

    private List<Project> findProjects(Integer managerId)
            throws SQLException {

        List<Project> projects = new ArrayList<>();

        String sql = SELECT_PROJECTS
                + (managerId == null
                ? ""
                : " WHERE manager_id = ?")
                + " ORDER BY id DESC";

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            if (managerId != null) {

                statement.setInt(1, managerId);
            }

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    projects.add(new Project(
                            result.getInt("id"),
                            result.getString("name"),
                            result.getString("description"),
                            result.getString("methodology"),
                            result.getString("status"),
                            result.getObject(
                                    "team_id", Integer.class),
                            result.getString("start_date"),
                            result.getString("end_date")
                    ));
                }
            }
        }

        return projects;
    }

    // Створення проєкту
    public Project create(Project project)
            throws SQLException {

        String sql = """
                INSERT INTO projects
                (name, description, methodology, status,
                 team_id, start_date, end_date)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS
                     )) {

            setProjectParameters(statement, project);

            statement.executeUpdate();

            try (ResultSet keys =
                         statement.getGeneratedKeys()) {

                if (keys.next()) {

                    return new Project(
                            keys.getInt(1),
                            project.name(),
                            project.description(),
                            project.methodology(),
                            project.status(),
                            project.teamId(),
                            project.startDate(),
                            project.endDate()
                    );
                }
            }
        }

        throw new SQLException(
                "Не вдалося отримати ID нового проєкту"
        );
    }

    // Редагування проєкту
    public boolean update(Project project)
            throws SQLException {

        String sql = """
                UPDATE projects
                SET name = ?,
                    description = ?,
                    methodology = ?,
                    status = ?,
                    team_id = ?,
                    start_date = ?,
                    end_date = ?
                WHERE id = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            setProjectParameters(statement, project);

            statement.setInt(8, project.id());

            return statement.executeUpdate() > 0;
        }
    }

    // Видалення проєкту
    public boolean delete(int id) throws SQLException {

        String sql =
                "DELETE FROM projects WHERE id = ?";

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            return statement.executeUpdate() > 0;
        }
    }

    private void setProjectParameters(
            PreparedStatement statement,
            Project project
    ) throws SQLException {

        statement.setString(1, project.name());
        statement.setString(2, project.description());
        statement.setString(3, project.methodology());
        statement.setString(4, project.status());

        statement.setObject(
                5, project.teamId(), Types.INTEGER
        );

        statement.setDate(
                6,
                project.startDate() == null
                        ? null
                        : Date.valueOf(project.startDate())
        );

        statement.setDate(
                7,
                project.endDate() == null
                        ? null
                        : Date.valueOf(project.endDate())
        );
    }
}
