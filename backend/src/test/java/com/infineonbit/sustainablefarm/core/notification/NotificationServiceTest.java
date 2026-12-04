package com.infineonbit.sustainablefarm.core.notification;

import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    @Test
    void smtpImplementer_sendsThroughJavaMailSender() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(
                new MimeMessage(jakarta.mail.Session.getInstance(new Properties())));
        SmtpNotificationServiceImpl service = new SmtpNotificationServiceImpl(
                mailSender, "visits@sustainable-farm.local");

        assertThat(service.send("lucas@example.com", "Rappel", "<p>Demain</p>")).isTrue();

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void smtpImplementer_reportsDeliveryFailure() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(
                new MimeMessage(jakarta.mail.Session.getInstance(new Properties())));
        org.mockito.Mockito.doThrow(new RuntimeException("connection refused"))
                .when(mailSender).send(any(MimeMessage.class));
        SmtpNotificationServiceImpl service = new SmtpNotificationServiceImpl(
                mailSender, "visits@sustainable-farm.local");

        assertThat(service.send("lucas@example.com", "Rappel", "<p>Demain</p>")).isFalse();
    }

    @Test
    void smtpImplementer_sendsTheBrandedLayout_withItsLogo_aTextVersion_andTheSenderName() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(
                new MimeMessage(jakarta.mail.Session.getInstance(new Properties())));
        SmtpNotificationServiceImpl service = new SmtpNotificationServiceImpl(mailSender, "no-reply@farm.demo");
        String html = EmailLayout.of(EmailLayout.Lang.EN).title("Welcome").paragraph("Hello Awa,")
                .button("Choose my password", "https://farm.example/invitation/abc").build();

        assertThat(service.send("awa@example.com", "Sustainable Farm: your account", html)).isTrue();

        org.mockito.ArgumentCaptor<MimeMessage> sent = forClass(MimeMessage.class);
        verify(mailSender).send(sent.capture());
        MimeMessage message = sent.getValue();
        message.saveChanges();
        java.io.ByteArrayOutputStream raw = new java.io.ByteArrayOutputStream();
        message.writeTo(raw);
        String mime = raw.toString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(message.getFrom()[0].toString()).isEqualTo("Sustainable Farm <no-reply@farm.demo>");
        assertThat(mime).contains("Content-ID: <" + EmailLayout.LOGO_CID + ">")
                .contains("text/plain").contains("text/html");
    }

    @Test
    void plainText_keepsTheWordsAndTheLinks() {
        String html = EmailLayout.of(EmailLayout.Lang.EN).preheader("hidden preview").title("Welcome")
                .paragraph("Hello Awa & co,").button("Choose my password", "https://farm.example/i/abc").build();

        String text = SmtpNotificationServiceImpl.plainText(html);

        assertThat(text).contains("Welcome").contains("Hello Awa & co,")
                .contains("Choose my password (https://farm.example/i/abc)")
                .doesNotContain("<").doesNotContain("hidden preview");
    }

    @Test
    void consoleImplementer_reportsSuccess() {
        ConsoleNotificationServiceImpl service = new ConsoleNotificationServiceImpl();

        assertThat(service.send("lucas@example.com", "Rappel", "<p>Demain</p>")).isTrue();
    }
}