package com.coffeeshop.backend.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

public final class PageableFactory {
    private PageableFactory() {}

    public static Pageable create(Integer page, Integer size, String sortBy,
                                  String direction, Set<String> allowedSortFields) {
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? 20 : size;
        String field = sortBy == null || sortBy.isBlank() ? "id" : sortBy.trim();
        String sortDirection = direction == null || direction.isBlank() ? "desc" : direction.trim();

        if (pageNumber < 0 || pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "page phai >= 0 va size phai tu 1 den 100");
        }
        if (!allowedSortFields.contains(field)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Truong sap xep khong duoc ho tro");
        }

        Sort.Direction parsedDirection;
        try {
            parsedDirection = Sort.Direction.fromString(sortDirection);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "direction chi nhan asc hoac desc");
        }
        return PageRequest.of(pageNumber, pageSize, Sort.by(parsedDirection, field));
    }
}
