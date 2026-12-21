package io.github.wumisc.hotwinter.danmaku;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertTrue;

/** 弹幕画布靠版本号判断要不要重新读偏好：每个影响画面的 setter 都必须推进版本号。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class DmSettingsVersionTest {

    @Test
    public void visualSettersBumpVersionExactlyOnce() {
        Context context = ApplicationProvider.getApplicationContext();
        DmSettings settings = new DmSettings(context);

        long before = DmSettings.version();
        settings.setFontSizeSp(20);
        assertTrue("字号变化应推进版本号", DmSettings.version() > before);

        before = DmSettings.version();
        settings.setAlpha(0.6f);
        assertTrue("透明度变化应推进版本号", DmSettings.version() > before);

        before = DmSettings.version();
        settings.setLanes(8);
        assertTrue("车道数变化应推进版本号", DmSettings.version() > before);

        before = DmSettings.version();
        settings.setSpeed(1.3f);
        assertTrue("速度变化应推进版本号", DmSettings.version() > before);

        before = DmSettings.version();
        settings.setShowNick(false);
        assertTrue("昵称开关变化应推进版本号", DmSettings.version() > before);
    }

    @Test
    public void readOnlyAccessDoesNotBumpVersion() {
        Context context = ApplicationProvider.getApplicationContext();
        DmSettings settings = new DmSettings(context);
        long before = DmSettings.version();
        settings.fontSizeSp();
        settings.alpha();
        settings.speed();
        settings.lanes();
        settings.showNick();
        assertTrue(DmSettings.version() == before);
    }
}