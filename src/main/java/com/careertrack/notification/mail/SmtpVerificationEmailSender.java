package com.careertrack.notification.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public final class SmtpVerificationEmailSender implements VerificationEmailSender {

    private static final EmailTemplate TEMPLATE = new EmailTemplate("verification-email.html");
    private static final String SUBJECT = "Aktivasi Akun CareerTrack";

    private final SmtpMailer mailer;

    public SmtpVerificationEmailSender(JavaMailSender mailSender,
                                       @Value("${careertrack.mail.from}") String senderAddress) {
        this.mailer = new SmtpMailer(mailSender, senderAddress);
    }

    @Override
    public void sendVerificationEmail(String recipientEmail, String recipientName,
                                      String verificationUrl, long expiresInHours) {
        String host = EmailLinks.requireBrowserSafe(verificationUrl);
        if (expiresInHours <= 0) {
            throw new IllegalArgumentException("Expiry must be positive");
        }

        String safeName = recipientName == null || recipientName.isBlank() ? "pengguna" : recipientName;
        String sender = mailer.senderAddress();
        String plainText = "Halo " + safeName + ",\n\n"
                + "Terima kasih sudah mendaftar di CareerTrack. Aktifkan akunmu melalui link berikut:\n"
                + verificationUrl + "\n\n"
                + "Link berlaku selama " + expiresInHours + " jam.\n\n"
                + "Cara memastikan email ini asli:\n"
                + "- Pengirimnya " + sender + "\n"
                + "- Link-nya membuka " + host + "\n"
                + "- Email ini tidak meminta password, kode OTP, atau pembayaran\n\n"
                + "Jika kamu tidak mendaftar, abaikan email ini.";

        String htmlText = TEMPLATE.render(Map.of(
                "name", safeName,
                "url", verificationUrl,
                "host", host,
                "sender", sender,
                "hours", Long.toString(expiresInHours)));

        mailer.send(recipientEmail, SUBJECT, plainText, htmlText);
    }
}
