// Алгоритм планування Agile, який групує завдання за спринтами та формує backlog.
package com.projectmanagement.strategy;

import com.projectmanagement.model.Iteration;
import com.projectmanagement.repository.IterationRepository.TaskItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AgileStrategy implements PlanningStrategy {

    @Override
    public List<PlanGroup> buildPlan(
            List<Iteration> iterations,
            List<TaskItem> tasks
    ) {

        List<PlanGroup> groups = new ArrayList<>();

        List<TaskItem> backlog = tasks.stream()
                .filter(task -> task.iterationId() == null)
                .toList();

        groups.add(new PlanGroup(
                "BACKLOG",
                "Backlog — нерозподілені завдання",
                backlog
        ));

        for (Iteration iteration : iterations) {

            List<TaskItem> sprintTasks = tasks.stream()
                    .filter(task -> Objects.equals(
                            task.iterationId(),
                            iteration.id()
                    ))
                    .toList();

            groups.add(new PlanGroup(
                    String.valueOf(iteration.id()),
                    iteration.name(),
                    sprintTasks
            ));
        }

        return groups;
    }
}