package com.careertrack.notification.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public final class SmtpPasswordResetEmailSender implements PasswordResetEmailSender {

    private static final EmailTemplate TEMPLATE = new EmailTemplate("password-reset-email.html");
    private static final String SUBJECT = "Reset Password CareerTrack";

    private final SmtpMailer mailer;

    public SmtpPasswordResetEmailSender(JavaMailSender mailSender,
                                        @Value("${careertrack.mail.from}") String senderAddress) {
        this.mailer = new SmtpMailer(mailSender, senderAddress);
    }

    @Override
    public void sendPasswordResetEmail(String recipientEmail, String recipientName,
                                       String resetUrl, long expiresInMinutes) {
        String host = EmailLinks.requireBrowserSafe(resetUrl);
        if (expiresInMinutes <= 0) {
            throw new IllegalArgumentException("Expiry must be positive");
        }

        String safeName = recipientName == null || recipientName.isBlank() ? "pengguna" : recipientName;
        String sender = mailer.senderAddress();
        String plainText = "Halo " + safeName + ",\n\n"
                + "Ada permintaan untuk mengganti password akun CareerTrack-mu. "
                + "Buat password baru melalui link berikut:\n"
                + resetUrl + "\n\n"
                + "Link berlaku selama " + expiresInMinutes + " menit dan hanya bisa dipakai sekali.\n\n"
                + "Cara memastikan email ini asli:\n"
                + "- Pengirimnya " + sender + "\n"
                + "- Link-nya membuka " + host + "\n"
                + "- Kami tidak pernah meminta password lama, kode OTP, atau pembayaran lewat email\n\n"
                + "Bukan kamu yang meminta? Abaikan email ini. Password-mu tidak berubah.";

        String htmlText = TEMPLATE.render(Map.of(
                "name", safeName,
                "url", resetUrl,
                "host", host,
                "sender", sender,
                "minutes", Long.toString(expiresInMinutes)));

        mailer.send(recipientEmail, SUBJECT, plainText, htmlText);
    }
}
