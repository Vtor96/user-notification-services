package userServiceSpring.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import userServiceSpring.dto.NotificationRequestDto;
import userServiceSpring.event.UserEvent;

@Service
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final RestClient restClient;

    public NotificationClient(RestClient.Builder builder,
                              @Value("${app.notification-service.url:http://localhost:8081}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public void sendDeletionNotification(String email) {
        try {
            restClient.post()
                    .uri("/api/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new NotificationRequestDto(email, UserEvent.DELETED))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Запрос на уведомление об удалении отправлен: {}", email);
        } catch (RestClientException e) {
            log.error("notification-service недоступен, уведомление для {} не отправлено: {}",
                    email, e.getMessage());
        }
    }
}
