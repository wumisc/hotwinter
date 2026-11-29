package io.github.wumisc.hotwinter.ui;

/** 液态导航栏的选中回调，避免把 Compose 的 Function1 暴露给 Java 主界面。 */
public interface NavTabSelectedListener {
    void onTabSelected(int index);
}
