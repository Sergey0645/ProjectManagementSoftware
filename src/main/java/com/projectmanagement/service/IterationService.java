// Реалізує бізнес-логіку створення, редагування та видалення ітерацій і прив'язування до них завдань.
package com.projectmanagement.service;

import com.projectmanagement.model.Iteration;
import com.projectmanagement.repository.IterationRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

public class IterationService {

    private final IterationRepository repository;

    public IterationService() {
        this(null);
    }

    public IterationService(Integer managerId) {
        repository = new IterationRepository(managerId);
    }

    private static final Set<String> STATUSES = Set.of(
            "PLANNED",
            "ACTIVE",
            "COMPLETED"
    );

    private static final Set<String> PHASES = Set.of(
            "INCEPTION",
            "ELABORATION",
            "CONSTRUCTION",
            "TRANSITION"
    );

    public List<Iteration> findByProject(int projectId)
            throws SQLException {

        requireProject(projectId);

        return repository.findByProject(projectId);
    }

    public Iteration create(Iteration iteration)
            throws SQLException {

        Iteration validated = validate(iteration);

        int id = repository.create(validated);

        return repository.findById(id);
    }

    public Iteration update(int id, Iteration iteration)
            throws SQLException {

        Iteration existing = requireIteration(id);

        if (iteration == null) {
            throw new IllegalArgumentException(
                    "Не передано дані ітерації"
            );
        }

        Iteration updated = new Iteration(
                id,
                existing.projectId(),
                iteration.name(),
                iteration.description(),
                iteration.phase(),
                iteration.startDate(),
                iteration.endDate(),
                iteration.status()
        );

        updated = validate(updated);

        repository.update(updated);

        return requireIteration(id);
    }

    public void delete(int id)
            throws SQLException {

        requireIteration(id);

        if (!repository.delete(id)) {

            throw new IllegalStateException(
                    "Спочатку відв'яжіть завдання від ітерації"
            );
        }
    }

    public void attachTask(int iterationId, int taskId)
            throws SQLException {

        Iteration iteration = requireIteration(iterationId);

        var task = repository.findTasks(iteration.projectId())
                .stream()
                .filter(item -> item.id() == taskId)
                .findFirst()
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Завдання не знайдено в цьому проєкті"
                ));

        if (task.iterationId() != null) {

            if (task.iterationId().equals(iterationId)) {
                return;
            }

            throw new IllegalStateException(
                    "Завдання вже належить іншій ітерації"
            );
        }

        if (!repository.attachTask(iterationId, taskId)) {

            throw new IllegalStateException(
                    "Не вдалося прив'язати завдання"
            );
        }
    }

    public void detachTask(int iterationId, int taskId)
            throws SQLException {

        requireIteration(iterationId);

        if (!repository.detachTask(iterationId, taskId)) {

            throw new java.util.NoSuchElementException(
                    "Пов'язане завдання не знайдено"
            );
        }
    }

    private Iteration requireIteration(int id)
            throws SQLException {

        Iteration iteration = repository.findById(id);

        if (iteration == null) {
            throw new java.util.NoSuchElementException(
                    "Ітерацію не знайдено"
            );
        }

        return iteration;
    }

    private String requireProject(int projectId)
            throws SQLException {

        String methodology =
                repository.findMethodology(projectId);

        if (methodology == null) {

            throw new java.util.NoSuchElementException(
                    "Проєкт не знайдено"
            );
        }

        return methodology;
    }

    // Перевірка правильності введених даних
    private Iteration validate(Iteration iteration)
            throws SQLException {

        if (iteration == null
                || iteration.projectId() == null
                || iteration.projectId() <= 0) {

            throw new IllegalArgumentException(
                    "Оберіть проєкт"
            );
        }

        String methodology =
                requireProject(iteration.projectId());

        if ("KANBAN".equals(methodology)) {

            throw new IllegalArgumentException(
                    "Для Kanban використовується дошка завдань"
            );
        }

        String name = normalize(iteration.name());

        if (name == null || name.length() > 150) {

            throw new IllegalArgumentException(
                    "Назва повинна містити від 1 до 150 символів"
            );
        }

        String status = normalize(iteration.status());

        if (status == null || !STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Некоректний статус ітерації"
            );
        }

        String phase = normalize(iteration.phase());

        if ("RUP".equals(methodology)) {

            if (phase == null || !PHASES.contains(phase)) {

                throw new IllegalArgumentException(
                        "Оберіть фазу RUP"
                );
            }

        } else {

            phase = null;
        }

        String startDate = normalize(iteration.startDate());
        String endDate = normalize(iteration.endDate());

        try {

            LocalDate start = startDate == null
                    ? null
                    : LocalDate.parse(startDate);

            LocalDate end = endDate == null
                    ? null
                    : LocalDate.parse(endDate);

            if (start != null
                    && end != null
                    && end.isBefore(start)) {

                throw new IllegalArgumentException(
                        "Дата завершення раніше дати початку"
                );
            }

        } catch (DateTimeParseException exception) {

            throw new IllegalArgumentException(
                    "Некоректний формат дати"
            );
        }

        return new Iteration(
                iteration.id(),
                iteration.projectId(),
                name,
                normalize(iteration.description()),
                phase,
                startDate,
                endDate,
                status
        );
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}