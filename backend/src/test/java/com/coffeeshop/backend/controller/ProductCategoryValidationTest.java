package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.CategoryRequest;
import com.coffeeshop.backend.dto.ProductRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductCategoryValidationTest {
    private static jakarta.validation.ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void productRejectsNameLongerThanColumnLimit() {
        ProductRequest request = product("x".repeat(256), "Description", "10.00", "COFFEE");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void productRejectsNegativePrice() {
        ProductRequest request = product("Coffee", "Description", "-1.00", "COFFEE");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void productRejectsDescriptionExceedingMysqlTextByteLimit() {
        ProductRequest request = product("Coffee", "x".repeat(65_536), "10.00", "COFFEE");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void productRejectsMissingRequiredField() {
        ProductRequest request = product("Coffee", null, null, "COFFEE");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void categoryRejectsNameLongerThanColumnLimit() {
        CategoryRequest request = new CategoryRequest("COFFEE", "x".repeat(256), null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void categoryRejectsDescriptionExceedingMysqlTextByteLimit() {
        CategoryRequest request = new CategoryRequest("COFFEE", "Coffee",
                "x".repeat(65_536), null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void categoryRejectsMissingRequiredCode() {
        CategoryRequest request = new CategoryRequest(null, "Coffee", null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validRequestsKeepOptionalAvailabilityAndDescription() {
        ProductRequest product = product("Coffee", null, "10.00", "COFFEE");
        CategoryRequest category = new CategoryRequest("COFFEE", "Coffee", null, null);

        assertTrue(validator.validate(product).isEmpty());
        assertTrue(validator.validate(category).isEmpty());
    }

    private static ProductRequest product(String name, String description,
                                          String price, String category) {
        return new ProductRequest(name, description,
                price == null ? null : new BigDecimal(price), null, category, null);
    }
}
