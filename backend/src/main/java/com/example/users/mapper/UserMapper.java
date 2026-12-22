package com.example.users.mapper;

import com.example.users.domain.User;
import com.example.users.dto.UserRequest;
import com.example.users.dto.UserResponse;
import com.example.users.dto.UserUpdateRequest;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toEntity(UserRequest request, String normalizedEmail, String passwordHash) {
        return new User(request.name().trim(), normalizedEmail, passwordHash);
    }

    public void updateEntity(User user, UserUpdateRequest request, String normalizedEmail, String newPasswordHash) {
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        if (newPasswordHash != null) {
            user.setPasswordHash(newPasswordHash);
        }
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
