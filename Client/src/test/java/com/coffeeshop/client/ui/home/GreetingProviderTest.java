package com.coffeeshop.client.ui.home;

import com.coffeeshop.client.R;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class GreetingProviderTest {
    @Test
    public void greetingMatchesVietnamTimeRanges() {
        assertEquals(R.string.greeting_night, GreetingProvider.getGreeting(4));
        assertEquals(R.string.greeting_morning, GreetingProvider.getGreeting(5));
        assertEquals(R.string.greeting_morning, GreetingProvider.getGreeting(10));
        assertEquals(R.string.greeting_noon, GreetingProvider.getGreeting(11));
        assertEquals(R.string.greeting_noon, GreetingProvider.getGreeting(13));
        assertEquals(R.string.greeting_afternoon, GreetingProvider.getGreeting(14));
        assertEquals(R.string.greeting_afternoon, GreetingProvider.getGreeting(17));
        assertEquals(R.string.greeting_evening, GreetingProvider.getGreeting(18));
        assertEquals(R.string.greeting_evening, GreetingProvider.getGreeting(21));
        assertEquals(R.string.greeting_night, GreetingProvider.getGreeting(22));
    }
}
