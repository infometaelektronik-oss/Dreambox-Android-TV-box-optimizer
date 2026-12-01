package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.domain.BloatwareStatusItem
import com.example.domain.CleanReport
import com.example.domain.ManagedAppItem
import com.example.domain.SystemSettingSpec
import com.example.domain.SystemSettingState
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvConfirmationDialog
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvPanelCard
import com.example.ui.components.TvSecondaryButton
import com.example.ui.components.TvSectionHeader
import com.example.ui.theme.TvColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun BloatwareScreen(
    isConnected: Boolean,
    items: List<BloatwareStatusItem>,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onDisableAll: () -> Unit,
    onDisableSingle: (String) -> Unit
) {
    var confirmAll by remember { mutableStateOf(false) }
    var confirmSinglePkg by remember { mutableStateOf<BloatwareStatusItem?>(null) }

    if (confirmAll) {
        TvConfirmationDialog(
            title = "Gereksiz Uygulamaları Devre Dışı Bırak",
            description = "Güvenli listedeki şu an etkin olan ${items.size} uygulama 'pm disable-user --user 0' komutu ile devre dışı bırakılacak (hiçbiri silinmez, Geri Alma ekranından açılabilir):",
            items = items.map { "${it.entry.label} (${it.entry.packageName})" },
            confirmText = "Tümünü Devre Dışı Bırak",
            isDangerous = true,
            onConfirm = onDisableAll,
            onDismiss = { confirmAll = false }
        )
    }

    confirmSinglePkg?.let { target ->
        TvConfirmationDialog(
            title = "Uygulamayı Devre Dışı Bırak",
            description = "${target.entry.label} (${target.entry.packageName}) devre dışı bırakılsın mı? Uygulama silinmez, sadece kapatılır.",
            confirmText = "Devre Dışı Bırak",
            isDangerous = true,
            onConfirm = { onDisableSingle(target.entry.packageName) },
            onDismiss = { confirmSinglePkg = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Gereksiz Uygulamalar (Güvenli Liste)",
                subtitle = "Yalnızca cihazda şu an etkin olan güvenli liste uygulamaları gösterilir. Paket silinmez, devre dışı bırakılır.",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvSecondaryButton(
                            text = "Listeyi Yenile",
                            icon = Icons.Default.Refresh,
                            enabled = isConnected && !isBusy,
                            onClick = onRefresh,
                            testTag = "bloatware_refresh_button"
                        )
                        TvActionButton(
                            text = "Tümünü Devre Dışı Bırak (${items.size})",
                            icon = Icons.Default.Block,
                            enabled = isConnected && !isBusy && items.isNotEmpty(),
                            containerColor = TvColors.WarningAmber,
                            onClick = { confirmAll = true },
                            testTag = "bloatware_disable_all_button"
                        )
                    }
                }
            )
        }

        if (items.isEmpty()) {
            item {
                TvPanelCard {
                    Text(
                        text = if (isConnected) {
                            "Güvenli listede cihazda etkin durumda gereksiz uygulama bulunmadı."
                        } else {
                            "Listeyi görmek için önce bağlantı kurun."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvColors.TextSecondary
                    )
                }
            }
        } else {
            items(items, key = { it.entry.packageName }) { item ->
                TvFocusableCard(
                    onClick = { confirmSinglePkg = item },
                    enabled = isConnected && !isBusy
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.entry.label,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = item.entry.packageName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TvColors.FocusCyan
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.entry.description,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Devre Dışı Bırak →",
                            style = MaterialTheme.typography.labelLarge,
                            color = TvColors.WarningAmber
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AppManagerScreen(
    isConnected: Boolean,
    showSystem: Boolean,
    apps: List<ManagedAppItem>,
    isBusy: Boolean,
    onSwitchTab: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onDisableSelected: () -> Unit,
    onRestrictSelected: () -> Unit,
    onUnrestrictSelected: () -> Unit,
    onForceStopSelected: () -> Unit
) {
    val selectedApps = remember(apps) { apps.filter { it.isSelected } }
    var pendingAction by remember { mutableStateOf<String?>(null) }

    pendingAction?.let { action ->
        val (title, desc) = when (action) {
            "disable" -> "Seçili Uygulamaları Devre Dışı Bırak" to "Seçili ${selectedApps.size} uygulama 'pm disable-user --user 0' ile devre dışı bırakılsın mı?"
            "restrict" -> "Arka Planı Kısıtla" to "Seçili ${selectedApps.size} uygulama için RUN_IN_BACKGROUND/RUN_ANY_IN_BACKGROUND kapatılacak, standby bucket 'restricted' yapılacak ve zorla durdurulacak."
            "unrestrict" -> "Arka Plan Kısıtını Kaldır" to "Seçili ${selectedApps.size} uygulama için appops varsayılana (default) ve standby bucket 'active' durumuna alınacak."
            else -> "Zorla Durdur" to "Seçili ${selectedApps.size} uygulama 'am force-stop' ile kapatılsın mı?"
        }
        TvConfirmationDialog(
            title = title,
            description = desc,
            items = selectedApps.map { "${it.appLabel} (${it.packageName})" },
            confirmText = "Uygula",
            isDangerous = action == "disable",
            onConfirm = {
                when (action) {
                    "disable" -> onDisableSelected()
                    "restrict" -> onRestrictSelected()
                    "unrestrict" -> onUnrestrictSelected()
                    "forcestop" -> onForceStopSelected()
                }
            },
            onDismiss = { pendingAction = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Uygulama Yöneticisi",
                subtitle = "Kumandada OK ile uygulamaları işaretleyin, ardından toplu işlem uygulayın.",
                action = {
                    TvSecondaryButton(
                        text = "Yenile",
                        icon = Icons.Default.Refresh,
                        enabled = isConnected && !isBusy,
                        onClick = onRefresh,
                        testTag = "app_mgr_refresh_button"
                    )
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!showSystem) {
                    TvActionButton(
                        text = "Kullanıcı Uygulamaları (-3 -e)",
                        icon = Icons.Default.Apps,
                        enabled = isConnected && !isBusy,
                        onClick = { onSwitchTab(false) },
                        testTag = "app_mgr_user_tab"
                    )
                    TvSecondaryButton(
                        text = "Sistem Uygulamaları (-s -e)",
                        enabled = isConnected && !isBusy,
                        onClick = { onSwitchTab(true) },
                        testTag = "app_mgr_system_tab"
                    )
                } else {
                    TvSecondaryButton(
                        text = "Kullanıcı Uygulamaları (-3 -e)",
                        icon = Icons.Default.Apps,
                        enabled = isConnected && !isBusy,
                        onClick = { onSwitchTab(false) },
                        testTag = "app_mgr_user_tab"
                    )
                    TvActionButton(
                        text = "Sistem Uygulamaları (-s -e)",
                        enabled = isConnected && !isBusy,
                        onClick = { onSwitchTab(true) },
                        testTag = "app_mgr_system_tab"
                    )
                }
            }
        }

        item {
            TvPanelCard(containerColor = TvColors.BackgroundElevated) {
                Text(
                    text = "Seçili Uygulama: ${selectedApps.size} / ${apps.size} (Kritik sistem paketleri korunarak gizlenmiştir)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvColors.FocusCyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvActionButton(
                        text = "Devre Dışı Bırak",
                        icon = Icons.Default.Block,
                        enabled = isConnected && !isBusy && selectedApps.isNotEmpty(),
                        containerColor = TvColors.WarningAmber,
                        onClick = { pendingAction = "disable" },
                        testTag = "app_mgr_disable_btn"
                    )
                    TvActionButton(
                        text = "Arka Planı Kısıtla",
                        icon = Icons.Default.DoNotDisturbOn,
                        enabled = isConnected && !isBusy && selectedApps.isNotEmpty(),
                        onClick = { pendingAction = "restrict" },
                        testTag = "app_mgr_restrict_btn"
                    )
                    TvSecondaryButton(
                        text = "Kısıtı Kaldır",
                        icon = Icons.Default.LockOpen,
                        enabled = isConnected && !isBusy && selectedApps.isNotEmpty(),
                        onClick = { pendingAction = "unrestrict" },
                        testTag = "app_mgr_unrestrict_btn"
                    )
                    TvSecondaryButton(
                        text = "Zorla Durdur",
                        icon = Icons.Default.StopCircle,
                        enabled = isConnected && !isBusy && selectedApps.isNotEmpty(),
                        onClick = { pendingAction = "forcestop" },
                        testTag = "app_mgr_forcestop_btn"
                    )
                    if (selectedApps.isNotEmpty()) {
                        TvSecondaryButton(
                            text = "Seçimi Temizle",
                            onClick = onClearSelection,
                            testTag = "app_mgr_clear_selection"
                        )
                    }
                }
            }
        }

        if (apps.isEmpty()) {
            item {
                TvPanelCard {
                    Text(
                        text = if (isConnected) "Bu kategoride listelenecek uygulama bulunamadı." else "Önce cihaz bağlantısı kurun.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvColors.TextSecondary
                    )
                }
            }
        } else {
            items(apps, key = { it.packageName }) { app ->
                TvFocusableCard(
                    onClick = { onToggleSelect(app.packageName) },
                    containerColor = if (app.isSelected) TvColors.PrimaryContainer else TvColors.Surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (app.isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = if (app.isSelected) "Seçili" else "Seçili değil",
                            tint = if (app.isSelected) TvColors.FocusCyan else TvColors.TextSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appLabel,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TvColors.TextSecondary
                            )
                        }
                        if (app.isRestricted) {
                            Text(
                                text = "Arka Plan Kısıtlı",
                                style = MaterialTheme.typography.labelLarge,
                                color = TvColors.WarningAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SystemSettingsScreen(
    isConnected: Boolean,
    settings: List<SystemSettingState>,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onToggleSetting: (SystemSettingSpec, Boolean) -> Unit,
    onApplyAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Sistem Ayarları",
                subtitle = "Her ayardan önce eski değer 'settings get' ile saklanır; Geri Alma ekranında eski haline döndürülebilir.",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvSecondaryButton(
                            text = "Yenile",
                            icon = Icons.Default.Refresh,
                            enabled = isConnected && !isBusy,
                            onClick = onRefresh,
                            testTag = "settings_refresh_button"
                        )
                        TvActionButton(
                            text = "Hepsini Optimize Et",
                            icon = Icons.Default.DoneAll,
                            enabled = isConnected && !isBusy,
                            onClick = onApplyAll,
                            testTag = "settings_apply_all_button"
                        )
                    }
                }
            )
        }

        items(settings, key = { it.spec.id }) { state ->
            TvFocusableCard(
                onClick = { onToggleSetting(state.spec, !state.isOptimized) },
                enabled = isConnected && !isBusy,
                containerColor = if (state.isOptimized) TvColors.PrimaryContainer else TvColors.Surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = if (state.isOptimized) TvColors.SuccessGreen else TvColors.FocusCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.spec.title,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.spec.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "settings ${state.spec.table} ${state.spec.key} • Mevcut: ${state.currentValue} • Hedef: ${state.spec.optimizedValue}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TvColors.FocusCyan
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = if (state.isOptimized) "OPTİMİZE (Kapat)" else "VARSAYILAN (Aç)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isOptimized) TvColors.SuccessGreen else TvColors.WarningAmber
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CleaningScreen(
    isConnected: Boolean,
    isRoot: Boolean,
    report: CleanReport?,
    isBusy: Boolean,
    onRunCleaning: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Temizlik",
                subtitle = "Önbellekleri, gereksiz logları ve arka plan süreçlerini temizler; öncesi/sonrası RAM ve disk farkını gösterir."
            )
        }
        item {
            TvPanelCard {
                Text(
                    text = "Çalıştırılacak Komutlar:",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• pm trim-caches 999G\n" +
                        "• am kill-all\n" +
                        "• logcat -b all -c\n" +
                        "• rm -rf /sdcard/Android/data/*/cache/*",
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                    color = TvColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isRoot) {
                        "Root Ek Komutları (Aktif): /data/tombstones/*, /data/anr/*, /data/system/dropbox/* temizliği + sync; drop_caches=3; compact_memory=1"
                    } else {
                        "Root Ek Komutları (Root yok - atlanacak): tombstones/anr/dropbox ve drop_caches"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isRoot) TvColors.SuccessGreen else TvColors.TextMuted
                )
                Spacer(modifier = Modifier.height(20.dp))
                TvActionButton(
                    text = if (isBusy) "Temizleniyor..." else "Temizliği Başlat",
                    icon = Icons.Default.CleaningServices,
                    enabled = isConnected && !isBusy,
                    onClick = onRunCleaning,
                    testTag = "cleaning_start_button"
                )
            }
        }

        if (report != null) {
            item {
                TvPanelCard(
                    containerColor = TvColors.BackgroundElevated,
                    borderColor = TvColors.SuccessGreen
                ) {
                    Text(
                        text = "Temizlik Raporu",
                        style = MaterialTheme.typography.titleLarge,
                        color = TvColors.SuccessGreen
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("İşlem Öncesi", style = MaterialTheme.typography.titleMedium, color = TvColors.TextSecondary)
                            Text("Boş Disk: ${report.before.diskAvailable}", style = MaterialTheme.typography.headlineMedium)
                            Text("Kullanılabilir RAM: ${report.before.ramAvailableMb} MB", style = MaterialTheme.typography.bodyLarge)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("İşlem Sonrası", style = MaterialTheme.typography.titleMedium, color = TvColors.FocusCyan)
                            Text("Boş Disk: ${report.after.diskAvailable}", style = MaterialTheme.typography.headlineMedium, color = TvColors.SuccessGreen)
                            Text("Kullanılabilir RAM: ${report.after.ramAvailableMb} MB", style = MaterialTheme.typography.bodyLarge, color = TvColors.SuccessGreen)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    report.stepSummaries.forEach { step ->
                        Text(
                            text = "• $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvColors.TextPrimary
                        )
                    }
                }
            }
        }
    }
}
