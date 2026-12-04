package com.projectmanagement.security;

public record AuthenticatedUser(
        int id,
        String fullName,
        String email,
        UserRole role
) {
}