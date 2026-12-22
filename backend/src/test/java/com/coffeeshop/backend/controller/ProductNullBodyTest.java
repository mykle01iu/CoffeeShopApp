package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.ApiErrorResponse;
import com.coffeeshop.backend.exception.GlobalExceptionHandler;
import com.coffeeshop.backend.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProductNullBodyTest {
    private final ProductController controller =
            new ProductController(new ProductService(null, null), null, null, null);
    private final GlobalExceptionHandler exceptionHandler =
            new GlobalExceptionHandler();

    @Test
    void postWithJsonNullBodyReturnsBadRequestEnvelope() {
        assertBadRequest(() -> controller.createProduct(null), "/api/products");
    }

    @Test
    void putWithJsonNullBodyReturnsBadRequestEnvelope() {
        assertBadRequest(() -> controller.updateProduct(10L, null), "/api/products/10");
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
        assertEquals(400, body.status());
        assertEquals("Bad Request", body.error());
        assertEquals(path, body.path());
    }
}
