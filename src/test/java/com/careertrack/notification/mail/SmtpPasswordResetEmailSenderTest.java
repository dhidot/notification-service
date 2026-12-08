package com.careertrack.notification.mail;

import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SmtpPasswordResetEmailSenderTest {

    private static final String URL = "https://careertrack.example/reset-password#token=abc&x=1";

    private JavaMailSender mailSender;
    private SmtpPasswordResetEmailSender service;
    private MimeMessage message;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        service = new SmtpPasswordResetEmailSender(mailSender, "no-reply@careertrack.test");
        message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
    }

    @Test
    void sendsResetEmailWithLinkExpiryAndTrustDetails() throws Exception {
        service.sendPasswordResetEmail("user@example.test", "Career User", URL, 30);

        verify(mailSender).send(message);
        message.saveChanges();
        assertEquals("Reset Password CareerTrack", message.getSubject());
        assertEquals("user@example.test", message.getAllRecipients()[0].toString());
        assertEquals("CareerTrack <no-reply@careertrack.test>", message.getFrom()[0].toString());

        String html = findContent(message, "text/html");
        String plain = findContent(message, "text/plain");
        assertTrue(html.contains("href=\"https://careertrack.example/reset-password#token=abc&amp;x=1\""));
        assertTrue(plain.contains(URL));
        for (String body : new String[]{html, plain}) {
            assertTrue(body.contains("30 menit"));
            assertTrue(body.contains("no-reply@careertrack.test"));
            assertTrue(body.contains("careertrack.example"));
        }
        assertFalse(html.contains("{{"));
    }

    @Test
    void escapesTheName() throws Exception {
        service.sendPasswordResetEmail("user@example.test", "<b>{{url}}</b>", URL, 30);
        message.saveChanges();

        String html = findContent(message, "text/html");
        assertTrue(html.contains("<strong>&lt;b&gt;{{url}}&lt;/b&gt;</strong>"));
        assertFalse(html.contains("<b>"));
    }

    @Test
    void usesNeutralGreetingWithoutName() throws Exception {
        service.sendPasswordResetEmail("user@example.test", null, URL, 30);
        message.saveChanges();

        assertTrue(findContent(message, "text/plain").startsWith("Halo pengguna,"));
    }

    @Test
    void rejectsUnsafeLinksAndBadExpiryWithoutSending() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sendPasswordResetEmail("a@example.test", "A", "javascript:alert(1)", 30));
        assertThrows(IllegalArgumentException.class,
                () -> service.sendPasswordResetEmail("a@example.test", "A", "http://evil.example/reset", 30));
        assertThrows(IllegalArgumentException.class,
                () -> service.sendPasswordResetEmail("a@example.test", "A", "https://user@evil.example/", 30));
        assertThrows(IllegalArgumentException.class,
                () -> service.sendPasswordResetEmail("a@example.test", "A", URL, 0));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void hidesSmtpErrorWhichMayContainTheToken() {
        doThrow(new MailSendException("SMTP error with token: secret-token"))
                .when(mailSender).send(any(MimeMessage.class));

        EmailDeliveryException failure = assertThrows(EmailDeliveryException.class,
                () -> service.sendPasswordResetEmail("a@example.test", "A",
                        "https://careertrack.example/reset-password#token=secret-token", 30));

        assertFalse(failure.getMessage().contains("secret-token"));
        assertNull(failure.getCause());
    }

    private static String findContent(Part part, String type) throws Exception {
        Object content = part.getContent();
        if (content instanceof Multipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                String found = findContent(multipart.getBodyPart(i), type);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        return part.isMimeType(type) && content instanceof String text ? text : null;
    }
}
