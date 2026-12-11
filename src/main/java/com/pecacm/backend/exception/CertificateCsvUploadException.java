package com.pecacm.backend.exception;

public class CertificateCsvUploadException extends RuntimeException {

    public CertificateCsvUploadException(Throwable cause) {
        super("Error processing CSV upload", cause);
    }
}
