package notificationServiceSpring.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import notificationServiceSpring.dto.NotificationRequestDto;
import notificationServiceSpring.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<Void> send(@Valid @RequestBody NotificationRequestDto dto) {
        notificationService.send(dto.email(), dto.operation());
        return ResponseEntity.accepted().build();
    }
}
