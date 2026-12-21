package io.github.wumisc.hotwinter.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.ContextThemeWrapper;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.github.wumisc.hotwinter.R;
import io.github.wumisc.hotwinter.danmaku.DanmakuView;
import io.github.wumisc.hotwinter.danmaku.DmMessage;
import io.github.wumisc.hotwinter.danmaku.DmSettings;

import static org.junit.Assert.assertEquals;

/** 渲染降耗改动的冒烟测试：隐藏层跳过绘制、缓存 Shader 可用、弹幕改设置后仍能正常绘制。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class RenderingOptimizationTest {

    private static Context themed() {
        return new ContextThemeWrapper(
                ApplicationProvider.getApplicationContext(), R.style.Theme_HotWinter);
    }

    @Test
    public void sceneryOnlyKeepsActiveLayerVisible() {
        SceneryView scenery = new SceneryView(themed(), null);
        View snow = scenery.getChildAt(0);
        View volcano = scenery.getChildAt(1);
        assertEquals("待机时只画雪山", View.VISIBLE, snow.getVisibility());
        assertEquals("待机时火山应隐藏", View.INVISIBLE, volcano.getVisibility());

        scenery.setWarm(true, false);
        assertEquals(View.INVISIBLE, snow.getVisibility());
        assertEquals(View.VISIBLE, volcano.getVisibility());
        scenery.setGlow(0.8f);

        scenery.setWarm(false, false);
        assertEquals(View.VISIBLE, snow.getVisibility());
        assertEquals(View.INVISIBLE, volcano.getVisibility());
        scenery.setGlow(0.3f);
    }

    @Test
    public void heroAndCoupleDrawWithCachedShaders() {
        Context context = themed();
        HeroTempView hero = new HeroTempView(context, null);
        hero.layout(0, 0, 600, 360);
        hero.setTemperature(37.2f, true);
        draw(hero, 600, 360);
        hero.setTemperature(37.3f, true);
        draw(hero, 600, 360);
        hero.setTemperature(37.3f, true);
        hero.setTemperature(36.5f, false);
        draw(hero, 600, 360);

        CoupleView couple = new CoupleView(context, null);
        couple.layout(0, 0, 480, 340);
        couple.setWarm(false, 0f);
        draw(couple, 480, 340);
        couple.setWarm(true, 0.7f);
        draw(couple, 480, 340);
        couple.setWarm(true, 0.9f);
        draw(couple, 480, 340);
    }

    @Test
    public void danmakuDrawsAfterSettingsChange() {
        Context context = themed();
        DanmakuView view = new DanmakuView(context, null);
        view.layout(0, 0, 1080, 420);
        view.push(new DmMessage("love", "小暖", "多喝热水"));
        draw(view, 1080, 420);

        new DmSettings(context).setFontSizeSp(22);
        view.push(new DmMessage("love", "小暖", "晚安"));
        draw(view, 1080, 420);

        view.clear();
        draw(view, 1080, 420);
    }

    private static void draw(View view, int w, int h) {
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);
        bitmap.recycle();
    }
}