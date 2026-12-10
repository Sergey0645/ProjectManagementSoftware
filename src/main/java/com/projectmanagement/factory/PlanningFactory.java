// Спільний інтерфейс фабрик для створення стратегії планування та представлення плану.
package com.projectmanagement.factory;

import com.projectmanagement.strategy.PlanningStrategy;

public interface PlanningFactory {

    PlanningStrategy createTaskBoard();

    PlanningView createPlanningView();
}