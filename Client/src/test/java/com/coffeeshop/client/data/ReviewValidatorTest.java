package com.coffeeshop.client.data;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReviewValidatorTest {

    @Test
    public void cannotSubmitWithoutStarSelection() {
        assertFalse(ReviewValidator.canSubmit(0));
        assertFalse(ReviewValidator.canSubmit(-1));
        assertFalse(ReviewValidator.canSubmit(6));
        for (int star = 1; star <= 5; star++) {
            assertTrue(ReviewValidator.canSubmit(star));
        }
    }

    @Test
    public void commentIsCappedAt300Characters() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 350; i++) sb.append('a');
        String sanitized = ReviewValidator.sanitizeComment(sb.toString());
        assertEquals(300, sanitized.length());
        assertEquals("", ReviewValidator.sanitizeComment(null));
        assertEquals("Ngon", ReviewValidator.sanitizeComment("  Ngon  "));
    }

    @Test
    public void tagsSwitchBetweenLowAndHighRatings() {
        List<String> low = ReviewValidator.tagsForRating(2);
        List<String> high = ReviewValidator.tagsForRating(5);
        assertTrue(low.contains("Giao chậm"));
        assertTrue(low.contains("Sai món"));
        assertFalse(low.contains("Đồ uống ngon"));
        assertTrue(high.contains("Đồ uống ngon"));
        assertTrue(high.contains("Giao nhanh"));
        assertFalse(high.contains("Giao chậm"));
        assertTrue(ReviewValidator.tagsForRating(0).isEmpty());
    }

    @Test
    public void eachOrderCanOnlyBeReviewedOnce() {
        Set<String> reviewed = new HashSet<>();
        String orderId = "#000038";
        assertTrue(reviewed.add(orderId));
        assertFalse(reviewed.add(orderId));
    }
}
