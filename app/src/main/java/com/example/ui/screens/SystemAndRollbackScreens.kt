package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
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
import com.example.data.OptimizationHistory
import com.example.domain.KernelCpuState
import com.example.domain.OptimizationProgress
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvConfirmationDialog
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvPanelCard
import com.example.ui.components.TvSecondaryButton
import com.example.ui.components.TvSectionHeader
import com.example.ui.theme.TvColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DexFstrimScreen(
    isConnected: Boolean,
    progress: OptimizationProgress,
    isBusy: Boolean,
    onRunDex: (String) -> Unit,
    onRunFstrimOnly: () -> Unit
) {
    var pendingMode by remember { mutableStateOf<String?>(null) }

    pendingMode?.let { mode ->
        val (title, desc) = when (mode) {
            "speed-profile" -> "Dex Derleme: speed-profile (Önerilen)" to
                "cmd package compile -m speed-profile -a, ardından cmd package bg-dexopt-job ve sm idle-maint run çalıştırılır. Bu işlem 5-20 dakika sürebilir (zaman aşımı 1 saat). İşlem boyunca ilerleme göstergesi ekranda kalacaktır."
            "speed" -> "Dex Derleme: speed (Tam Derleme)" to
                "cmd package compile -m speed -a, ardından cmd package bg-dexopt-job ve sm idle-maint run çalıştırılır. 16 GB depolamada daha fazla yer kullanır ve 5-20 dakika sürebilir."
            else -> "Dex Derlemesini Sıfırla" to
                "cmd package compile --reset -a ve sm idle-maint run çalıştırılır. Derlenen tüm profiller sıfırlanır."
        }
        TvConfirmationDialog(
            title = title,
            description = desc,
            confirmText = "Başlat",
            isDangerous = mode != "reset",
            onConfirm = { onRunDex(mode) },
            onDismiss = { pendingMode = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Derleme (dex) ve fstrim",
                subtitle = "Uygulama açılış hızını artırır ve depolama bloklarını optimize eder."
            )
        }
        item {
            TvPanelCard(
                containerColor = TvColors.WarningBg,
                borderColor = TvColors.WarningAmber
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = TvColors.WarningAmber,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Bilgi: speed-profile ve speed derlemeleri cihazdaki uygulama sayısına göre 5-20 dakika sürebilir (zaman aşımı 1 saat). İşlem boyunca ekranda ilerleme göstergesi görünür; cihazı kapatmayın.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvColors.TextPrimary
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TvFocusableCard(
                    onClick = { pendingMode = "speed-profile" },
                    enabled = isConnected && !progress.isRunning && !isBusy,
                    containerColor = TvColors.PrimaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = TvColors.FocusCyan, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("speed-profile (Önerilen)", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Sık kullanılan kod yollarını derler + bg-dexopt-job + sm idle-maint run.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                TvFocusableCard(
                    onClick = { pendingMode = "speed" },
                    enabled = isConnected && !progress.isRunning && !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = TvColors.WarningAmber, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("speed (Tam Derleme)", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Tüm uygulamaları tam derler (daha fazla depolama alanı kullanır) + fstrim.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                TvFocusableCard(
                    onClick = { pendingMode = "reset" },
                    enabled = isConnected && !progress.isRunning && !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TvColors.TextSecondary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Sıfırla (--reset)", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "cmd package compile --reset -a ile derlenmiş dex profillerini sıfırlar.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            TvSecondaryButton(
                text = "Yalnızca fstrim / Depolama Bakımı Çalıştır (sm idle-maint run)",
                icon = Icons.Default.Storage,
                enabled = isConnected && !progress.isRunning && !isBusy,
                onClick = onRunFstrimOnly,
                testTag = "fstrim_only_button"
            )
        }

        if (progress.isRunning || progress.isFinished) {
            item {
                ProgressReportCard(progress = progress)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun KernelCpuScreen(
    isConnected: Boolean,
    isRoot: Boolean,
    state: KernelCpuState,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onTryAdbRoot: () -> Unit,
    onApplyBalanced: () -> Unit,
    onSelectGovernor: (String) -> Unit
) {
    var pendingPerformanceGov by remember { mutableStateOf(false) }

    if (pendingPerformanceGov) {
        TvConfirmationDialog(
            title = "Isınma Uyarısı: Performance Modu",
            description = "'performance' CPU governor'ı tüm çekirdekleri sürekli en yüksek frekansta tutar. Allwinner H618 işlemcide aşırı ısınmaya ve termal kısılmaya (throttling) yol açabilir. Devam edilsin mi?",
            confirmText = "Yine de Uygula",
            isDangerous = true,
            onConfirm = { onSelectGovernor("performance") },
            onDismiss = { pendingPerformanceGov = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Çekirdek ve CPU (Root)",
                subtitle = "VM bellek parametreleri, mmcblk read-ahead ve CPU frekans yöneticisi.",
                action = {
                    if (isRoot) {
                        TvSecondaryButton(
                            text = "Değerleri Oku",
                            icon = Icons.Default.Refresh,
                            enabled = isConnected && !isBusy,
                            onClick = onRefresh,
                            testTag = "kernel_refresh_button"
                        )
                    }
                }
            )
        }

        item {
            TvPanelCard(
                containerColor = TvColors.WarningBg,
                borderColor = TvColors.WarningAmber
            ) {
                Text(
                    text = "⚠ Bu ayarlar yeniden başlatınca sıfırlanır.",
                    style = MaterialTheme.typography.titleLarge,
                    color = TvColors.WarningAmber
                )
            }
        }

        if (!isRoot) {
            item {
                TvPanelCard(
                    containerColor = TvColors.SurfaceDisabled,
                    borderColor = TvColors.TextMuted
                ) {
                    Text(
                        text = "Root Yetkisi Gerekli (Devre Dışı)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TvColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Mevcut bağlantıda uid=0 (root) yetkisi bulunmuyor. /proc/sys/vm ve cpufreq düğümlerine yazmak için root yetkisi gerekir.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvColors.TextSecondary
                    )
                    if (isConnected) {
                        Spacer(modifier = Modifier.height(14.dp))
                        TvActionButton(
                            text = "adbd Root Yetkisine Geçmeyi Dene",
                            onClick = onTryAdbRoot,
                            containerColor = TvColors.WarningAmber,
                            testTag = "kernel_try_adb_root_button"
                        )
                    }
                }
            }
        } else {
            item {
                TvPanelCard {
                    Text(
                        text = "Mevcut Çekirdek Değerleri",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "swappiness: ${state.swappiness}   •   vfs_cache_pressure: ${state.vfsCachePressure}   •   page-cluster: ${state.pageCluster}\n" +
                            "dirty_ratio: ${state.dirtyRatio}   •   dirty_background_ratio: ${state.dirtyBackgroundRatio}   •   read_ahead_kb: ${state.readAheadKb}\n" +
                            "Aktif CPU Governor: ${state.currentGovernor}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = FontFamily.Monospace,
                        color = TvColors.FocusCyan
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    TvActionButton(
                        text = "Dengeli Profil + Read-Ahead 512 Uygula",
                        icon = Icons.Default.DeveloperBoard,
                        enabled = !isBusy,
                        onClick = onApplyBalanced,
                        testTag = "kernel_apply_balanced_button"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Hedef: swappiness=80, page-cluster=0, vfs_cache_pressure=80, dirty_ratio=15, dirty_background_ratio=5, mmcblk read_ahead_kb=512",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvColors.TextSecondary
                    )
                }
            }

            item {
                TvPanelCard {
                    Text(
                        text = "CPU Governor Seçimi (Tüm Çekirdeklere Uygulanır)",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (state.availableGovernors.isEmpty()) {
                        Text(
                            text = "Kullanılabilir governor listesi okunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvColors.TextMuted
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            state.availableGovernors.forEach { gov ->
                                val isActive = gov == state.currentGovernor
                                val isPerf = gov.equals("performance", ignoreCase = true)
                                TvFocusableCard(
                                    onClick = {
                                        if (isPerf) pendingPerformanceGov = true else onSelectGovernor(gov)
                                    },
                                    enabled = !isBusy,
                                    containerColor = if (isActive) TvColors.PrimaryContainer else TvColors.BackgroundElevated,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = gov,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPerf) TvColors.WarningAmber else TvColors.TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = when {
                                            isActive -> "✓ Aktif"
                                            isPerf -> "⚠ Isınma riski"
                                            else -> "Seç"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isActive) TvColors.SuccessGreen else TvColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun RollbackScreen(
    isConnected: Boolean,
    history: OptimizationHistory,
    isBusy: Boolean,
    onRollbackSettings: () -> Unit,
    onRollbackPackages: () -> Unit,
    onRollbackRestricted: () -> Unit,
    onRollbackDex: () -> Unit,
    onRollbackAll: () -> Unit
) {
    var confirmAll by remember { mutableStateOf(false) }

    if (confirmAll) {
        TvConfirmationDialog(
            title = "Tüm Değişiklikleri Geri Al",
            description = "Kaydedilen tüm ayarlar eski değerine döndürülecek ('null' olanlar silinecek), devre dışı paketler açılacak ve arka plan kısıtları kaldırılacak.",
            confirmText = "Hepsini Geri Al",
            isDangerous = true,
            onConfirm = onRollbackAll,
            onDismiss = { confirmAll = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Geri Alma",
                subtitle = "Uygulama içinde saklanan eski ayar değerleri, kapatılan paketler ve kısıtları geri yükler."
            )
        }

        item {
            TvPanelCard {
                Text(
                    text = "Kayıtlı Değişiklik Özeti",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "• Saklanan eski sistem/animasyon ayarı: ${history.savedSettings.size}\n" +
                        "• Devre dışı bırakılan paket: ${history.disabledPackages.size}\n" +
                        "• Arka planı kısıtlanan paket: ${history.restrictedPackages.size}\n" +
                        "• Dex derleme kaydı: ${if (history.dexCompiled) "Derlendi" else "Yok"}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                TvActionButton(
                    text = "Hepsini Geri Al",
                    icon = Icons.Default.History,
                    enabled = isConnected && !isBusy,
                    containerColor = TvColors.WarningAmber,
                    onClick = { confirmAll = true },
                    testTag = "rollback_all_button"
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TvFocusableCard(
                    onClick = onRollbackSettings,
                    enabled = isConnected && !isBusy && history.savedSettings.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ayarları Eski Haline Getir", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${history.savedSettings.size} kayıtlı ayar", style = MaterialTheme.typography.bodyMedium)
                }
                TvFocusableCard(
                    onClick = onRollbackPackages,
                    enabled = isConnected && !isBusy && history.disabledPackages.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Devre Dışı Paketleri Aç", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("pm enable (${history.disabledPackages.size} paket)", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TvFocusableCard(
                    onClick = onRollbackRestricted,
                    enabled = isConnected && !isBusy && history.restrictedPackages.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Arka Plan Kısıtlarını Kaldır", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${history.restrictedPackages.size} paket", style = MaterialTheme.typography.bodyMedium)
                }
                TvFocusableCard(
                    onClick = onRollbackDex,
                    enabled = isConnected && !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Dex Derlemesini Sıfırla", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("cmd package compile --reset -a", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun RebootScreen(
    isConnected: Boolean,
    isBusy: Boolean,
    onReboot: (String) -> Unit
) {
    var pendingRebootMode by remember { mutableStateOf<String?>(null) }

    pendingRebootMode?.let { mode ->
        val label = when (mode) {
            "recovery" -> "Kurtarma (Recovery) Modunda Yeniden Başlat"
            "userspace" -> "Hızlı (Userspace) Yeniden Başlat"
            else -> "Normal Yeniden Başlat"
        }
        TvConfirmationDialog(
            title = label,
            description = "TV kutusu yeniden başlatılacak ve aktif bağlantı kapanacak. Devam etmek istiyor musunuz?",
            confirmText = "Yeniden Başlat",
            isDangerous = true,
            onConfirm = { onReboot(mode) },
            onDismiss = { pendingRebootMode = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Yeniden Başlat",
                subtitle = "Büyük sistem değişikliklerinden sonra TV kutusunu temiz şekilde yeniden başlatın."
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TvFocusableCard(
                    onClick = { pendingRebootMode = "normal" },
                    enabled = isConnected && !isBusy,
                    containerColor = TvColors.PrimaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = TvColors.FocusCyan, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Normal Yeniden Başlat", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Cihazı standart şekilde yeniden başlatır (reboot).", style = MaterialTheme.typography.bodyMedium)
                }

                TvFocusableCard(
                    onClick = { pendingRebootMode = "userspace" },
                    enabled = isConnected && !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TvColors.SuccessGreen, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Hızlı Yeniden Başlat", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Android sistem katmanını yeniden başlatır (svc power reboot).", style = MaterialTheme.typography.bodyMedium)
                }

                TvFocusableCard(
                    onClick = { pendingRebootMode = "recovery" },
                    enabled = isConnected && !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = TvColors.WarningAmber, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Kurtarma Modu (Recovery)", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Cihazı kurtarma menüsünde yeniden başlatır (reboot recovery).", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
