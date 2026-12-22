package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.ProductSizeRequest;
import com.coffeeshop.backend.entity.Product;
import com.coffeeshop.backend.repository.ProductRepository;
import com.coffeeshop.backend.repository.ProductSizeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ProductSizeServiceTest {
    private final ProductSizeRepository sizeRepository = mock(ProductSizeRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductSizeService service = new ProductSizeService(sizeRepository, productRepository);

    @Test
    void acceptsOnlyMAndLAndDoesNotInventSizeS() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(Product.builder().id(1L).build()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.addSizeToProduct(1L, new ProductSizeRequest("S", BigDecimal.ZERO)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(sizeRepository);
    }

    @Test
    void rejectsDuplicateSizeForProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(Product.builder().id(1L).build()));
        when(sizeRepository.existsByProductIdAndSizeIgnoreCase(1L, "M")).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.addSizeToProduct(1L, new ProductSizeRequest("m", BigDecimal.ZERO)));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(sizeRepository, never()).save(any());
    }

    @Test
    void rejectsPriceWithMoreThanTwoDecimalPlaces() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(Product.builder().id(1L).build()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.addSizeToProduct(1L, new ProductSizeRequest("L", new BigDecimal("100.001"))));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }
}
