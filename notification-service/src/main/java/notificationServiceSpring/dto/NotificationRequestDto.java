package notificationServiceSpring.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record NotificationRequestDto(

        @NotBlank(message = "Email не может быть пустым")
        @Email(message = "Некорректный email")
        String email,

        @NotBlank(message = "Операция не может быть пустой")
        String operation) {
}
