package io.github.wumisc.hotwinter.data;

import java.util.ArrayDeque;
import java.util.List;

/**
 * 日志内存队列：写日志只入队、不碰磁盘。
 *
 * 控温循环、主线程都可能写日志，原来每次都要 open/write/close 一个文件，
 * 息屏发热时等于每 2.5 秒做一次同步 I/O。这里改成有界队列，交给一个
 * 后台线程批量落盘；队列满了丢最旧的一条，绝不阻塞调用方，也绝不无限涨内存。
 */
public final class LogQueue {

    /** 一条待写日志：时间戳在调用线程取，格式化交给写盘线程。 */
    public static final class Entry {
        public final long at;
        public final String tag;
        public final String text;

        public Entry(long at, String tag, String text) {
            this.at = at;
            this.tag = tag;
            this.text = text;
        }
    }

    private final ArrayDeque<Entry> items = new ArrayDeque<>();
    private final int capacity;
    private long dropped;

    public LogQueue(int capacity) {
        this.capacity = Math.max(1, capacity);
    }

    /** 入队；返回 true 表示因为队列满丢了最旧的一条。 */
    public synchronized boolean offer(long at, String tag, String text) {
        if (tag == null || text == null) return false;
        boolean overflow = false;
        while (items.size() >= capacity) {
            items.pollFirst();
            dropped++;
            overflow = true;
        }
        items.addLast(new Entry(at, tag, text));
        return overflow;
    }

    public synchronized Entry poll() {
        return items.pollFirst();
    }

    /** 最多取 max 条，按时间顺序放进 out；返回实际取到的条数。 */
    public synchronized int drainTo(List<Entry> out, int max) {
        int count = 0;
        while (count < max) {
            Entry entry = items.pollFirst();
            if (entry == null) break;
            out.add(entry);
            count++;
        }
        return count;
    }

    public synchronized int size() {
        return items.size();
    }

    public synchronized long dropped() {
        return dropped;
    }

    public synchronized void clear() {
        items.clear();
    }
}
