// Реалізує управління вимогами, перевірку їхніх даних та встановлення зв'язків із завданнями.
package com.projectmanagement.service;

import com.projectmanagement.model.Requirement;
import com.projectmanagement.repository.RequirementRepository;
import com.projectmanagement.repository.TaskRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class RequirementService {

    private final RequirementRepository repository;
    private final TaskRepository tasks;

    public RequirementService() {
        this(null);
    }

    public RequirementService(Integer managerId) {

        repository = new RequirementRepository(managerId);

        tasks = managerId == null
                ? new TaskRepository()
                : new TaskRepository(managerId);
    }

    private static final Set<String> PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH");

    private static final Set<String> STATUSES =
            Set.of("TODO", "IN_PROGRESS", "DONE");

    public List<Requirement> findAll()
            throws SQLException {

        return repository.findAll();
    }

    public Requirement create(Requirement r)
            throws SQLException {

        return repository.create(validate(r, 0));
    }

    public Requirement update(
            int id,
            Requirement r
    ) throws SQLException {

        checkId(id);

        Requirement old = repository.findById(id);

        if (old == null) {
            return null;
        }

        Requirement checked = validate(r, id);

        if (old.projectId() != checked.projectId()) {

            throw new IllegalArgumentException(
                    "Не можна змінювати проєкт вимоги"
            );
        }

        repository.update(checked);

        return repository.findById(id);
    }

    public boolean delete(int id)
            throws SQLException {

        checkId(id);

        Requirement old = repository.findById(id);

        if (old == null) {
            return false;
        }

        if (!old.taskIds().isEmpty()) {

            throw new IllegalStateException(
                    "Спочатку відв'яжіть завдання від вимоги"
            );
        }

        if (repository.delete(id)) {
            return true;
        }

        if (repository.findById(id) != null) {

            throw new IllegalStateException(
                    "Вимога має пов'язані завдання"
            );
        }

        return false;
    }

    public void changeLink(
            int requirementId,
            int taskId,
            boolean link
    ) throws SQLException {

        checkId(requirementId);
        checkId(taskId);

        boolean changed = link
                ? repository.linkTask(requirementId, taskId)
                : repository.unlinkTask(requirementId, taskId);

        if (!changed) {

            throw new IllegalStateException(link
                    ? "Завдання не існує, належить іншому "
                    + "проєкту або вже прив'язане"
                    : "Це завдання не прив'язане до вимоги"
            );
        }
    }

    private Requirement validate(
            Requirement r,
            int id
    ) throws SQLException {

        if (r == null ||
                r.title() == null ||
                r.title().isBlank()) {

            throw new IllegalArgumentException(
                    "Вкажіть назву вимоги"
            );
        }

        String title = r.title().trim();

        if (title.length() > 150) {

            throw new IllegalArgumentException(
                    "Назва не повинна перевищувати 150 символів"
            );
        }

        if (r.description() != null &&
                r.description().length() > 2000) {

            throw new IllegalArgumentException(
                    "Опис не повинен перевищувати 2000 символів"
            );
        }

        if (r.projectId() <= 0 ||
                !tasks.projectExists(r.projectId())) {

            throw new IllegalArgumentException(
                    "Оберіть наявний проєкт"
            );
        }

        String priority = r.priority() == null
                ? "MEDIUM"
                : r.priority();

        String status = r.status() == null
                ? "TODO"
                : r.status();

        if (!PRIORITIES.contains(priority) ||
                !STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Некоректний пріоритет або статус"
            );
        }

        return new Requirement(
                id,
                r.projectId(),
                title,
                r.description(),
                priority,
                status,
                null,
                List.of()
        );
    }

    private void checkId(int id) {

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "Некоректний ID"
            );
        }
    }
}