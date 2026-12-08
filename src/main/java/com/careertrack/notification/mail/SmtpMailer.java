package com.careertrack.notification.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/** Sends one email with an HTML part and a plain-text part, from CareerTrack. */
final class SmtpMailer {

    private static final String SENDER_NAME = "CareerTrack";

    private final JavaMailSender mailSender;
    private final String senderAddress;

    SmtpMailer(JavaMailSender mailSender, String senderAddress) {
        this.mailSender = mailSender;
        this.senderAddress = senderAddress;
    }

    String senderAddress() {
        return senderAddress;
    }

    void send(String recipientEmail, String subject, String plainText, String htmlText) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(senderAddress, SENDER_NAME);
            helper.setTo(recipientEmail);
            helper.setSubject(subject);
            helper.setText(plainText, htmlText);
            mailSender.send(message);
        } catch (MessagingException | MailException | UnsupportedEncodingException exception) {
            // Do not log or pass on raw SMTP errors: they can contain the message, and so the token.
            throw new EmailDeliveryException();
        }
    }
}
