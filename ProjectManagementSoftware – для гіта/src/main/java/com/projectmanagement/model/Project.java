package com.projectmanagement.model;

public record Project(
        int id,
        String name,
        String description,
        String methodology,
        String status,
        Integer teamId,
        String startDate,
        String endDate
) {
}