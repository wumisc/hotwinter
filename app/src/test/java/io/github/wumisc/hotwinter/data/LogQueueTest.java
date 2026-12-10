package io.github.wumisc.hotwinter.data;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** 日志队列的容量、顺序与溢出计数，保证发热主流程永远不被队列卡住。 */
public class LogQueueTest {

    @Test
    public void keepsFifoOrder() {
        LogQueue queue = new LogQueue(4);
        assertFalse(queue.offer(1L, "a", "first"));
        assertFalse(queue.offer(2L, "b", "second"));
        assertEquals(2, queue.size());
        assertEquals("first", queue.poll().text);
        assertEquals("second", queue.poll().text);
        assertNull(queue.poll());
    }

    @Test
    public void dropsOldestWhenFull() {
        LogQueue queue = new LogQueue(3);
        queue.offer(1L, "t", "1");
        queue.offer(2L, "t", "2");
        queue.offer(3L, "t", "3");
        assertTrue("第 4 条应触发溢出", queue.offer(4L, "t", "4"));
        assertEquals(3, queue.size());
        assertEquals(1L, queue.dropped());
        assertEquals("2", queue.poll().text);
        assertEquals("3", queue.poll().text);
        assertEquals("4", queue.poll().text);
    }

    @Test
    public void drainRespectsBatchLimit() {
        LogQueue queue = new LogQueue(10);
        for (int i = 0; i < 6; i++) {
            queue.offer(i, "t", "m" + i);
        }
        List<LogQueue.Entry> batch = new ArrayList<>();
        assertEquals(4, queue.drainTo(batch, 4));
        assertEquals("m0", batch.get(0).text);
        assertEquals("m3", batch.get(3).text);
        assertEquals(2, queue.size());
    }

    @Test
    public void minCapacityIsOne() {
        LogQueue queue = new LogQueue(0);
        assertFalse(queue.offer(1L, "t", "a"));
        assertTrue(queue.offer(2L, "t", "b"));
        assertEquals(1, queue.size());
        assertEquals("b", queue.poll().text);
    }
}
