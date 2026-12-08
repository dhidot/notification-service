package com.careertrack.notification.mail;

import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** An HTML email from src/main/resources/templates, with {{name}} placeholders. */
final class EmailTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");

    private final String html;

    EmailTemplate(String fileName) {
        try (InputStream input = EmailTemplate.class.getResourceAsStream("/templates/" + fileName)) {
            if (input == null) {
                throw new IllegalStateException("Email template is missing: " + fileName);
            }
            this.html = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Escapes every value. Single pass, so text inside a value is never read as a placeholder. */
    String render(Map<String, String> values) {
        return PLACEHOLDER.matcher(html).replaceAll(match ->
                Matcher.quoteReplacement(HtmlUtils.htmlEscape(values.get(match.group(1)))));
    }
}
