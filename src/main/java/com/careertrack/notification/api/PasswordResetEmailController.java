package com.careertrack.notification.api;

import com.careertrack.notification.mail.PasswordResetEmailSender;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/notifications")
public final class PasswordResetEmailController {

    private final PasswordResetEmailSender emailSender;

    public PasswordResetEmailController(PasswordResetEmailSender emailSender) {
        this.emailSender = emailSender;
    }

    @PostMapping("/password-reset")
    public ResponseEntity<Void> sendPasswordResetEmail(@Valid @RequestBody PasswordResetEmailRequest request) {
        emailSender.sendPasswordResetEmail(
                request.recipientEmail(),
                request.recipientName(),
                request.resetUrl(),
                request.expiresInMinutes());
        // SMTP accepted the message. This does NOT guarantee inbox delivery.
        return ResponseEntity.noContent().build();
    }
}
