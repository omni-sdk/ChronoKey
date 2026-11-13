package com.chronokey

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronokey.security.LockManager
import com.chronokey.security.Settings
import com.chronokey.ui.navigation.AppNavHost
import com.chronokey.ui.theme.ChronoKeyTheme
import com.chronokey.ui.theme.ThemeStore

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 进程启动时恢复主题，之后以 ThemeStore 的内存状态为准，改设置即时生效
        ThemeStore.ensureLoaded(this)

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) LockManager.onBackground()
        })

        setContent {
            val mode by ThemeStore.mode.collectAsStateWithLifecycle()
            ChronoKeyTheme(mode = mode) {
                val lockEnabled = Settings.isAppLockEnabled(this)
                var unlocked by remember { mutableStateOf(!lockEnabled) }
                if (!unlocked) {
                    LockScreen(
                        onUnlock = {
                            LockManager.authenticate(
                                activity = this@MainActivity,
                                onSuccess = { unlocked = true },
                                onFail = { }
                            )
                        }
                    )
                } else {
                    AppNavHost()
                }
            }
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("ChronoKey 已锁定", style = MaterialTheme.typography.titleLarge)
            Button(onClick = onUnlock) { Text("验证身份") }
        }
    }
}