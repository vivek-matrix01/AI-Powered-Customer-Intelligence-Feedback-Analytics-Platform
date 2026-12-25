package com.mini.project.component;

import org.junit.jupiter.api.Test;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

class RateLimitFilterTest {
    @Test
    void bucketEnforcesCapacityAndRefillsOverTime() {
        var bucket = new RateLimitFilter.TokenBucket(2, 0L);
        assertTrue(bucket.tryConsume(0));
        assertTrue(bucket.tryConsume(0));
        assertFalse(bucket.tryConsume(0));
        long halfMinute = TimeUnit.SECONDS.toNanos(30);
        assertTrue(bucket.tryConsume(halfMinute));
        assertFalse(bucket.tryConsume(halfMinute));
        assertTrue(bucket.tryConsume(halfMinute * 2));
    }
}
