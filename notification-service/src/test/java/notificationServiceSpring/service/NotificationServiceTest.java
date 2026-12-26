package notificationServiceSpring.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import notificationServiceSpring.exception.UnknownOperationException;
import notificationServiceSpring.model.Notification;
import notificationServiceSpring.model.NotificationStatus;
import notificationServiceSpring.repository.NotificationRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private EmailService emailService;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    @DisplayName("CREATED: текст про успешное создание, статус SENT")
    void created_buildsCreationText() {
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        notificationService.send("ivan@mail.ru", "CREATED");

        verify(emailService).send("ivan@mail.ru", "Ваш аккаунт создан",
                "Здравствуйте! Ваш аккаунт на сайте был успешно создан.");
        verify(emailService, only()).send(any(), any(), any());

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(1).getStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    @DisplayName("DELETED: текст про удаление, статус SENT")
    void deleted_buildsDeletionText() {
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        notificationService.send("ivan@mail.ru", "DELETED");

        verify(emailService).send("ivan@mail.ru", "Ваш аккаунт удалён",
                "Здравствуйте! Ваш аккаунт был удалён.");
    }

    @Test
    @DisplayName("Неизвестная операция — исключение, письмо и запись в журнал не создаются")
    void unknownOperation_throws() {
        assertThatThrownBy(() -> notificationService.send("ivan@mail.ru", "UPDATED"))
                .isInstanceOf(UnknownOperationException.class);

        verifyNoInteractions(emailService);
        verifyNoInteractions(notificationRepository);
    }

    @Test
    @DisplayName("Ошибка отправки — статус FAILED, исключение пробрасывается")
    void sendFails_marksFailedAndRethrows() {
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("SMTP недоступен"))
                .when(emailService).send(any(), any(), any());

        assertThatThrownBy(() -> notificationService.send("ivan@mail.ru", "CREATED"))
                .isInstanceOf(RuntimeException.class);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(1).getStatus()).isEqualTo(NotificationStatus.FAILED);
    }
}
