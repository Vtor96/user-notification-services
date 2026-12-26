package notificationServiceSpring.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage((Session) null));
        emailService = new EmailService(mailSender, "no-reply@vashsite.ru");
    }

    @Test
    @DisplayName("send: формирует письмо с from, to, темой и текстом")
    void send_buildsCorrectMessage() throws Exception {
        emailService.send("ivan@mail.ru", "Тема", "Текст письма");

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());

        MimeMessage sent = captor.getValue();
        sent.saveChanges();

        assertThat(sent.getAllRecipients()[0].toString()).isEqualTo("ivan@mail.ru");
        assertThat(sent.getFrom()[0].toString()).isEqualTo("no-reply@vashsite.ru");
        assertThat(sent.getSubject()).isEqualTo("Тема");
        assertThat((String) sent.getContent()).isEqualTo("Текст письма");
    }
}
