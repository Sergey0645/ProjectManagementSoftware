// Створює стратегію планування Kanban та опис представлення завдань у вигляді Kanban-дошки.
package com.projectmanagement.factory;

import com.projectmanagement.strategy.KanbanStrategy;
import com.projectmanagement.strategy.PlanningStrategy;

public class KanbanFactory implements PlanningFactory {

    @Override
    public PlanningStrategy createTaskBoard() {

        return new KanbanStrategy();
    }

    @Override
    public PlanningView createPlanningView() {

        return new KanbanPlanningView();
    }

    private static final class KanbanPlanningView
            implements PlanningView {

        @Override
        public ViewInfo describe() {

            return new ViewInfo(
                    "Kanban-дошка",
                    null,
                    true
            );
        }
    }
}