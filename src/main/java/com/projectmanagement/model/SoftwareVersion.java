// Модель версії програмного забезпечення: номер версії, опис, дата випуску та статус.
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