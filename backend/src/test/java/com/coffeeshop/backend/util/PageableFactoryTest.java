package com.coffeeshop.backend.util;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PageableFactoryTest {

    private static final Set<String> SORT_FIELDS = Set.of("id", "name");

    @Test
    void appliesDefaultPageSizeAndSort() {
        Pageable pageable = PageableFactory.create(null, null, null, null, SORT_FIELDS);

        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("id").getDirection());
    }

    @Test
    void rejectsPageSizeAboveMaximum() {
        assertThrows(ResponseStatusException.class,
                () -> PageableFactory.create(0, 101, "id", "asc", SORT_FIELDS));
    }

    @Test
    void rejectsUnapprovedSortField() {
        assertThrows(ResponseStatusException.class,
                () -> PageableFactory.create(0, 20, "password", "asc", SORT_FIELDS));
    }
}
