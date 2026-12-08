package com.careertrack.notification.mail;

public interface PasswordResetEmailSender {

    void sendPasswordResetEmail(String recipientEmail, String recipientName,
                                String resetUrl, long expiresInMinutes);
}
