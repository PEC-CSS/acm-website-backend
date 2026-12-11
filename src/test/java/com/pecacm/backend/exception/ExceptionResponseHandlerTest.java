package com.pecacm.backend.exception;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.response.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExceptionResponseHandlerTest {

    private final ExceptionResponseHandler handler = new ExceptionResponseHandler();

    @Test
    void unreadableBodySurfacesSetterRejectionMessage() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "JSON parse error", new IllegalArgumentException(ErrorConstants.EVENT_END_AFTER_START));

        ResponseEntity<ErrorResponse> response = handler.handleUnreadableBody(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(ErrorConstants.EVENT_END_AFTER_START, response.getBody().getMessage());
    }

    @Test
    void unreadableBodyFallsBackToGenericMessage() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "JSON parse error", new IllegalStateException("boom"));

        ResponseEntity<ErrorResponse> response = handler.handleUnreadableBody(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST.getReasonPhrase(), response.getBody().getMessage());
    }
}
