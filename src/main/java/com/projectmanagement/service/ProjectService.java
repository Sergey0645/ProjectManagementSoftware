// Реалізує управління проєктами, перевіряє введені дані та передає їх до ProjectRepository.
package com.projectmanagement.service;

import com.projectmanagement.model.Project;
import com.projectmanagement.repository.ProjectRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

public class ProjectService {

    private final ProjectRepository repository =
            new ProjectRepository();

    private static final Set<String> METHODOLOGIES =
            Set.of("AGILE", "KANBAN", "RUP");

    private static final Set<String> STATUSES =
            Set.of("PLANNED", "ACTIVE", "COMPLETED");

    public List<Project> findAll() throws SQLException {

        return repository.findAll();
    }

    public List<Project> findByManagerId(int managerId)
            throws SQLException {

        return repository.findByManagerId(managerId);
    }

    public Project create(Project project)
            throws SQLException {

        Project validatedProject = validate(project, 0);

        return repository.create(validatedProject);
    }

    public Project update(int id, Project project)
            throws SQLException {

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "Некоректний ID проєкту"
            );
        }

        Project validatedProject =
                validate(project, id);

        AssignmentGuard.beforeProjectUpdate(
                id, validatedProject.teamId()
        );

        if (!repository.update(validatedProject)) {
            return null;
        }

        return validatedProject;
    }

    public boolean delete(int id) throws SQLException {

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "Некоректний ID проєкту"
            );
        }

        return repository.delete(id);
    }

    private Project validate(Project project, int id) {

        if (project == null) {

            throw new IllegalArgumentException(
                    "Необхідно вказати дані проєкту"
            );
        }

        if (project.name() == null
                || project.name().isBlank()) {

            throw new IllegalArgumentException(
                    "Вкажіть назву проєкту"
            );
        }

        String name = project.name().trim();

        if (name.length() > 150) {

            throw new IllegalArgumentException(
                    "Назва не повинна перевищувати 150 символів"
            );
        }

        if (project.description() != null
                && project.description().length() > 2000) {

            throw new IllegalArgumentException(
                    "Опис не повинен перевищувати 2000 символів"
            );
        }

        if (project.methodology() == null
                || !METHODOLOGIES.contains(
                project.methodology())) {

            throw new IllegalArgumentException(
                    "Оберіть Agile, Kanban або RUP"
            );
        }

        String status = project.status() == null
                ? "PLANNED"
                : project.status();

        if (!STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Некоректний статус проєкту"
            );
        }

        if (project.teamId() != null
                && project.teamId() <= 0) {

            throw new IllegalArgumentException(
                    "Некоректний ідентифікатор команди"
            );
        }

        String startDate =
                normalizeDate(project.startDate());

        String endDate =
                normalizeDate(project.endDate());

        if (startDate != null
                && endDate != null
                && LocalDate.parse(endDate)
                .isBefore(LocalDate.parse(startDate))) {

            throw new IllegalArgumentException(
                    "Дата завершення не може бути раніше дати початку"
            );
        }

        return new Project(
                id,
                name,
                project.description(),
                project.methodology(),
                status,
                project.teamId(),
                startDate,
                endDate
        );
    }

    private String normalizeDate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {

            LocalDate date = LocalDate.parse(value);

            if (date.getYear() < 1000
                    || date.getYear() > 9999) {

                throw new IllegalArgumentException(
                        "Некоректний рік"
                );
            }

            return date.toString();

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Некоректний формат дати"
            );
        }
    }
}
