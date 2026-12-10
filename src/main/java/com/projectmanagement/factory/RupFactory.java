// Створює стратегію планування RUP та опис представлення плану за фазами розроблення.
package com.projectmanagement.factory;

import com.projectmanagement.strategy.PlanningStrategy;
import com.projectmanagement.strategy.RupStrategy;

public class RupFactory implements PlanningFactory {

    @Override
    public PlanningStrategy createTaskBoard() {

        return new RupStrategy();
    }

    @Override
    public PlanningView createPlanningView() {

        return new RupPlanningView();
    }

    private static final class RupPlanningView
            implements PlanningView {

        @Override
        public ViewInfo describe() {

            return new ViewInfo(
                    "Фази RUP",
                    "Ітерація",
                    false
            );
        }
    }
}