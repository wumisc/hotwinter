package io.github.wumisc.hotwinter.service;

/**
 * 通知刷新节流：只有文案真的变了、并且距离上次刷新够久，才真的 notify()。
 *
 * 发热控制循环 2.5 秒一跳，原实现每跳都 notify 一次，通知栏、系统媒体会话和
 * 跨设备同步都会被无意义地唤醒。这里用内容 key 判重：温度取整后一般十几秒才变一次。
 */
public final class NotificationThrottle {

    private NotificationThrottle() {
    }

    /**
     * @param lastKey  上次实际发出的内容 key，首次为空字符串
     * @param key      本次要发的内容 key
     * @param lastAt   上次实际发出的时间戳（ms），首次传 0
     * @param now      当前时间戳（ms）
     * @param quickMs  文案变化后的最小间隔
     * @param slowMs   文案不变时的强制刷新间隔（保证「已运行 N 分钟」不会停住）
     */
    public static boolean shouldPost(String lastKey, String key, long lastAt, long now,
                                     long quickMs, long slowMs) {
        if (lastAt <= 0L) return true;
        if (key == null) key = "";
        if (lastKey == null) lastKey = "";
        if (now < lastAt) return true; // 系统时间被回拨，宁可多刷一次
        long since = now - lastAt;
        if (!key.equals(lastKey) && since >= quickMs) return true;
        return since >= slowMs;
    }
}
