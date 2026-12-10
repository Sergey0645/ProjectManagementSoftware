// Модель спринту або ітерації проєкту: назва, опис, фаза, дати та статус.
package com.projectmanagement.model;

public record Iteration(
        Integer id,
        Integer projectId,
        String name,
        String description,
        String phase,
        String startDate,
        String endDate,
        String status
) {
}