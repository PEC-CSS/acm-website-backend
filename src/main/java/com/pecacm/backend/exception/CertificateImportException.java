package com.pecacm.backend.exception;

import lombok.Getter;

import java.util.List;

/**
 * Raised when a certificate CSV cannot be imported. Carries the individual
 * row-level validation errors so callers can show them to the user.
 */
@Getter
public class CertificateImportException extends RuntimeException {

    private final List<String> errors;

    public CertificateImportException(String message, List<String> errors) {
        super(errors.isEmpty() ? message : message + " " + String.join(" ", errors));
        this.errors = List.copyOf(errors);
    }
}
