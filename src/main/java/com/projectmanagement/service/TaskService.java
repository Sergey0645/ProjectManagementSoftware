// Реалізує бізнес-логіку управління завданнями. Використовує Chain of Responsibility для послідовної перевірки даних.
package com.projectmanagement.service;

import com.projectmanagement.model.Task;
import com.projectmanagement.repository.TaskRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

public class TaskService {

    private final TaskRepository repository;
    private final TaskHandler validationChain;

    public TaskService() {
        this(new TaskRepository());
    }

    public TaskService(TaskRepository repository) {
        this.repository = repository;

        validationChain = new DataHandler(
                new ProjectHandler(repository,
                        new AssigneeHandler(repository)));
    }

    // Отримання всіх завдань
    public List<Task> findAll() throws SQLException {
        return repository.findAll();
    }

    // Створення завдання
    public Task create(Task task) throws SQLException {
        return repository.create(
                validationChain.handle(task, 0)
        );
    }

    // Редагування завдання
    public Task update(int id, Task task)
            throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Некоректний ID завдання"
            );
        }

        Task existing = repository.findById(id);

        if (existing == null) {
            return null;
        }

        Task validated = validationChain.handle(task, id);

        if (existing.projectId() != validated.projectId()) {

            throw new IllegalArgumentException(
                    "Не можна змінювати проєкт завдання"
            );
        }

        return repository.update(validated)
                ? repository.findById(id)
                : null;
    }

    // Видалення завдання
    public boolean delete(int id) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Некоректний ID завдання"
            );
        }

        return repository.delete(id);
    }

    // Chain of Responsibility
    private abstract static class TaskHandler {

        private final TaskHandler next;

        protected TaskHandler(TaskHandler next) {
            this.next = next;
        }

        public final Task handle(Task task, int id)
                throws SQLException {

            Task checked = check(task, id);

            return next == null
                    ? checked
                    : next.handle(checked, id);
        }

        protected abstract Task check(Task task, int id)
                throws SQLException;
    }

    // Перевірка основних даних завдання
    private static class DataHandler extends TaskHandler {

        private static final Set<String> PRIORITIES =
                Set.of("LOW", "MEDIUM", "HIGH");

        private static final Set<String> STATUSES =
                Set.of("TODO", "IN_PROGRESS", "DONE");

        DataHandler(TaskHandler next) {
            super(next);
        }

        @Override
        protected Task check(Task task, int id) {

            if (task == null) {
                throw new IllegalArgumentException(
                        "Необхідно вказати дані завдання"
                );
            }

            if (task.title() == null ||
                    task.title().isBlank()) {

                throw new IllegalArgumentException(
                        "Вкажіть назву завдання"
                );
            }

            String title = task.title().trim();

            if (title.length() > 200) {
                throw new IllegalArgumentException(
                        "Назва не повинна перевищувати 200 символів"
                );
            }

            if (task.description() != null &&
                    task.description().length() > 2000) {

                throw new IllegalArgumentException(
                        "Опис не повинен перевищувати 2000 символів"
                );
            }

            String priority = task.priority() == null
                    ? "MEDIUM"
                    : task.priority();

            String status = task.status() == null
                    ? "TODO"
                    : task.status();

            if (!PRIORITIES.contains(priority)) {
                throw new IllegalArgumentException(
                        "Некоректний пріоритет завдання"
                );
            }

            if (!STATUSES.contains(status)) {
                throw new IllegalArgumentException(
                        "Некоректний статус завдання"
                );
            }

            return new Task(
                    id,
                    task.projectId(),
                    title,
                    task.description(),
                    priority,
                    status,
                    task.assigneeId(),
                    normalizeDate(task.dueDate()),
                    null,
                    null
            );
        }
    }

    // Перевірка існування проєкту
    private static class ProjectHandler extends TaskHandler {

        private final TaskRepository repository;

        ProjectHandler(TaskRepository repository,
                       TaskHandler next) {

            super(next);

            this.repository = repository;
        }

        @Override
        protected Task check(Task task, int id)
                throws SQLException {

            if (task.projectId() <= 0 ||
                    !repository.projectExists(task.projectId())) {

                throw new IllegalArgumentException(
                        "Оберіть наявний проєкт"
                );
            }

            return task;
        }
    }

    // Перевірка належності виконавця до команди
    private static class AssigneeHandler extends TaskHandler {

        private final TaskRepository repository;

        AssigneeHandler(TaskRepository repository) {

            super(null);

            this.repository = repository;
        }

        @Override
        protected Task check(Task task, int id)
                throws SQLException {

            if (task.assigneeId() != null &&
                    !repository.isProjectMember(
                            task.projectId(),
                            task.assigneeId()
                    )) {

                throw new IllegalArgumentException(
                        "Виконавець повинен належати до команди проєкту"
                );
            }

            return task;
        }
    }

    // Перевірка формату дати
    private static String normalizeDate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {

            LocalDate date = LocalDate.parse(value);

            if (date.getYear() < 1000 ||
                    date.getYear() > 9999) {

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