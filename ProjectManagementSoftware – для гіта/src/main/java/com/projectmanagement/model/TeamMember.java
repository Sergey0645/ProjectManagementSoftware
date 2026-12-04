package com.projectmanagement.model;

public record TeamMember(
        int teamId,
        int userId,
        String fullName,
        String email,
        String memberRole
) {
}