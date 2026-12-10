// Модель автентифікованого користувача, яка містить його основні дані та системну роль.
package com.projectmanagement.security;

public record AuthenticatedUser(
        int id,
        String fullName,
        String email,
        UserRole role
) {
}