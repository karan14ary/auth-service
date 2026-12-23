package com.example.authservice.auth.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordPolicyValidatorTest {

    private final PasswordPolicyValidator validator = new PasswordPolicyValidator();

    @Test
    void acceptsPasswordWithThreeCharacterClassesWithinByteLimit() {
        assertTrue(validator.isValid("Strong!Passphrase42", null));
    }

    @Test
    void rejectsPasswordWithTooFewCharacterClasses() {
        assertFalse(validator.isValid("alllowercaseword", null));
    }

    @Test
    void rejectsPasswordExceedingBcryptUtf8ByteLimit() {
        assertFalse(validator.isValid("Ä".repeat(37) + "a1!", null));
    }
}
