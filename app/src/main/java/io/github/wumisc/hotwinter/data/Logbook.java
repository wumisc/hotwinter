package io.github.wumisc.hotwinter.data;

import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 运行日志：开关打开时，把关键事件追加到 /storage/emulated/0/Android/NBB/hotwinter.log。
 * 只写本地、不联网；文件超过 512KB 自动滚动成 .old，避免越写越大。
 *
 * 1.7.4 起改为「入队 + 后台批量落盘」：调用方只做一次入队，不再同步 open/write/close，
 * 控温循环和主线程不会被磁盘 I/O 卡住；队列有界（512 条），写盘线程空闲 12 秒自动退出。
 */
public final class Logbook {

    private static final long MAX_BYTES = 512L * 1024L;
    /** 每批最多写多少条，避免一次落盘时间过长。 */
    private static final int BATCH = 128;
    /** 落盘间隔：攒 800ms 再写，兼顾及时性和 I/O 次数。 */
    private static final long FLUSH_MS = 800L;
    /** 空闲多少个周期后退出写盘线程（12 秒）。 */
    private static final int IDLE_EXIT = 15;
    private static final int QUEUE_CAPACITY = 512;

    private static final LogQueue QUEUE = new LogQueue(QUEUE_CAPACITY);
    private static final Object WRITER_LOCK = new Object();
    /** 写盘线程的批量写入与 flushNow 可能并发，文件追加/滚动必须串行，避免两段日志互相覆盖。 */
    private static final Object WRITE_LOCK = new Object();
    /** SimpleDateFormat 非线程安全：写盘线程与 flushNow 共用，格式化必须串行。 */
    private static final SimpleDateFormat TIME =
            new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.CHINA);

    private static volatile boolean enabled;
    private static File file;
    private static Thread writer;
    private static volatile long reportedDropped;

    private Logbook() {
    }

    public static synchronized void init(Context context) {
        file = new File(LocalArtwork.dir(), "hotwinter.log");
        enabled = SettingsStore.get(context).logEnabled();
    }

    public static synchronized void setEnabled(boolean value) {
        enabled = value;
        if (value) {
            log("log", "日志已开启");
        } else {
            flushNow();
        }
    }

    public static boolean enabled() {
        return enabled;
    }

    public static String path() {
        return file == null ? LocalArtwork.dir() + "hotwinter.log" : file.getAbsolutePath();
    }

    /** 只入队，不做磁盘 I/O；队列满了丢最旧的一条，绝不阻塞发热主流程。 */
    public static void log(String tag, String message) {
        if (!enabled || file == null || message == null) return;
        QUEUE.offer(System.currentTimeMillis(), tag, message);
        ensureWriter();
    }

    /** 关日志、退出前把剩余内容同步写完。 */
    public static synchronized void flushNow() {
        if (file == null) return;
        List<LogQueue.Entry> entries = new ArrayList<>(BATCH);
        while (QUEUE.drainTo(entries, BATCH) > 0) {
            append(entries);
            entries.clear();
        }
    }

    private static void ensureWriter() {
        synchronized (WRITER_LOCK) {
            if (writer != null && writer.isAlive()) return;
            Thread thread = new Thread(Logbook::drainLoop, "hotwinter-log");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            writer = thread;
            thread.start();
        }
    }

    private static void drainLoop() {
        List<LogQueue.Entry> buffer = new ArrayList<>(BATCH);
        int idle = 0;
        while (true) {
            try {
                Thread.sleep(FLUSH_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            if (!enabled) break;
            buffer.clear();
            int count = QUEUE.drainTo(buffer, BATCH);
            if (count == 0) {
                if (++idle < IDLE_EXIT) continue;
                synchronized (WRITER_LOCK) {
                    if (QUEUE.size() == 0) {
                        writer = null;
                        return;
                    }
                }
                idle = 0;
                continue;
            }
            idle = 0;
            append(buffer);
        }
        synchronized (WRITER_LOCK) {
            writer = null;
        }
    }

    private static void append(List<LogQueue.Entry> entries) {
        if (entries.isEmpty() || file == null) return;
        synchronized (WRITE_LOCK) {
            File dir = file.getParentFile();
            if (dir != null && !dir.exists()) {
                // 没有目录说明还没拿到存储权限，直接放弃这一批
                return;
            }
            StringBuilder builder = new StringBuilder(entries.size() * 72);
            synchronized (TIME) {
                for (LogQueue.Entry entry : entries) {
                    builder.append(TIME.format(new Date(entry.at)))
                            .append(" [").append(entry.tag).append("] ")
                            .append(entry.text).append('\n');
                }
            }
            long dropped = QUEUE.dropped();
            if (dropped > reportedDropped) {
                builder.append("-- 日志队列溢出，已丢弃 ")
                        .append(dropped - reportedDropped).append(" 条 --\n");
                reportedDropped = dropped;
            }
            try {
                rotateIfNeeded();
                try (FileWriter out = new FileWriter(file, true)) {
                    out.write(builder.toString());
                }
            } catch (Throwable ignored) {
                // 日志失败绝不能影响发热主流程
            }
        }
    }

    private static void rotateIfNeeded() {
        if (file.length() <= MAX_BYTES) return;
        File old = new File(file.getParentFile(), "hotwinter.old.log");
        if (!old.exists() || old.delete()) {
            if (file.renameTo(old)) return;
        }
        // 重命名失败就清空重来，至少不会无限增长
        try {
            new FileWriter(file, false).close();
        } catch (Throwable ignored) {
            // 清空失败不影响后续写入
        }
    }
}
