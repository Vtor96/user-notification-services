package notificationServiceSpring.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import notificationServiceSpring.event.UserEvent;
import notificationServiceSpring.service.NotificationService;

@Component
public class UserEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(UserEventConsumer.class);

    private final NotificationService notificationService;

    public UserEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${app.kafka.topic:user-events}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void handle(UserEvent event) {
        log.info("Получено событие из Kafka: {}", event);
        notificationService.send(event.email(), event.operation());
    }
}
