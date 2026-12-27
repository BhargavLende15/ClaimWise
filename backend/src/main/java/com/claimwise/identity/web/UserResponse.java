package com.claimwise.identity.web;

import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        RoleName role,
        boolean enabled,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole().getName(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
