package com.pecacm.backend.util;

import com.pecacm.backend.exception.AcmException;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.net.URISyntaxException;

public final class RequestUtils {

    private RequestUtils() {
    }

    public static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new AcmException(field + " is required", HttpStatus.BAD_REQUEST);
        }
        return value.trim();
    }

    /* Links end up in anchor tags on the frontend, so schemes like javascript: must be rejected */
    public static String requireHttpUrl(String value, String field) {
        String url = requireText(value, field);
        try {
            URI uri = new URI(url);
            if (("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())) && uri.getHost() != null) {
                return url;
            }
        } catch (URISyntaxException ignored) {
            // reported below
        }
        throw new AcmException(field + " must be a valid http(s) URL", HttpStatus.BAD_REQUEST);
    }
}
