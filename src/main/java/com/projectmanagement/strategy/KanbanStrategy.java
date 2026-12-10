// Алгоритм планування Kanban, який групує завдання за статусами виконання.
package com.projectmanagement.strategy;

import com.projectmanagement.flyweight.TaskStatus;
import com.projectmanagement.flyweight.TaskStatusFactory;
import com.projectmanagement.model.Iteration;
import com.projectmanagement.repository.IterationRepository.TaskItem;

import java.util.List;

public class KanbanStrategy implements PlanningStrategy {

    @Override
    public List<PlanGroup> buildPlan(
            List<Iteration> iterations,
            List<TaskItem> tasks
    ) {

        // Використання спільних статусів Flyweight
        return TaskStatusFactory.all()
                .stream()
                .map(status -> new PlanGroup(
                        status.code(),
                        status.title(),
                        filterTasks(tasks, status)
                ))
                .toList();
    }

    // Розподіл завдань за спільними статусами
    private List<TaskItem> filterTasks(
            List<TaskItem> tasks,
            TaskStatus status
    ) {

        return tasks.stream()
                .filter(task ->
                        TaskStatusFactory.find(
                                task.status()
                        ) == status
                )
                .toList();
    }
}