package notificationServiceSpring.it;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.store.FolderException;
import com.icegreen.greenmail.util.ServerSetupTest;

import jakarta.mail.internet.MimeMessage;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import notificationServiceSpring.dto.NotificationRequestDto;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EmbeddedKafka(partitions = 1, topics = "user-events")
class NotificationApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void clearMailbox() {
        try {
            greenMail.purgeEmailFromAllMailboxes();
        } catch (FolderException e) {
            // ящики ещё не созданы (первый прогон) — чистить нечего
        }
    }

    @Test
    @DisplayName("POST /api/notifications (CREATED): 202 и письмо в ящике")
    void sendCreated_sendsEmail() {
        ResponseEntity<Void> response = restTemplate.postForEntity("/api/notifications",
                new NotificationRequestDto("user@mail.ru", "CREATED"), Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        Awaitility.await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            MimeMessage[] messages = greenMail.getReceivedMessages();
            assertThat(messages).hasSize(1);
            assertThat((String) messages[0].getContent())
                    .isEqualTo("Здравствуйте! Ваш аккаунт на сайте был успешно создан.");
            assertThat(messages[0].getAllRecipients()[0].toString()).isEqualTo("user@mail.ru");
        });
    }

    @Test
    @DisplayName("POST /api/notifications (DELETED): 202 и письмо об удалении")
    void sendDeleted_sendsEmail() {
        ResponseEntity<Void> response = restTemplate.postForEntity("/api/notifications",
                new NotificationRequestDto("user@mail.ru", "DELETED"), Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        Awaitility.await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            MimeMessage[] messages = greenMail.getReceivedMessages();
            assertThat(messages).hasSize(1);
            assertThat((String) messages[0].getContent())
                    .isEqualTo("Здравствуйте! Ваш аккаунт был удалён.");
        });
    }

    @Test
    @DisplayName("POST /api/notifications: неизвестная операция — 400, письма нет")
    void unknownOperation_returns400WithoutEmail() {
        ResponseEntity<String> response = restTemplate.postForEntity("/api/notifications",
                new NotificationRequestDto("user@mail.ru", "UPDATED"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(greenMail.getReceivedMessages()).isEmpty();
    }
}
