package com.coffeeshop.backend.exception;

import com.coffeeshop.backend.controller.AuthController;
import com.coffeeshop.backend.dto.ApiErrorResponse;
import com.coffeeshop.backend.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.core.MethodParameter;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void invalidValidatedRequestReturnsConsistentBadRequest() throws Exception {
        LoginRequest body = new LoginRequest();
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(body, "loginRequest");
        bindingResult.addError(new FieldError(
                "loginRequest", "email", null, false, null, null,
                "Email khong hop le"));
        Method loginMethod = AuthController.class.getMethod("login", LoginRequest.class);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                new MethodParameter(loginMethod, 0), bindingResult);

        ResponseEntity<ApiErrorResponse> response = handler.handleValidationError(
                exception, request("/api/auth/login"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertErrorShape(response.getBody(), 400, "Bad Request",
                "Email khong hop le", "/api/auth/login");
    }

    @Test
    void responseStatusExceptionPreservesItsStatus() {
        ResponseEntity<ApiErrorResponse> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"),
                request("/api/products/999"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertErrorShape(response.getBody(), 404, "Not Found",
                "Not found", "/api/products/999");
    }

    @Test
    void unexpectedExceptionReturnsGenericInternalServerError() {
        ResponseEntity<ApiErrorResponse> response = handler.handleUnexpectedError(
                new IllegalStateException("database password and stack details"),
                request("/api/auth/login"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertErrorShape(response.getBody(), 500, "Internal Server Error",
                "Loi he thong. Vui long thu lai sau.", "/api/auth/login");
        org.junit.jupiter.api.Assertions.assertFalse(
                response.getBody().message().contains("database"));
    }

    private static MockHttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        return request;
    }

    private static void assertErrorShape(ApiErrorResponse body, int status,
                                         String error, String message, String path) {
        assertNotNull(body);
        assertNotNull(body.timestamp());
        assertEquals(status, body.status());
        assertEquals(error, body.error());
        assertEquals(message, body.message());
        assertEquals(path, body.path());
    }
}
