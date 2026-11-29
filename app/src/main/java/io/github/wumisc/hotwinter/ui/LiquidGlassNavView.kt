package io.github.wumisc.hotwinter.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import android.widget.FrameLayout
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.wumisc.hotwinter.R
import io.github.wumisc.liquidglass.GlassStyle
import io.github.wumisc.liquidglass.LiquidGlassNavBar
import io.github.wumisc.liquidglass.NavItem

/**
 * 把 liquid-glass-navbar 的 Compose 栏嵌进当前的 Java/XML 主界面。
 *
 * 只在 Android 13+ 创建；低版本继续用 XML 导航栏，避免 AGSL / Compose 的
 * 依赖把旧设备拖崩。导航栏的选中态由 [selectedTab] 驱动，点击后回传给
 * [NavTabSelectedListener]，页面仍是 MainActivity 的 selectTab。
 */
class LiquidGlassNavView(context: Context) : FrameLayout(context) {

    private var selectedTab by mutableIntStateOf(0)
    private var listener: NavTabSelectedListener? = null

    init {
        val compose = ComposeView(context).apply {
            setContent { LiquidNavContent() }
        }
        addView(compose, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun selectTab(index: Int) {
        selectedTab = index.coerceIn(0, 3)
    }

    fun setOnTabSelected(listener: NavTabSelectedListener?) {
        this.listener = listener
    }

    @Composable
    private fun LiquidNavContent() {
        val tint = Color(0x992B1A14)
        val selectedTint = Color(0xFF2B1A14)
        val items = listOf(
            NavItem(ImageVector.vectorResource(R.drawable.ic_nav_home), context.getString(R.string.tab_home)),
            NavItem(ImageVector.vectorResource(R.drawable.ic_nav_settings), context.getString(R.string.tab_feature)),
            NavItem(ImageVector.vectorResource(R.drawable.ic_nav_connect), context.getString(R.string.tab_danmaku)),
            NavItem(ImageVector.vectorResource(R.drawable.ic_nav_person), context.getString(R.string.tab_mine)),
        )
        LiquidGlassNavBar(
            items = items,
            selectedIndex = selectedTab,
            onItemSelected = { index ->
                selectedTab = index
                listener?.onTabSelected(index)
            },
            style = GlassStyle.Default.copy(
                horizontalPadding = 0.dp,
                height = 56.dp,
                cornerRadius = 28.dp,
                iconSize = 19.dp,
                indicatorInset = 12.dp,
                indicatorCornerRadius = 18.dp,
                tint = Color(0x73FFFFFF),
                contentColor = selectedTint,
                indicatorColor = Color(0x45FFFFFF),
            ),
            burnInProtect = true,
            microMoveIntervalMs = 45_000L,
            tabContent = { _, item, selected ->
                val color = if (selected) selectedTint else tint
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = color,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        color = color,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                    )
                }
            },
        )
    }
}
