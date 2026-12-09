package com.campusconnect.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void applicationExceptionUsesItsHttpStatusAndCode() {
        ResponseEntity<?> response = handler.handleApiException(
                new ResourceNotFoundException("STUDENT_NOT_FOUND", "Student was not found."));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).extracting("code").isEqualTo("STUDENT_NOT_FOUND");
    }

    @Test
    void validationErrorsAreReturnedAsFieldDetails() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "must be valid"));

        ResponseEntity<?> response = handler.handleBindException(new BindException(bindingResult));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).extracting("code").isEqualTo("VALIDATION_FAILED");
        assertThat(response.getBody()).extracting("details").isEqualTo(Map.of("email", "must be valid"));
    }

    @Test
    void unexpectedErrorsDoNotExposeInternalMessages() {
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/api/v1/test");
        ResponseEntity<?> response = handler.handleUnexpectedException(
                new IllegalStateException("sensitive internal detail"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).extracting("message").isEqualTo("An unexpected error occurred.");
    }

    @Test
    void frameworkHttpErrorsKeepTheirStatusWithoutExposingDetails() {
        ResponseEntity<?> response = handler.handleHttpError(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "sensitive internal detail"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).extracting("message")
                .isEqualTo("The request could not be completed.");
    }

    @Test
    void missingResourceReturnsNotFoundWithAnActionableMessage() {
        ResponseEntity<?> response = handler.handleNoResourceFound(
                new NoResourceFoundException(
                        HttpMethod.GET,
                        "/api/v1/admin/students",
                        "/api/v1/admin/students"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).extracting("code").isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(response.getBody()).extracting("message")
                .isEqualTo("The requested resource was not found.");
    }

    @Test
    void oversizedUploadsReturnAClientErrorInsteadOfAnInternalError() {
        ResponseEntity<?> response = handler.handleMaxUploadSizeExceeded(
                new MaxUploadSizeExceededException(5 * 1024 * 1024));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(response.getBody()).extracting("code").isEqualTo("UPLOAD_TOO_LARGE");
    }
}
