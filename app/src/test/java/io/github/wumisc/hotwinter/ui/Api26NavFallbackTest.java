package io.github.wumisc.hotwinter.ui;

import android.os.Build;
import android.view.View;

import androidx.test.core.app.ActivityScenario;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.github.wumisc.hotwinter.R;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** Android 8.0 不加载 Compose 液态栏，XML 导航仍需可用。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 26)
public class Api26NavFallbackTest {

    @Test
    public void oldDeviceKeepsXmlNav() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(26, Build.VERSION.SDK_INT);
                View nav = activity.findViewById(R.id.navBar);
                View liquid = activity.findViewById(R.id.liquidNavHost);
                assertNotNull(nav);
                assertNotNull(liquid);
                assertEquals(View.VISIBLE, nav.getVisibility());
                assertEquals(View.GONE, liquid.getVisibility());
            });
        }
    }
}
