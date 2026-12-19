package userServiceSpring.dto;

import userServiceSpring.model.User;

import java.time.LocalDateTime;

public record UserResponseDto(Long id, String name, String email, Integer age, LocalDateTime createdAt) {

    public static UserResponseDto from(User user) {
        return new UserResponseDto(user.getId(), user.getName(),
                user.getEmail(), user.getAge(), user.getCreatedAt());
    }
}
