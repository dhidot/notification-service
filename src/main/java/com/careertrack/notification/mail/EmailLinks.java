package com.careertrack.notification.mail;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

/** Links in emails must open a real web page: https, or http on localhost for Mailpit. */
final class EmailLinks {

    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1", "[::1]");

    private EmailLinks() {
    }

    /** Returns the link's host, or throws if the link is not safe to put in an email. */
    static String requireBrowserSafe(String url) {
        if (url == null) {
            throw new IllegalArgumentException("Invalid link");
        }
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean secure = scheme.equals("https");
            boolean localDev = scheme.equals("http") && LOCAL_HOSTS.contains(host);
            if (host.isEmpty() || uri.getRawUserInfo() != null || !(secure || localDev)) {
                throw new IllegalArgumentException("Invalid link");
            }
            return uri.getHost();
        } catch (IllegalArgumentException exception) {
            // The message of URI's own error may repeat the link, which can hold a token.
            throw new IllegalArgumentException("Invalid link");
        }
    }
}
