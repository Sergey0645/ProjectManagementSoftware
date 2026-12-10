// Забезпечує роботу керівника з доступними йому командами та їхніми учасниками на рівні бази даних.
package com.projectmanagement.repository;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.model.Team;
import com.projectmanagement.model.TeamMember;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ManagerTeamRepository {

    public record Roster(
            List<TeamMember> members,
            boolean canManage,
            List<Integer> developerIds
    ) {}

    private static final String OWN_TEAM = """
            EXISTS (SELECT 1 FROM projects p
                    WHERE p.team_id = ? AND p.manager_id = ?)
            """;

    private static final String MANAGE_TEAM = OWN_TEAM + """
            AND NOT EXISTS (
                SELECT 1 FROM projects p
                WHERE p.team_id = ?
                  AND (p.manager_id IS NULL
                       OR p.manager_id <> ?)
            )
            """;

    // Отримання команд керівника
    public List<Team> findTeams(int managerId)
            throws SQLException {

        String sql = """
                SELECT t.id, t.name, t.description
                FROM teams t
                WHERE EXISTS (
                    SELECT 1 FROM projects p
                    WHERE p.team_id = t.id
                      AND p.manager_id = ?
                )
                ORDER BY t.id DESC
                """;

        List<Team> teams = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, managerId);

            try (ResultSet r = s.executeQuery()) {

                while (r.next()) {

                    teams.add(new Team(
                            r.getInt("id"),
                            r.getString("name"),
                            r.getString("description")
                    ));
                }
            }
        }

        return teams;
    }

    // Отримання доступних виконавців завдань
    public List<TeamMember> findDevelopers(
            int managerId,
            int teamId
    ) throws SQLException {

        return findMembers(managerId, teamId, true, true);
    }

    // Отримання повного складу команди
    public Roster findRoster(
            int managerId,
            int teamId
    ) throws SQLException {

        List<TeamMember> members =
                findMembers(managerId, teamId, false, false);

        List<Integer> developerIds =
                findMembers(managerId, teamId, true, false)
                        .stream()
                        .map(TeamMember::userId)
                        .toList();

        try (Connection c = DatabaseConnection.getConnection();

             PreparedStatement s =
                     c.prepareStatement("SELECT " + MANAGE_TEAM)) {

            bindScope(s, 1, teamId, managerId);

            try (ResultSet r = s.executeQuery()) {

                return new Roster(
                        members,
                        r.next() && r.getBoolean(1),
                        developerIds
                );
            }
        }
    }

    private List<TeamMember> findMembers(
            int managerId,
            int teamId,
            boolean developersOnly,
            boolean eligibleOnly
    ) throws SQLException {

        String sql = """
                SELECT tm.team_id, u.id,
                       u.full_name, u.email, tm.member_role
                FROM team_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.team_id = ? AND
                """ + OWN_TEAM

                + (developersOnly
                ? " AND u.role = 'DEVELOPER' "
                : "")

                + (eligibleOnly ? """
                AND u.is_active = TRUE
                AND u.password_hash IS NOT NULL
                """ : "")

                + " ORDER BY u.full_name";

        List<TeamMember> members = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, teamId);
            s.setInt(2, teamId);
            s.setInt(3, managerId);

            try (ResultSet r = s.executeQuery()) {

                while (r.next()) {

                    members.add(new TeamMember(
                            r.getInt("team_id"),
                            r.getInt("id"),
                            r.getString("full_name"),
                            r.getString("email"),
                            r.getString("member_role")
                    ));
                }
            }
        }

        return members;
    }

    // Додавання зареєстрованого розробника
    public boolean addDeveloper(
            int managerId,
            int teamId,
            String email
    ) throws SQLException {

        if (email == null
                || email.isBlank()
                || email.trim().length() > 150) {

            throw new IllegalArgumentException(
                    "Вкажіть електронну пошту"
            );
        }

        String sql = """
                INSERT INTO team_members
                (team_id, user_id, member_role)

                SELECT ?, u.id, 'Developer'
                FROM users u
                WHERE u.email = ?
                  AND u.role = 'DEVELOPER'
                  AND u.is_active = TRUE
                  AND u.password_hash IS NOT NULL
                  AND
                """ + MANAGE_TEAM;

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, teamId);

            s.setString(
                    2,
                    email.trim().toLowerCase(Locale.ROOT)
            );

            bindScope(s, 3, teamId, managerId);

            return s.executeUpdate() > 0;
        }
    }

    // Вилучення розробника з команди
    public boolean removeDeveloper(
            int managerId,
            int teamId,
            int userId
    ) throws SQLException {

        String sql = """
                DELETE tm FROM team_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.team_id = ?
                  AND tm.user_id = ?
                  AND u.role = 'DEVELOPER'
                  AND
                """ + MANAGE_TEAM + """
                AND NOT EXISTS (
                    SELECT 1 FROM tasks t
                    JOIN projects p ON p.id = t.project_id
                    WHERE p.team_id = tm.team_id
                      AND t.assignee_id = tm.user_id
                )
                """;

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {

            s.setInt(1, teamId);
            s.setInt(2, userId);

            bindScope(s, 3, teamId, managerId);

            return s.executeUpdate() > 0;
        }
    }

    private void bindScope(
            PreparedStatement s,
            int i,
            int teamId,
            int managerId
    ) throws SQLException {

        s.setInt(i, teamId);
        s.setInt(i + 1, managerId);
        s.setInt(i + 2, teamId);
        s.setInt(i + 3, managerId);
    }
}
