// Модель облікового запису користувача: ім'я, електронна пошта, системна роль та стан облікового запису.
package com.projectmanagement.model;

import com.projectmanagement.security.UserRole;

public record UserAccount(
        int id,
        String fullName,
        String email,
        UserRole role,
        boolean active,
        boolean hasPassword
) {
}