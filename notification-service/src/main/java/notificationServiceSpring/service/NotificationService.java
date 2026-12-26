package notificationServiceSpring.service;

import org.springframework.stereotype.Service;

import notificationServiceSpring.model.Notification;
import notificationServiceSpring.model.NotificationStatus;
import notificationServiceSpring.model.OperationType;
import notificationServiceSpring.repository.NotificationRepository;

@Service
public class NotificationService {

    private final EmailService emailService;
    private final NotificationRepository notificationRepository;

    public NotificationService(EmailService emailService,
                               NotificationRepository notificationRepository) {
        this.emailService = emailService;
        this.notificationRepository = notificationRepository;
    }

    public void send(String email, String operation) {
        OperationType type = OperationType.from(operation);

        String subject = switch (type) {
            case CREATED -> "Ваш аккаунт создан";
            case DELETED -> "Ваш аккаунт удалён";
        };
        String text = switch (type) {
            case CREATED -> "Здравствуйте! Ваш аккаунт на сайте был успешно создан.";
            case DELETED -> "Здравствуйте! Ваш аккаунт был удалён.";
        };

        Notification record = notificationRepository.save(new Notification(email, type));
        try {
            emailService.send(email, subject, text);
            record.setStatus(NotificationStatus.SENT);
        } catch (RuntimeException e) {
            record.setStatus(NotificationStatus.FAILED);
            throw e;
        } finally {
            notificationRepository.save(record);
        }
    }
}
