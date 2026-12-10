// Реалізує управління учасниками команд, перевіряє їхні ідентифікатори та командні ролі.
package com.projectmanagement.service;

import com.projectmanagement.model.TeamMember;
import com.projectmanagement.repository.TeamMemberRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class TeamMemberService {

    private final TeamMemberRepository repository =
            new TeamMemberRepository();

    public List<TeamMember> findByTeamId(int teamId)
            throws SQLException {

        validateId(teamId);

        return repository.findByTeamId(teamId);
    }

    public TeamMember create(int teamId, TeamMember member)
            throws SQLException {

        validateId(teamId);

        if (member == null) {
            throw new IllegalArgumentException(
                    "Вкажіть дані учасника"
            );
        }

        if (member.fullName() == null ||
                member.fullName().isBlank()) {

            throw new IllegalArgumentException(
                    "Вкажіть повне ім'я учасника"
            );
        }

        String fullName = member.fullName().trim();

        if (fullName.length() > 150) {

            throw new IllegalArgumentException(
                    "Ім'я не повинно перевищувати 150 символів"
            );
        }

        if (member.email() == null ||
                member.email().isBlank()) {

            throw new IllegalArgumentException(
                    "Вкажіть електронну пошту"
            );
        }

        String email = member.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (email.length() > 150 ||
                !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "Некоректна електронна пошта"
            );
        }

        String role = validateRole(
                member.memberRole() == null
                        ? "Developer"
                        : member.memberRole()
        );

        return repository.create(new TeamMember(
                teamId,
                0,
                fullName,
                email,
                role
        ));
    }

    public boolean updateRole(
            int teamId,
            int userId,
            String role
    ) throws SQLException {

        validateId(teamId);
        validateId(userId);

        return repository.updateRole(
                teamId,
                userId,
                validateRole(role)
        );
    }

    public boolean delete(int teamId, int userId)
            throws SQLException {

        validateId(teamId);
        validateId(userId);

        AssignmentGuard.beforeMemberDelete(teamId, userId);

        return repository.delete(teamId, userId);
    }

    private String validateRole(String role) {

        if (role == null || role.isBlank()) {

            throw new IllegalArgumentException(
                    "Вкажіть роль учасника"
            );
        }

        role = role.trim();

        if (role.length() > 100) {

            throw new IllegalArgumentException(
                    "Роль не повинна перевищувати 100 символів"
            );
        }

        return role;
    }

    private void validateId(int id) {

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "Некоректний ідентифікатор"
            );
        }
    }
}