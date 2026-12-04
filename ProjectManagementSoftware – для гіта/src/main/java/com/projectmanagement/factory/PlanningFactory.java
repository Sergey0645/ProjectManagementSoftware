package com.projectmanagement.factory;

import com.projectmanagement.strategy.PlanningStrategy;

public interface PlanningFactory {

    PlanningStrategy createTaskBoard();

    PlanningView createPlanningView();
}