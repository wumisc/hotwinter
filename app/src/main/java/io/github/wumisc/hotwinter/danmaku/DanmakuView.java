package io.github.wumisc.hotwinter.danmaku;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 弹幕画布：按车道从右往左滚，字号/速度/透明度/车道数都来自设置。
 * 设置按版本号缓存，绘制时不再逐帧读 SharedPreferences；窗口不可见时停止自驱动的重绘。
 */
public final class DanmakuView extends View {

    private static final int MAX_ITEMS = 40;
    private static final long FRAME_MS = 33L;
    private static final int[] PALETTE = {
            0xFFFFF3E8, 0xFFFFC1A8, 0xFFFFE0A3, 0xFFB7E3FF,
            0xFFC9F4D9, 0xFFE7D4FF, 0xFFFFD0E2
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Item> items = new ArrayList<>();
    private final DmSettings settings;
    private final Config config = new Config();
    private long lastFrame;
    private int cursor;

    private static final class Config {
        long version = Long.MIN_VALUE;
        float textSize;
        int alpha;
        int lanes;
        float speed;
        boolean showNick;
        float laneHeight;
        float top;
    }

    private static final class Item {
        final String text;
        final String nick;
        final int color;
        final float speed;
        final int lane;
        float x;
        float width;

        Item(String text, String nick, int color, float speed, int lane) {
            this.text = text;
            this.nick = nick;
            this.color = color;
            this.speed = speed;
            this.lane = lane;
        }
    }

    public DanmakuView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        settings = new DmSettings(context);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setStyle(Paint.Style.FILL);
        paint.setShadowLayer(6f, 0f, 2f, 0xCC000000);
        setWillNotDraw(false);
        refreshConfig();
    }

    /** 只有设置真的改过才重新读偏好；这是每帧 onDraw 的入口，必须便宜。 */
    private void refreshConfig() {
        long version = DmSettings.version();
        if (config.version == version) return;
        config.version = version;
        android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
        float density = metrics.density;
        config.textSize = settings.fontSizeSp() * metrics.scaledDensity;
        config.alpha = Math.round(settings.alpha() * 255f);
        config.lanes = Math.max(2, settings.lanes());
        config.speed = settings.speed();
        config.showNick = settings.showNick();
        config.laneHeight = Math.max(config.textSize * 1.55f, 18f * density);
        config.top = 8f * density;
    }

    public void push(DmMessage message) {
        if (message == null) return;
        refreshConfig();
        String label = config.showNick && !message.nick.isEmpty()
                ? message.nick + "：" + message.text
                : message.text;
        int index = cursor++;
        Item item = new Item(label, message.nick, PALETTE[index % PALETTE.length],
                config.textSize * 1.6f * config.speed,
                Math.floorMod(cursor, config.lanes));
        paint.setTextSize(config.textSize);
        item.width = paint.measureText(item.text);
        item.x = getWidth() > 0 ? getWidth() : getResources().getDisplayMetrics().widthPixels;
        items.add(item);
        if (items.size() > MAX_ITEMS) items.remove(0);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;

        refreshConfig();
        paint.setTextSize(config.textSize);
        paint.setAlpha(config.alpha);

        int lanes = config.lanes;
        float laneHeight = config.laneHeight;
        float top = config.top;
        float width = getWidth() > 0 ? getWidth() : getResources().getDisplayMetrics().widthPixels;

        // 倒序删除，避免每帧新建 Iterator，也不影响剩余弹幕的先后次序。
        for (int i = items.size() - 1; i >= 0; i--) {
            Item item = items.get(i);
            item.x -= item.speed * dt;
            if (item.x + item.width < -8f) {
                items.remove(i);
            }
        }

        for (int i = 0, size = items.size(); i < size; i++) {
            Item item = items.get(i);
            float baseline = top + (item.lane % lanes) * laneHeight + config.textSize;
            paint.setColor(item.color);
            canvas.drawText(item.text, item.x, baseline, paint);
        }

        if (!items.isEmpty() && isAttachedToWindow() && getWindowVisibility() == VISIBLE) {
            postInvalidateDelayed(FRAME_MS);
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        lastFrame = 0L;
        if (visibility == VISIBLE && !items.isEmpty()) invalidate();
    }

    public void clear() {
        items.clear();
        invalidate();
    }
}