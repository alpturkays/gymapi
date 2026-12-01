package com.virtua.gym.auth.security;

import com.virtua.gym.auth.entity.Role;
import com.virtua.gym.common.exception.ForbiddenException;

public record AuthenticatedUser(Long id, Role role) {

    public void requireRole(Role requiredRole) {
        if (this.role != requiredRole) {
            throw new ForbiddenException("You are not allowed to perform this action.");
        }
    }
}
