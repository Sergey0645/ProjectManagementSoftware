// Обирає фабрику відповідно до методології проєкту та формує план за допомогою Abstract Factory і Strategy.
package com.projectmanagement.service;

import com.projectmanagement.factory.*;
import com.projectmanagement.model.Iteration;
import com.projectmanagement.repository.IterationRepository;
import com.projectmanagement.repository.IterationRepository.TaskItem;
import com.projectmanagement.strategy.PlanningStrategy;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

public class PlanningService {

    private final IterationRepository repository;

    public PlanningService() {
        this(null);
    }

    public PlanningService(Integer managerId) {
        repository = new IterationRepository(managerId);
    }

    // Abstract Factory
    private final Map<String, PlanningFactory> factories =
            Map.of(
                    "AGILE", new AgileFactory(),
                    "KANBAN", new KanbanFactory(),
                    "RUP", new RupFactory()
            );

    public record ProjectPlan(
            int projectId,
            String methodology,
            List<Iteration> iterations,
            List<TaskItem> tasks,
            List<PlanningStrategy.PlanGroup> groups,
            PlanningView.ViewInfo view
    ) {
    }

    // Формування плану проєкту
    public ProjectPlan getPlan(int projectId)
            throws SQLException {

        String methodology =
                repository.findMethodology(projectId);

        if (methodology == null) {

            throw new NoSuchElementException(
                    "Проєкт не знайдено"
            );
        }

        // Вибір фабрики відповідно до методології
        PlanningFactory factory =
                factories.get(methodology);

        if (factory == null) {

            throw new IllegalArgumentException(
                    "Непідтримувана методологія"
            );
        }

        // Створення пов'язаних компонентів
        PlanningStrategy board =
                factory.createTaskBoard();

        PlanningView view =
                factory.createPlanningView();

        List<Iteration> iterations =
                repository.findByProject(projectId);

        List<TaskItem> tasks =
                repository.findTasks(projectId);

        return new ProjectPlan(
                projectId,
                methodology,
                iterations,
                tasks,
                board.buildPlan(iterations, tasks),
                view.describe()
        );
    }

    // Зміна статусу завдання Kanban
    public void updateTaskStatus(
            int projectId,
            int taskId,
            String status
    ) throws SQLException {

        String methodology =
                repository.findMethodology(projectId);

        if (methodology == null) {

            throw new NoSuchElementException(
                    "Проєкт не знайдено"
            );
        }

        PlanningFactory factory =
                factories.get(methodology);

        if (factory == null ||
                !factory.createPlanningView()
                        .describe()
                        .supportsTaskStatusChange()) {

            throw new IllegalArgumentException(
                    "Операція призначена для Kanban"
            );
        }

        if (status == null || !Set.of(
                "TODO",
                "IN_PROGRESS",
                "DONE"
        ).contains(status)) {

            throw new IllegalArgumentException(
                    "Некоректний статус завдання"
            );
        }

        TaskItem task = repository.findTasks(projectId)
                .stream()
                .filter(item -> item.id() == taskId)
                .findFirst()
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Завдання не знайдено"
                        )
                );

        if (status.equals(task.status())) {
            return;
        }

        if (!repository.updateTaskStatus(
                projectId,
                taskId,
                status
        )) {

            throw new NoSuchElementException(
                    "Завдання не знайдено"
            );
        }
    }
}