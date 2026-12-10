// Модель збереженого файла: назва, шлях, розмір, дата завантаження та ідентифікатор пов'язаного об'єкта.
package com.projectmanagement.model;

public record StoredFile(
        int id,
        int parentId,
        String fileName,
        String filePath,
        long fileSize,
        String uploadedAt
) {
}