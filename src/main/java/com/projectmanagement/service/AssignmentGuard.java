// Запобігає порушенню зв'язків між проєктами, командами, учасниками та призначеними завданнями.
package com.projectmanagement.service;

import com.projectmanagement.config.DatabaseConnection;
import java.sql.*;

final class AssignmentGuard {

    private AssignmentGuard() {
    }

    static void beforeProjectUpdate(
            int projectId,
            Integer teamId
    ) throws SQLException {

        rejectIfFound(
                """
                SELECT 1
                FROM tasks t
                WHERE t.project_id = ?
                  AND t.assignee_id IS NOT NULL
                  AND NOT EXISTS (
                      SELECT 1
                      FROM team_members tm
                      WHERE tm.team_id = ?
                        AND tm.user_id = t.assignee_id
                  )
                LIMIT 1
                """,
                "Спочатку перепризначте завдання виконавців, "
                        + "які не належать до нової команди",
                projectId,
                teamId
        );
    }

    static void beforeMemberDelete(
            int teamId,
            int userId
    ) throws SQLException {

        rejectIfFound(
                """
                SELECT 1
                FROM tasks t
                JOIN projects p
                    ON p.id = t.project_id
                WHERE p.team_id = ?
                  AND t.assignee_id = ?
                LIMIT 1
                """,
                "Спочатку перепризначте завдання цього "
                        + "учасника або залиште їх без виконавця",
                teamId,
                userId
        );
    }

    static void beforeTeamDelete(
            int teamId
    ) throws SQLException {

        rejectIfFound(
                """
                SELECT 1
                FROM projects
                WHERE team_id = ?
                LIMIT 1
                """,
                "Спочатку від'єднайте команду від проєктів",
                teamId
        );
    }

    private static void rejectIfFound(
            String sql,
            String message,
            Integer... values
    ) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {

                statement.setObject(
                        i + 1,
                        values[i],
                        Types.INTEGER
                );
            }

            try (ResultSet result =
                         statement.executeQuery()) {

                if (result.next()) {

                    throw new IllegalArgumentException(
                            message
                    );
                }
            }
        }
    }
}