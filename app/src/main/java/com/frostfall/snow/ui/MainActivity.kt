package com.frostfall.snow.ui

import android.app.ActivityManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.frostfall.snow.R
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

class MainActivity : ComponentActivity() {
    /** 点通知进来时递增，FrostfallScreen 收到后切到更新页。 */
    private val updateRequest = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EXTRA_OPEN_UPDATE, false) == true) {
            updateRequest.intValue = 1
        }
        // 多任务卡片上的标题固定为应用名，不跟随 Activity 类名。
        applyTaskLabel()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            var monet by remember { mutableStateOf(AppPrefs.monet(this)) }
            var background by remember { mutableStateOf(AppPrefs.background(this)) }
            val controller = remember(monet, background) {
                // 底色决定配色方向：选白色走浅色配色，选黑色走深色配色，
                // 「跟随系统」交给系统深浅色；莫奈开着时用对应的莫奈分支。
                val mode = when (background) {
                    AppBackground.LIGHT -> if (monet) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
                    AppBackground.BLACK -> if (monet) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
                    AppBackground.SYSTEM -> if (monet) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
                }
                ThemeController(mode)
            }
            MiuixTheme(controller = controller) {
                FrostfallScreen(
                    updateRequest = updateRequest.intValue,
                    monetEnabled = monet,
                    onMonetChange = {
                        monet = it
                        AppPrefs.setMonet(this, it)
                    },
                    background = background,
                    onBackgroundChange = {
                        background = it
                        AppPrefs.setBackground(this, it)
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_UPDATE, false)) {
            updateRequest.intValue++
        }
    }

    override fun onResume() {
        super.onResume()
        // 从最近任务返回时系统可能按组件名重建标题，这里再补一次。
        applyTaskLabel()
    }

    companion object {
        /** 通知点击时带上的标记：直接打开更新页。 */
        const val EXTRA_OPEN_UPDATE = "com.frostfall.snow.OPEN_UPDATE"
    }

    /** 最近任务卡片标题固定为「霜落」，避免显示成组件名。 */
    private fun applyTaskLabel() {
        val label = getString(R.string.app_name)
        val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityManager.TaskDescription.Builder().setLabel(label).build()
        } else {
            @Suppress("DEPRECATION")
            ActivityManager.TaskDescription(label)
        }
        setTaskDescription(description)
        // 个别 ROM 读取 ActivityInfo.label，这里同步兜底。
        setTitle(label)
    }
}
