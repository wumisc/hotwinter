package io.github.wumisc.hotwinter.danmaku;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Method;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

/** 广播目标（网卡 + DHCP + 对端 IP）缓存 30 秒，期间不应每次发弹幕都重新扫描网卡。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class UdpMeshTargetsCacheTest {

    @Test
    public void targetsReuseCacheUntilInvalidated() throws Exception {
        Method targets = UdpMesh.class.getDeclaredMethod("targets");
        targets.setAccessible(true);
        Method invalidate = UdpMesh.class.getDeclaredMethod("invalidateTargets");
        invalidate.setAccessible(true);

        invalidate.invoke(null);
        Object first = targets.invoke(null);
        Object second = targets.invoke(null);
        assertSame("TTL 内应复用同一份广播目标", first, second);

        invalidate.invoke(null);
        Object third = targets.invoke(null);
        assertNotSame("网络/对端变化后应重新计算", first, third);
    }
}