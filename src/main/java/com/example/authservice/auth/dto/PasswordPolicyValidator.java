package com.example.authservice.auth.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

public class PasswordPolicyValidator implements ConstraintValidator<PasswordPolicy, String> {

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return true;
        }
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;
        if (byteLength < 12 || byteLength > 72) {
            return false;
        }

        boolean lowercase = false;
        boolean uppercase = false;
        boolean digit = false;
        boolean special = false;
        for (int offset = 0; offset < password.length();) {
            int codePoint = password.codePointAt(offset);
            lowercase |= Character.isLowerCase(codePoint);
            uppercase |= Character.isUpperCase(codePoint);
            digit |= Character.isDigit(codePoint);
            special |= !Character.isLetterOrDigit(codePoint);
            offset += Character.charCount(codePoint);
        }
        int classes = (lowercase ? 1 : 0) + (uppercase ? 1 : 0) + (digit ? 1 : 0) + (special ? 1 : 0);
        return classes >= 3;
    }
}
