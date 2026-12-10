// Виконує SQL-запити додавання, перегляду, зміни командних ролей та вилучення учасників команд.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.TeamMember;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

public class TeamMemberRepository {

    public List<TeamMember> findByTeamId(int teamId)
            throws SQLException {

        List<TeamMember> members = new ArrayList<>();

        String sql = """
                SELECT tm.team_id, tm.user_id,
                       u.full_name, u.email, tm.member_role
                FROM team_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.team_id = ?
                ORDER BY u.full_name
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            checkTeam(connection, teamId, false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, teamId);

                try (ResultSet result = statement.executeQuery()) {

                    while (result.next()) {

                        members.add(new TeamMember(
                                result.getInt("team_id"),
                                result.getInt("user_id"),
                                result.getString("full_name"),
                                result.getString("email"),
                                result.getString("member_role")
                        ));
                    }
                }
            }
        }

        return members;
    }

    public TeamMember create(TeamMember member)
            throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                checkTeam(connection, member.teamId(), true);

                String userSql = """
                        INSERT INTO users (full_name, email)
                        VALUES (?, ?)
                        ON DUPLICATE KEY UPDATE id = id
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(userSql)) {

                    statement.setString(1, member.fullName());
                    statement.setString(2, member.email());

                    statement.executeUpdate();
                }

                int userId;
                String fullName;
                String email;

                String selectSql = """
                        SELECT id, full_name, email
                        FROM users
                        WHERE email = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setString(1, member.email());

                    try (ResultSet result =
                                 statement.executeQuery()) {

                        if (!result.next()) {
                            throw new SQLException(
                                    "Користувача не знайдено"
                            );
                        }

                        userId = result.getInt("id");
                        fullName = result.getString("full_name");
                        email = result.getString("email");
                    }
                }

                if (!fullName.equals(member.fullName())) {

                    throw new IllegalArgumentException(
                            "Користувач із цією поштою вже існує "
                                    + "під іншим ім'ям"
                    );
                }

                String memberSql = """
                        INSERT INTO team_members
                        (team_id, user_id, member_role)
                        VALUES (?, ?, ?)
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(memberSql)) {

                    statement.setInt(1, member.teamId());
                    statement.setInt(2, userId);
                    statement.setString(3, member.memberRole());

                    statement.executeUpdate();
                }

                connection.commit();

                return new TeamMember(
                        member.teamId(),
                        userId,
                        fullName,
                        email,
                        member.memberRole()
                );

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }
        }
    }

    public boolean updateRole(
            int teamId,
            int userId,
            String role
    ) throws SQLException {

        String sql = """
                UPDATE team_members
                SET member_role = ?
                WHERE team_id = ? AND user_id = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, role);
            statement.setInt(2, teamId);
            statement.setInt(3, userId);

            return statement.executeUpdate() > 0;
        }
    }

    public boolean delete(int teamId, int userId)
            throws SQLException {

        String sql = """
                DELETE FROM team_members
                WHERE team_id = ? AND user_id = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, teamId);
            statement.setInt(2, userId);

            return statement.executeUpdate() > 0;
        }
    }

    private void checkTeam(
            Connection connection,
            int teamId,
            boolean lock
    ) throws SQLException {

        String sql = "SELECT id FROM teams WHERE id = ?";

        if (lock) {
            sql += " FOR UPDATE";
        }

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, teamId);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    throw new NoSuchElementException(
                            "Команду не знайдено"
                    );
                }
            }
        }
    }
}