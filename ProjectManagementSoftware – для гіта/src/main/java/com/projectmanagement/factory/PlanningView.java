package com.projectmanagement.factory;

public interface PlanningView {

    record ViewInfo(
            String title,
            String iterationLabel,
            boolean supportsTaskStatusChange
    ) {
    }

    ViewInfo describe();
}