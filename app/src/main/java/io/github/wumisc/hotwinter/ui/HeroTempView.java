package io.github.wumisc.hotwinter.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * 首页大字温度：数字带渐变、外圈有一层随状态呼吸的光晕，
 * 数值变化时做一个短促的爬升动画，比静态 TextView 更有「在发热」的感觉。
 *
 * 渐变只在尺寸/冷暖切换时创建一次，动画降到 20fps，并且窗口不可见时不再自驱动重绘。
 */
public final class HeroTempView extends View {

    private static final long FRAME_MS = 50L;
    private static final int HOT = 0xFFFF7043;
    private static final int COLD = 0xFF5C8FD6;
    private static final int WARM_NUMBER_TOP = 0xFFFFE2B8;
    private static final int WARM_NUMBER_BOTTOM = 0xFFFF7043;
    private static final int COOL_NUMBER_TOP = 0xFFE8F3FF;
    private static final int COOL_NUMBER_BOTTOM = 0xFF5C8FD6;
    private static final int WARM_DEGREE_TOP = 0xFFFFC79A;
    private static final int WARM_DEGREE_BOTTOM = 0xFFFF8A5C;
    private static final int COOL_DEGREE_TOP = 0xFFD7E9FF;
    private static final int COOL_DEGREE_BOTTOM = 0xFF7FA9D8;

    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint degreePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint captionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Shader glowWarm;
    private Shader glowCold;
    private Shader numberWarm;
    private Shader numberCold;
    private Shader degreeWarm;
    private Shader degreeCold;
    private boolean shadersBuilt;
    private boolean shaderWarm;
    private float glowRadius;

    private float targetValue = 36f;
    private float shownValue = 36f;
    private boolean hasValue;
    private boolean running;
    private float phase;
    private long lastFrame;

    public HeroTempView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        numberPaint.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        numberPaint.setTextAlign(Paint.Align.CENTER);
        numberPaint.setStyle(Paint.Style.FILL);
        numberPaint.setShadowLayer(14f, 0f, 6f, 0x33000000);

        degreePaint.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        degreePaint.setTextAlign(Paint.Align.LEFT);
        degreePaint.setStyle(Paint.Style.FILL);

        captionPaint.setTextAlign(Paint.Align.CENTER);
        captionPaint.setTextSize(dp(11));
        captionPaint.setColor(0xAAFFFFFF);
        captionPaint.setShadowLayer(6f, 0f, 2f, 0x66000000);
    }

    public void setTemperature(float celsius, boolean isRunning) {
        boolean changed = running != isRunning;
        running = isRunning;
        if (celsius > 0f && celsius < 80f) {
            if (Math.abs(targetValue - celsius) > 0.05f) changed = true;
            targetValue = celsius;
            if (!hasValue) {
                shownValue = celsius;
                hasValue = true;
            }
        }
        if (changed) invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        shadersBuilt = false;
    }

    /** 同一尺寸、同一冷暖状态下复用同一组 Shader，避免 20fps 下每帧分配 3 个渐变对象。 */
    private void ensureShaders(int w, int h, boolean warm) {
        if (shadersBuilt && shaderWarm == warm) return;
        shadersBuilt = true;
        shaderWarm = warm;
        glowRadius = Math.min(w, h) * 0.62f * 1.05f;
        glowWarm = new RadialGradient(w / 2f, h / 2f, glowRadius, HOT, 0x00000000, Shader.TileMode.CLAMP);
        glowCold = new RadialGradient(w / 2f, h / 2f, glowRadius, COLD, 0x00000000, Shader.TileMode.CLAMP);

        float size = Math.min(h * 0.66f, w * 0.52f);
        numberPaint.setTextSize(size);
        float baseY = h / 2f - (numberPaint.ascent() + numberPaint.descent()) / 2f + size * 0.06f;
        numberWarm = new LinearGradient(0, baseY + numberPaint.ascent(), 0, baseY + numberPaint.descent(),
                WARM_NUMBER_TOP, WARM_NUMBER_BOTTOM, Shader.TileMode.CLAMP);
        numberCold = new LinearGradient(0, baseY + numberPaint.ascent(), 0, baseY + numberPaint.descent(),
                COOL_NUMBER_TOP, COOL_NUMBER_BOTTOM, Shader.TileMode.CLAMP);
        degreeWarm = new LinearGradient(0, baseY - size * 0.6f, 0, baseY,
                WARM_DEGREE_TOP, WARM_DEGREE_BOTTOM, Shader.TileMode.CLAMP);
        degreeCold = new LinearGradient(0, baseY - size * 0.6f, 0, baseY,
                COOL_DEGREE_TOP, COOL_DEGREE_BOTTOM, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        phase += dt;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // 数字平滑逼近，避免每次刷新跳一下
        float diff = targetValue - shownValue;
        shownValue += diff * Math.min(1f, dt * 8f);
        if (Math.abs(diff) < 0.05f) shownValue = targetValue;

        boolean warm = running;
        ensureShaders(w, h, warm);

        // 背后的呼吸光晕：半径固定，用透明度做呼吸，Shader 常驻复用。
        float pulse = warm ? 1f + (float) Math.sin(phase * 1.8f) * 0.05f : 1f;
        int glowAlpha = Math.max(0, Math.min(255, Math.round((warm ? 0x30 : 0x1C) * pulse)));
        glowPaint.setAlpha(glowAlpha);
        glowPaint.setShader(warm ? glowWarm : glowCold);
        canvas.drawCircle(w / 2f, h / 2f, glowRadius, glowPaint);
        glowPaint.setAlpha(255);
        glowPaint.setShader(null);

        String number = hasValue ? String.valueOf(Math.round(shownValue)) : "—";
        float size = Math.min(h * 0.66f, w * 0.52f);
        numberPaint.setTextSize(size);
        degreePaint.setTextSize(size * 0.36f);

        float numberWidth = numberPaint.measureText(number);
        float degreeWidth = degreePaint.measureText("°");
        float total = numberWidth + degreeWidth * 0.55f;
        float baseY = h / 2f - (numberPaint.ascent() + numberPaint.descent()) / 2f + size * 0.06f;
        float numberX = w / 2f - total / 2f + numberWidth / 2f;

        numberPaint.setShader(warm ? numberWarm : numberCold);
        canvas.drawText(number, numberX, baseY, numberPaint);
        numberPaint.setShader(null);

        degreePaint.setShader(warm ? degreeWarm : degreeCold);
        canvas.drawText("°", numberX + numberWidth / 2f + degreeWidth * 0.18f, baseY - size * 0.30f, degreePaint);
        degreePaint.setShader(null);

        if (!running) {
            captionPaint.setColor(withAlpha(COLD, 0x66));
            canvas.drawText("雪 山 待 机", w / 2f, h - dp(6), captionPaint);
        } else {
            captionPaint.setColor(withAlpha(HOT, 0x88));
            canvas.drawText("火 山 加 热 中", w / 2f, h - dp(6), captionPaint);
        }

        if (isAttachedToWindow() && getWindowVisibility() == VISIBLE
                && (running || Math.abs(targetValue - shownValue) > 0.05f)) {
            postInvalidateDelayed(FRAME_MS);
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        lastFrame = 0L;
        if (visibility == VISIBLE
                && (running || Math.abs(targetValue - shownValue) > 0.05f)) {
            invalidate();
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(color), Color.green(color), Color.blue(color));
    }
}