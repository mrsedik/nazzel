package com.mrsedik.nazzel.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mrsedik.nazzel.core.Prefs
import com.mrsedik.nazzel.core.Storage

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var instagram by remember { mutableStateOf(Prefs.instagramEnabled) }
    var cookies by remember { mutableStateOf(Prefs.instagramCookies) }
    var ytCookies by remember { mutableStateOf(Prefs.youtubeCookies) }
    var granted by remember { mutableStateOf(Storage.hasAllFiles(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "الإعدادات",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("تحميل من انستجرام", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "انستجرام بيطلب تسجيل دخول، وفيه خطر إن الحساب يتقفل لو استخدمته في التحميل. فعّلها على مسؤوليتك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = instagram,
                        onCheckedChange = {
                            instagram = it
                            Prefs.instagramEnabled = it
                        }
                    )
                }

                if (instagram) {
                    OutlinedTextField(
                        value = cookies,
                        onValueChange = {
                            cookies = it
                            Prefs.instagramCookies = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("كوكيز انستجرام (Netscape cookies.txt)") },
                        maxLines = 6
                    )
                    Text(
                        text = "من غير الكوكيز، معظم روابط انستجرام مش هتشتغل.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("كوكيز يوتيوب (اختياري)", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "مش محتاجها في العادي. لو يوتيوب قالك «Sign in to confirm you're not a bot» وفضلت الرسالة معاك، صدّر ملف cookies.txt من متصفحك وانت مسجّل دخول على يوتيوب، والصقه هنا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = ytCookies,
                    onValueChange = {
                        ytCookies = it
                        Prefs.youtubeCookies = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("محتوى cookies.txt") },
                    maxLines = 6
                )
                if (ytCookies.isNotBlank()) {
                    TextButton(onClick = {
                        ytCookies = ""
                        Prefs.youtubeCookies = ""
                    }) { Text("امسح الكوكيز") }
                }
                Text(
                    text = "الكوكيز دي بتفتح حسابك، فخليها عندك ومتبعتش حد.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("مكان التحميل", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = Storage.downloadDirLabel(context),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Text("صلاحية الوصول لكل الملفات", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (granted) "مفعّلة. التحميلات بتتحفظ في مجلد Download/Hammel." else "مقفولة. التحميلات بتتحفظ في مجلد التطبيق الخاص، ومش هتقدر تشوف ستاتس واتساب.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        try {
                            val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            intent.data = Uri.parse("package:" + context.packageName)
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                    granted = Storage.hasAllFiles(context)
                }) {
                    Text("افتح إعدادات الصلاحية")
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("عن التطبيق", style = MaterialTheme.typography.titleSmall)
                Text("حمّل — نسخة 0.1.0", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "بيشتغل بمحرك yt-dlp المفتوح المصدر. بيحمّل من مواقع كتير، بس مش من أي حاجة ورا اشتراك مدفوع أو حماية DRM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "الكود مفتوح على GitHub: github.com/mrsedik/nazzel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
