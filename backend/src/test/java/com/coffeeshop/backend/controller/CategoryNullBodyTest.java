package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.ApiErrorResponse;
import com.coffeeshop.backend.exception.GlobalExceptionHandler;
import com.coffeeshop.backend.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CategoryNullBodyTest {

    private final CategoryController controller =
            new CategoryController(new CategoryService(null));
    private final GlobalExceptionHandler exceptionHandler =
            new GlobalExceptionHandler();

    @Test
    void postWithJsonNullBodyReturnsBadRequestEnvelope() {
        assertBadRequest(() -> controller.createCategory(null), "/api/categories");
    }

    @Test
    void putWithJsonNullBodyReturnsBadRequestEnvelope() {
        assertBadRequest(() -> controller.updateCategory(10L, null), "/api/categories/10");
    }

    private void assertBadRequest(Runnable endpointCall, String path) {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                endpointCall::run);
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleResponseStatus(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ApiErrorResponse body = response.getBody();
        assertNotNull(body);
        assertNotNull(body.timestamp());
        assertEquals(400, body.status());
        assertEquals("Bad Request", body.error());
        assertEquals("Du lieu danh muc khong hop le", body.message());
        assertEquals(path, body.path());
    }
}
