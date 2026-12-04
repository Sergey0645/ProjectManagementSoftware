package com.projectmanagement.model;

public record SoftwareVersion(
        int id,
        int projectId,
        String versionNumber,
        String description,
        String releaseDate,
        String status,
        String projectName
) {
}