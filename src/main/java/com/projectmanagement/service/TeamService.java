// Реалізує бізнес-логіку створення, перегляду, редагування та видалення команд.
package com.projectmanagement.service;

import com.projectmanagement.model.Team;
import com.projectmanagement.repository.TeamRepository;

import java.sql.SQLException;
import java.util.List;

public class TeamService {

    private final TeamRepository repository =
            new TeamRepository();

    public List<Team> findAll() throws SQLException {

        return repository.findAll();
    }

    public Team create(Team team) throws SQLException {

        return repository.create(validate(team, 0));
    }

    public Team update(int id, Team team)
            throws SQLException {

        validateId(id);

        Team validatedTeam = validate(team, id);

        if (!repository.update(validatedTeam)) {
            return null;
        }

        return validatedTeam;
    }

    public boolean delete(int id) throws SQLException {

        validateId(id);

        AssignmentGuard.beforeTeamDelete(id);

        return repository.delete(id);
    }

    private Team validate(Team team, int id) {

        if (team == null) {
            throw new IllegalArgumentException(
                    "Необхідно вказати дані команди"
            );
        }

        if (team.name() == null ||
                team.name().isBlank()) {

            throw new IllegalArgumentException(
                    "Вкажіть назву команди"
            );
        }

        String name = team.name().trim();

        if (name.length() > 150) {

            throw new IllegalArgumentException(
                    "Назва не повинна перевищувати 150 символів"
            );
        }

        if (team.description() != null &&
                team.description().length() > 2000) {

            throw new IllegalArgumentException(
                    "Опис не повинен перевищувати 2000 символів"
            );
        }

        return new Team(
                id,
                name,
                team.description()
        );
    }

    private void validateId(int id) {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Некоректний ID команди"
            );
        }
    }
}