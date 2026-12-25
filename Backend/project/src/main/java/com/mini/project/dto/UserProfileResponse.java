package com.mini.project.dto;

import com.mini.project.entity.User;

public record UserProfileResponse(Long id, String name, String email, String role, boolean emailVerified) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(), user.getName(), user.getEmail(), user.getRole(), user.isEmailVerified()
        );
    }
}
