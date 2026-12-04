package com.projectmanagement.model;

import java.util.List;

public record Requirement(
        int id,
        int projectId,
        String title,
        String description,
        String priority,
        String status,
        String projectName,
        List<Integer> taskIds
) {
}