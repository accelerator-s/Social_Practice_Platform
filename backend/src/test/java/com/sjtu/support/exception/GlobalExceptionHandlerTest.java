package com.sjtu.support.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.support.web.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handlesDataIntegrityWithoutLeakingDetails() {
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrity(
            new DataIntegrityViolationException("column secret too long")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("INVALID_PAYLOAD");
        assertThat(response.getBody().message()).doesNotContain("secret");
    }

    @Test
    void handlesUnexpectedExceptionWithoutLeakingDetails() {
        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(new RuntimeException("boom"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("INTERNAL_ERROR");
        assertThat(response.getBody().message()).doesNotContain("boom", "RuntimeException");
    }
}
