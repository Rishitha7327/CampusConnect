package com.campusconnect.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import com.campusconnect.reference.enums.Role;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RegistrationRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void acceptsValidFieldsAndTwelveCharacterPassword() {
        RegistrationRequest request = new RegistrationRequest(
                "Test Student", "student@example.test", "twelve-chars", null, Role.STUDENT);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsMissingFieldsInvalidEmailAndShortPassword() {
        RegistrationRequest request = new RegistrationRequest(
                " ", "not-an-email", "short", null, null);

        Set<ConstraintViolation<RegistrationRequest>> violations = validator.validate(request);

        assertThat(violations)
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name", "email", "password", "requestedRole");
    }
}
