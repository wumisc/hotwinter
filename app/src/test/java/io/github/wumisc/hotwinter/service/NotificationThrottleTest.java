package io.github.wumisc.hotwinter.service;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** 通知节流规则：首次必发、内容变才快发、长时间不变兜底刷新。 */
public class NotificationThrottleTest {

    private static final long QUICK = 4_000L;
    private static final long SLOW = 20_000L;

    @Test
    public void firstPostAlwaysAllowed() {
        assertTrue(NotificationThrottle.shouldPost("", "k", 0L, 1_000L, QUICK, SLOW));
    }

    @Test
    public void sameKeyWithinSlowIsSkipped() {
        assertFalse(NotificationThrottle.shouldPost("k", "k", 10_000L, 15_000L, QUICK, SLOW));
    }

    @Test
    public void changedKeyNeedsQuickGap() {
        assertFalse(NotificationThrottle.shouldPost("a", "b", 10_000L, 11_000L, QUICK, SLOW));
        assertTrue(NotificationThrottle.shouldPost("a", "b", 10_000L, 14_000L, QUICK, SLOW));
    }

    @Test
    public void sameKeyRefreshesAfterSlow() {
        assertTrue(NotificationThrottle.shouldPost("k", "k", 10_000L, 30_000L, QUICK, SLOW));
    }

    @Test
    public void clockRollbackForcesPost() {
        assertTrue(NotificationThrottle.shouldPost("k", "k", 30_000L, 10_000L, QUICK, SLOW));
    }

    @Test
    public void nullKeysAreTreatedAsEmpty() {
        assertFalse(NotificationThrottle.shouldPost(null, null, 10_000L, 14_000L, QUICK, SLOW));
        assertTrue(NotificationThrottle.shouldPost(null, "k", 10_000L, 14_000L, QUICK, SLOW));
    }
}
