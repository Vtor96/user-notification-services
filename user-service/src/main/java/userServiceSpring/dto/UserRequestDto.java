package userServiceSpring.dto;

import jakarta.validation.constraints.*;

import userServiceSpring.validation.ValidAge;
import userServiceSpring.validation.ValidName;

public record UserRequestDto(

        @NotBlank(message = "Имя не может быть пустым")
        @Size(max = 100, message = "Имя не длиннее 100 символов")
        @ValidName
        String name,

        @NotBlank(message = "Email не может быть пустым")
        @Email(message = "Некорректный email")
        @Size(max = 150, message = "Email не длиннее 150 символов")
        String email,

        @ValidAge
        Integer age) {
}
