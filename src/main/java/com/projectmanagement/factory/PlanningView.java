// Інтерфейс, який визначає інформацію про спосіб представлення плану проєкту в інтерфейсі.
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