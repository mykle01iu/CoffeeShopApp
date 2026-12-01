package com.coffeeshop.backend.security;

import com.coffeeshop.backend.dto.ApiErrorResponse;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiErrorResponseWriterTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final ApiErrorResponseWriter writer =
            new ApiErrorResponseWriter(jsonMapper);

    @Test
    void writesUnauthorizedJsonForMissingOrInvalidAuthentication() throws Exception {
        MockHttpServletResponse response = write(HttpStatus.UNAUTHORIZED,
                "Can dang nhap de truy cap tai nguyen nay");

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        assertEquals(401, read(response).status());
    }

    @Test
    void writesForbiddenJsonForInsufficientRole() throws Exception {
        MockHttpServletResponse response = write(HttpStatus.FORBIDDEN,
                "Khong co quyen truy cap tai nguyen nay");

        assertEquals(403, response.getStatus());
        assertEquals(403, read(response).status());
        assertEquals("/api/admin/statistics", read(response).path());
    }

    private MockHttpServletResponse write(HttpStatus status, String message) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/admin/statistics");
        MockHttpServletResponse response = new MockHttpServletResponse();
        writer.write(request, response, status, message);
        return response;
    }

    private ApiErrorResponse read(MockHttpServletResponse response) throws Exception {
        return jsonMapper.readValue(response.getContentAsByteArray(), ApiErrorResponse.class);
    }
}
