package com.coffeeshop.backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

public class TextColumnValidator implements ConstraintValidator<TextColumn, String> {
    private static final int MYSQL_TEXT_MAX_BYTES = 65_535;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null
                || value.getBytes(StandardCharsets.UTF_8).length <= MYSQL_TEXT_MAX_BYTES;
    }
}
