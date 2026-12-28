
package com.coffeeshop.backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import com.coffeeshop.backend.dto.ApiErrorResponse;
import com.coffeeshop.backend.dto.OrderQuoteErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(OrderQuoteException.class)
    public ResponseEntity<OrderQuoteErrorResponse> handleOrderQuote(OrderQuoteException ex,
                                                                   HttpServletRequest request) {
        ApiErrorResponse error = ApiErrorResponse.of(HttpStatus.CONFLICT, ex.getMessage(), request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new OrderQuoteErrorResponse(
                error.timestamp(), error.status(), error.error(), error.message(), error.path(),
                ex.getCode(), ex.getQuote()));
    }

    // Xu ly loi nghiep vu: 400, 404, 409...
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(
            ResponseStatusException ex,
            HttpServletRequest request) {

        int status = ex.getStatusCode().value();

        String message = ex.getReason() != null
                ? ex.getReason()
                : "Yeu cau khong hop le";

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(ApiErrorResponse.of(HttpStatus.valueOf(status), message,
                        request.getRequestURI()));
    }

    // Xu ly JSON sai dinh dang
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidJson(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return ResponseEntity.badRequest().body(
                ApiErrorResponse.of(HttpStatus.BAD_REQUEST,
                        "Du lieu JSON khong hop le", request.getRequestURI())
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationError(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElse("Du lieu request khong hop le");
        return ResponseEntity.badRequest().body(ApiErrorResponse.of(
                HttpStatus.BAD_REQUEST, message, request.getRequestURI()));
    }

    @ExceptionHandler({
            HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class,
            NoHandlerFoundException.class,
            NoResourceFoundException.class,
            TypeMismatchException.class,
            ServletRequestBindingException.class
    })
    public ResponseEntity<ApiErrorResponse> handleFrameworkError(
            Exception ex,
            HttpServletRequest request) {
        HttpStatus status = frameworkStatus(ex);
        return ResponseEntity.status(status).body(ApiErrorResponse.of(
                status, "Yeu cau khong hop le", request.getRequestURI()));
    }

    private HttpStatus frameworkStatus(Exception ex) {
        if (ex instanceof HttpRequestMethodNotSupportedException) {
            return HttpStatus.METHOD_NOT_ALLOWED;
        }
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            return HttpStatus.UNSUPPORTED_MEDIA_TYPE;
        }
        if (ex instanceof HttpMediaTypeNotAcceptableException) {
            return HttpStatus.NOT_ACCEPTABLE;
        }
        if (ex instanceof NoHandlerFoundException || ex instanceof NoResourceFoundException) {
            return HttpStatus.NOT_FOUND;
        }
        return HttpStatus.BAD_REQUEST;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedError(
            Exception ex,
            HttpServletRequest request) {
        logger.error("Unexpected API error at {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ApiErrorResponse.of(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Loi he thong. Vui long thu lai sau.", request.getRequestURI()));
    }
}
