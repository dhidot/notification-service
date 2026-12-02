package com.careertrack.notification.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public final class SmtpVerificationEmailSender implements VerificationEmailSender {

    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1", "[::1]");
    private static final String SENDER_NAME = "CareerTrack";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");
    private static final String TEMPLATE = loadTemplate();
    private static final String SUBJECT = "Aktivasi Akun CareerTrack";

    private final JavaMailSender mailSender;
    private final String senderAddress;

    public SmtpVerificationEmailSender(JavaMailSender mailSender,
                                       @Value("${careertrack.mail.from}") String senderAddress) {
        this.mailSender = mailSender;
        this.senderAddress = senderAddress;
    }

    @Override
    public void sendVerificationEmail(String recipientEmail, String recipientName,
                                      String verificationUrl, long expiresInHours) {
        requireBrowserSafeLink(verificationUrl);
        if (expiresInHours <= 0) {
            throw new IllegalArgumentException("Expiry must be positive");
        }

        String safeName = recipientName == null || recipientName.isBlank()
                ? "pengguna" : recipientName;
        String host = URI.create(verificationUrl).getHost();
        String plainText = "Halo " + safeName + ",\n\n"
                + "Terima kasih sudah mendaftar di CareerTrack. Aktifkan akunmu melalui link berikut:\n"
                + verificationUrl + "\n\n"
                + "Link berlaku selama " + expiresInHours + " jam.\n\n"
                + "Cara memastikan email ini asli:\n"
                + "- Pengirimnya " + senderAddress + "\n"
                + "- Link-nya membuka " + host + "\n"
                + "- Email ini tidak meminta password, kode OTP, atau pembayaran\n\n"
                + "Jika kamu tidak mendaftar, abaikan email ini.";

        String htmlText = render(Map.of(
                "name", safeName,
                "url", verificationUrl,
                "host", host,
                "sender", senderAddress,
                "hours", Long.toString(expiresInHours)));

        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true,
                    StandardCharsets.UTF_8.name());
            helper.setFrom(senderAddress, SENDER_NAME);
            helper.setTo(recipientEmail);
            helper.setSubject(SUBJECT);
            helper.setText(plainText, htmlText);
            mailSender.send(message);
        } catch (MessagingException | MailException | UnsupportedEncodingException exception) {
            // Do not log or propagate raw SMTP failures: they can contain message content.
            throw new EmailDeliveryException();
        }
    }

    /** Single pass, so text inside a value is never treated as another placeholder. */
    private static String render(Map<String, String> values) {
        return PLACEHOLDER.matcher(TEMPLATE).replaceAll(match ->
                Matcher.quoteReplacement(HtmlUtils.htmlEscape(values.get(match.group(1)))));
    }

    private static String loadTemplate() {
        try (InputStream input = SmtpVerificationEmailSender.class
                .getResourceAsStream("/templates/verification-email.html")) {
            if (input == null) {
                throw new IllegalStateException("Verification email template is missing");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static void requireBrowserSafeLink(String verificationUrl) {
        if (verificationUrl == null) {
            throw new IllegalArgumentException("Invalid verification URL");
        }
        try {
            URI uri = URI.create(verificationUrl);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean secure = scheme.equals("https");
            boolean localDev = scheme.equals("http") && LOCAL_HOSTS.contains(host);
            if (host.isEmpty() || uri.getRawUserInfo() != null || !(secure || localDev)) {
                throw new IllegalArgumentException("Invalid verification URL");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid verification URL");
        }
    }
}
