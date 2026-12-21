package com.chikitsaspace.aiservice.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AiRateLimitFilterTest {
    @Test
    void limitsRequestsAndResetsAfterTheWindow() {
        AiRateLimitFilter.RequestWindow window = new AiRateLimitFilter.RequestWindow(1_000);

        assertTrue(window.tryAcquire(1_000, 2));
        assertTrue(window.tryAcquire(1_001, 2));
        assertFalse(window.tryAcquire(1_002, 2));
        assertTrue(window.tryAcquire(61_000, 2));
    }
}
