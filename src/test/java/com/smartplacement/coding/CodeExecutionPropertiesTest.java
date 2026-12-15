package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

class CodeExecutionPropertiesTest {

    @Test
    void defaultsRunTimeoutToPistonLimitAndRejectsLargerValues() {
        ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory();
        try {
            Validator validator = validatorFactory.getValidator();
            CodeExecutionProperties properties = new CodeExecutionProperties();

            assertTrue(properties.isEnabled());
            assertEquals(3_000, properties.getRunTimeoutMs());
            assertTrue(validator.validate(properties).isEmpty());

            properties.setRunTimeoutMs(3_001);
            assertFalse(validator.validate(properties).isEmpty());
        } finally {
            validatorFactory.close();
        }
    }
}
