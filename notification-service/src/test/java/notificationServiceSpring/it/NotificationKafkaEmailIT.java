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
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import notificationServiceSpring.event.UserEvent;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = "user-events")
class NotificationKafkaEmailIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired
    private KafkaTemplate<String, UserEvent> kafkaTemplate;

    @BeforeEach
    void clearMailbox() {
        try {
            greenMail.purgeEmailFromAllMailboxes();
        } catch (FolderException e) {
            // ящики ещё не созданы (первый прогон) — чистить нечего
        }
    }

    private void awaitMessage(String expectedText) {
        Awaitility.await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            MimeMessage[] messages = greenMail.getReceivedMessages();
            assertThat(messages).hasSize(1);
            assertThat((String) messages[0].getContent()).isEqualTo(expectedText);
        });
    }

    @Test
    @DisplayName("Событие CREATED из Kafka приводит к письму о создании аккаунта")
    void createdEvent_sendsEmail() throws Exception {
        kafkaTemplate.send("user-events", "ivan@mail.ru", UserEvent.created("ivan@mail.ru"))
                .get(10, TimeUnit.SECONDS);

        awaitMessage("Здравствуйте! Ваш аккаунт на сайте был успешно создан.");
    }

    @Test
    @DisplayName("Событие DELETED из Kafka приводит к письму об удалении аккаунта")
    void deletedEvent_sendsEmail() throws Exception {
        kafkaTemplate.send("user-events", "ivan@mail.ru", UserEvent.deleted("ivan@mail.ru"))
                .get(10, TimeUnit.SECONDS);

        awaitMessage("Здравствуйте! Ваш аккаунт был удалён.");
    }
}
