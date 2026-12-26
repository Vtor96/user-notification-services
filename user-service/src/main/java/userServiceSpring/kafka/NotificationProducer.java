package userServiceSpring.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import userServiceSpring.event.UserEvent;

@Service
public class NotificationProducer {

    private static final Logger log = LoggerFactory.getLogger(NotificationProducer.class);

    private final KafkaTemplate<String, UserEvent> kafkaTemplate;
    private final String topic;

    public NotificationProducer(KafkaTemplate<String, UserEvent> kafkaTemplate,
                                @Value("${app.kafka.topic:user-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void send(UserEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    doSend(event);
                }
            });
        } else {
            doSend(event);
        }
    }

    private void doSend(UserEvent event) {
        kafkaTemplate.send(topic, event.email(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Не удалось отправить событие {} в Kafka: {}", event, ex.getMessage());
                    } else {
                        log.info("Событие {} отправлено, topic={}, offset={}",
                                event, topic, result.getRecordMetadata().offset());
                    }
                });
    }
}
