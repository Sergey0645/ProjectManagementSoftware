// Спільний інтерфейс алгоритмів формування плану проєкту для Agile, Kanban та RUP.
package com.projectmanagement.strategy;

import com.projectmanagement.model.Iteration;
import com.projectmanagement.repository.IterationRepository.TaskItem;

import java.util.List;

public interface PlanningStrategy {

    record PlanGroup(
            String key,
            String title,
            List<TaskItem> tasks
    ) {
    }

    List<PlanGroup> buildPlan(
            List<Iteration> iterations,
            List<TaskItem> tasks
    );
}