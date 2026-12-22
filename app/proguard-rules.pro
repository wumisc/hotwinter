# 不混淆 Shizuku 反射/回调相关类
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class io.github.wumisc.hotwinter.access.** { *; }
-keep class io.github.wumisc.hotwinter.tile.** { *; }
-keep class io.github.wumisc.hotwinter.ui.HeatRingView { *; }

# XML 布局里由 LayoutInflater 反射创建的自定义 View：保留类名和 View 构造器
-keep class io.github.wumisc.hotwinter.ui.** {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
# 反射读取 android.os.SystemProperties 的调用点（RomCompat / SocDetector）由系统框架提供，无需额外 keep

# OkHttp / Okio 可选平台类（R8 未引用时忽略告警）
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
