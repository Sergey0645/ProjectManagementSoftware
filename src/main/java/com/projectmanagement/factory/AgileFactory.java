// Створює стратегію планування Agile та опис відповідного представлення плану зі спринтами.
package com.projectmanagement.factory;

import com.projectmanagement.strategy.AgileStrategy;
import com.projectmanagement.strategy.PlanningStrategy;

public class AgileFactory implements PlanningFactory {

    @Override
    public PlanningStrategy createTaskBoard() {

        return new AgileStrategy();
    }

    @Override
    public PlanningView createPlanningView() {

        return new AgilePlanningView();
    }

    private static final class AgilePlanningView
            implements PlanningView {

        @Override
        public ViewInfo describe() {

            return new ViewInfo(
                    "Спринти Agile",
                    "Спринт",
                    false
            );
        }
    }
}