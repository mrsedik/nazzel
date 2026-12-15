package com.mrsedik.nazzel

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrsedik.nazzel.ui.AppViewModel
import com.mrsedik.nazzel.ui.DownloadsScreen
import com.mrsedik.nazzel.ui.HomeScreen
import com.mrsedik.nazzel.ui.SettingsScreen
import com.mrsedik.nazzel.ui.StatusesScreen
import com.mrsedik.nazzel.ui.theme.HammelTheme

class MainActivity : ComponentActivity() {

    private var incoming by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incoming = extractLink(intent)
        askLegacyStoragePermission()
        setContent {
            HammelTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val vm: AppViewModel = viewModel()
                    val testUrl = intent?.getStringExtra("autotest_url")
                    LaunchedEffect(testUrl) {
                        if (testUrl != null) vm.autoTest(testUrl)
                    }
                    val shared = incoming
                    LaunchedEffect(shared) {
                        if (shared != null) {
                            vm.updateLink(shared)
                            incoming = null
                        }
                    }
                    val startTab =
                        if (intent?.getStringExtra("autotest_screen") == "settings") 3 else 0
                    AppScaffold(vm, startTab)
                }
            }
        }
    }

    private fun askLegacyStoragePermission() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    1001
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incoming = extractLink(intent)
    }

    private fun extractLink(intent: Intent?): String? {
        if (intent == null) return null
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrBlank()) {
                return Regex("https?://[^ ]+").find(text)?.value
            }
        }
        return null
    }
}

@Composable
private fun AppScaffold(vm: AppViewModel, initialTab: Int = 0) {
    var tab by remember { mutableIntStateOf(initialTab) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                TabItem(tab == 0, "الرئيسية", Icons.Filled.Home) { tab = 0 }
                TabItem(tab == 1, "التحميلات", Icons.Filled.KeyboardArrowDown) { tab = 1 }
                TabItem(tab == 2, "ستاتس واتساب", Icons.Filled.MailOutline) { tab = 2 }
                TabItem(tab == 3, "الإعدادات", Icons.Filled.Settings) { tab = 3 }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> HomeScreen(vm) { tab = 1 }
                1 -> DownloadsScreen()
                2 -> StatusesScreen()
                else -> SettingsScreen()
            }
        }
    }
}

@Composable
private fun RowScope.TabItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label) }
    )
}
