// Алгоритм планування RUP, який групує завдання за фазами розроблення програмного забезпечення.
package com.projectmanagement.strategy;

import com.projectmanagement.model.Iteration;
import com.projectmanagement.repository.IterationRepository.TaskItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class RupStrategy implements PlanningStrategy {

    @Override
    public List<PlanGroup> buildPlan(
            List<Iteration> iterations,
            List<TaskItem> tasks
    ) {

        List<PlanGroup> groups = new ArrayList<>();

        groups.add(createPhase(
                "INCEPTION",
                "Початок",
                iterations,
                tasks
        ));

        groups.add(createPhase(
                "ELABORATION",
                "Уточнення",
                iterations,
                tasks
        ));

        groups.add(createPhase(
                "CONSTRUCTION",
                "Побудова",
                iterations,
                tasks
        ));

        groups.add(createPhase(
                "TRANSITION",
                "Впровадження",
                iterations,
                tasks
        ));

        Set<Integer> assigned = groups.stream()
                .flatMap(group -> group.tasks().stream())
                .map(TaskItem::id)
                .collect(Collectors.toSet());

        groups.add(new PlanGroup(
                "BACKLOG",
                "Нерозподілені завдання",
                tasks.stream()
                        .filter(task -> !assigned.contains(task.id()))
                        .toList()
        ));

        return groups;
    }

    private PlanGroup createPhase(
            String phase,
            String title,
            List<Iteration> iterations,
            List<TaskItem> tasks
    ) {

        Set<Integer> iterationIds = iterations.stream()
                .filter(iteration ->
                        phase.equals(iteration.phase()))
                .map(Iteration::id)
                .collect(Collectors.toSet());

        List<TaskItem> phaseTasks = tasks.stream()
                .filter(task -> task.iterationId() != null
                        && iterationIds.contains(task.iterationId()))
                .toList();

        return new PlanGroup(
                phase,
                title,
                phaseTasks
        );
    }
}