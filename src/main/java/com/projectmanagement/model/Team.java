// Модель команди, яка містить її ідентифікатор, назву та опис.
package com.projectmanagement.model;

public record Team(
        int id,
        String name,
        String description
) {
}