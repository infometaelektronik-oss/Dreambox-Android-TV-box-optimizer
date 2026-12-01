package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.TvOptimizerApp
import com.example.domain.AnimationScales
import com.example.domain.OptimizationProgress
import com.example.domain.SystemStatusSnapshot
import com.example.shell.ConnectionStatus
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvConfirmationDialog
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvMetricBarCard
import com.example.ui.components.TvPanelCard
import com.example.ui.components.TvSectionHeader
import com.example.ui.theme.TvColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun StatusScreen(
    connectionStatus: ConnectionStatus,
    snapshot: SystemStatusSnapshot,
    onRefresh: () -> Unit,
    onOpenConnectionWizard: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Sistem Durumu",
                subtitle = "${TvOptimizerApp.deviceSummary} • Son güncelleme: ${snapshot.lastUpdatedText} (3 sn otomatik)",
                action = {
                    TvActionButton(
                        text = "Yenile",
                        icon = Icons.Default.Refresh,
                        onClick = onRefresh,
                        enabled = connectionStatus.isConnected,
                        testTag = "status_refresh_button"
                    )
                }
            )
        }

        if (!connectionStatus.isConnected) {
            item {
                TvPanelCard(
                    containerColor = TvColors.ErrorBg,
                    borderColor = TvColors.ErrorRed
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cihaz Bağlantısı Yok",
                                style = MaterialTheme.typography.titleLarge,
                                color = TvColors.ErrorRed
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = connectionStatus.lastError
                                    ?: "ADB, Shizuku veya Root bağlantısı kurulamadı. Gerçek verileri okumak için bağlantı kurun.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvColors.TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        TvActionButton(
                            text = "Bağlantı Ayarla",
                            onClick = onOpenConnectionWizard,
                            containerColor = TvColors.WarningAmber,
                            testTag = "status_open_wizard_button"
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TvMetricBarCard(
                    title = "RAM Kullanımı",
                    primaryValue = "${snapshot.memUsedMb} / ${snapshot.memTotalMb} MB",
                    secondaryValue = "Kullanılabilir: ${snapshot.memAvailableMb} MB",
                    ratio = snapshot.memUsedRatio,
                    barColor = if (snapshot.memUsedRatio > 0.85f) TvColors.ErrorRed else TvColors.FocusCyan,
                    modifier = Modifier.weight(1f)
                )
                TvMetricBarCard(
                    title = "Swap / ZRAM",
                    primaryValue = "${snapshot.swapUsedMb} / ${snapshot.swapTotalMb} MB",
                    secondaryValue = "Boş Swap: ${snapshot.swapFreeMb} MB",
                    ratio = snapshot.swapUsedRatio,
                    barColor = TvColors.WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                TvMetricBarCard(
                    title = "Depolama (/data)",
                    primaryValue = "${snapshot.disk.used} / ${snapshot.disk.total}",
                    secondaryValue = "Boş Alan: ${snapshot.disk.available}",
                    ratio = snapshot.disk.usePercent / 100f,
                    barColor = if (snapshot.disk.usePercent > 85) TvColors.ErrorRed else TvColors.SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TvPanelCard(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = null,
                            tint = TvColors.FocusCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CPU ve Uygulamalar",
                            style = MaterialTheme.typography.titleMedium,
                            color = TvColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Governor: ${snapshot.cpuGovernor}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Anlık Frekans: ${snapshot.cpuCurFreqMhz} MHz",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvColors.FocusCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Kullanıcı Uygulaması (-3): ${snapshot.userAppsCount}   •   Devre Dışı (-d): ${snapshot.disabledAppsCount}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                TvPanelCard(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = null,
                            tint = TvColors.WarningAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sıcaklık Sensörleri",
                            style = MaterialTheme.typography.titleMedium,
                            color = TvColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (snapshot.thermalZones.isEmpty()) {
                        Text(
                            text = "Sensör verisi okunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvColors.TextMuted
                        )
                    } else {
                        snapshot.thermalZones.take(5).forEach { zone ->
                            val tempColor = when {
                                zone.tempCelsius >= 75f -> TvColors.ErrorRed
                                zone.tempCelsius >= 60f -> TvColors.WarningAmber
                                else -> TvColors.SuccessGreen
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = zone.name,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = String.format("%.1f °C", zone.tempCelsius),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tempColor
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "En Çok RAM Kullanan 10 İşlem (dumpsys meminfo)",
                style = MaterialTheme.typography.titleLarge,
                color = TvColors.TextPrimary
            )
        }

        if (snapshot.topRamProcesses.isEmpty()) {
            item {
                TvPanelCard {
                    Text(
                        text = "İşlem listesi henüz alınmadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvColors.TextMuted
                    )
                }
            }
        } else {
            itemsIndexed(snapshot.topRamProcesses) { idx, proc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TvColors.Surface)
                        .border(1.dp, TvColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}. ${proc.processName} (PID: ${proc.pid})",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${proc.pssKb / 1024} MB (${proc.pssKb} KB)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TvColors.FocusCyan
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun QuickOptScreen(
    isConnected: Boolean,
    progress: OptimizationProgress,
    onStartQuickOpt: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Hızlı Optimizasyon",
                subtitle = "Cihazı hızlandırmak için animasyonları 0.5x yapar ve geçici önbellekleri temizler."
            )
        }
        item {
            TvPanelCard {
                Text(
                    text = "Uygulanacak Adımlar:",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "1. Pencere, geçiş ve animatör ölçeklerini 0.5 değerine ayarlama (önceki değerler Geri Alma için kaydedilir)\n" +
                        "2. Sistem ve uygulama önbelleklerini temizleme (pm trim-caches, am kill-all, logcat -c, Android/data cache)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))
                TvActionButton(
                    text = if (progress.isRunning) "Çalışıyor..." else "Hızlı Optimizasyonu Başlat",
                    icon = Icons.Default.Bolt,
                    enabled = isConnected && !progress.isRunning,
                    onClick = onStartQuickOpt,
                    testTag = "start_quick_opt_button"
                )
            }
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
fun FullOptScreen(
    isConnected: Boolean,
    isRoot: Boolean,
    progress: OptimizationProgress,
    onStartFullOpt: () -> Unit
) {
    var showConfirm by remember { mutableStateOf(false) }

    val plannedSteps = remember(isRoot) {
        buildList {
            add("1. Animasyon ölçeklerini 0.5x yap (önceki değerler kaydedilir)")
            add("2. 9 adet arka plan/tarama/dondurucu sistem ayarını uygula")
            add("3. Güvenli listedeki etkin gereksiz uygulamaları devre dışı bırak (pm disable-user)")
            add("4. Önbellek, log ve bellek temizliği yap")
            add("5. Tüm uygulamaları speed-profile ile derle (dex, 5-20 dk sürebilir)")
            add("6. Depolama bakımı (sm idle-maint run / fstrim) çalıştır")
            if (isRoot) {
                add("7. Çekirdek VM bellek profilini (swappiness=80) ve read-ahead=512 ayarla (root)")
            } else {
                add("7. Çekirdek/CPU ayarları (root olmadığı için atlanacak)")
            }
        }
    }

    if (showConfirm) {
        TvConfirmationDialog(
            title = "Tam Optimizasyon Onayı",
            description = "Aşağıdaki optimizasyon adımları sırayla çalıştırılacaktır. Dex derleme adımı nedeniyle işlem 5-20 dakika sürebilir.",
            items = plannedSteps,
            confirmText = "Tam Optimizasyonu Başlat",
            isDangerous = true,
            onConfirm = onStartFullOpt,
            onDismiss = { showConfirm = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Tam Optimizasyon",
                subtitle = "2 GB RAM / 16 GB Depolama Android TV kutusu için kapsamlı tek tuş bakım."
            )
        }
        item {
            TvPanelCard {
                Text(
                    text = "Planlanan İşlemler",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(10.dp))
                plannedSteps.forEach { step ->
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvColors.TextSecondary,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                TvActionButton(
                    text = if (progress.isRunning) "Tam Optimizasyon Sürüyor..." else "Tam Optimizasyonu Başlat",
                    icon = Icons.Default.RocketLaunch,
                    enabled = isConnected && !progress.isRunning,
                    onClick = { showConfirm = true },
                    testTag = "start_full_opt_button"
                )
            }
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
fun ProgressReportCard(progress: OptimizationProgress) {
    TvPanelCard(
        containerColor = TvColors.BackgroundElevated,
        borderColor = if (progress.isFinished) TvColors.SuccessGreen else TvColors.FocusCyan
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (progress.isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = TvColors.FocusCyan,
                    strokeWidth = 3.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = TvColors.SuccessGreen,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = progress.currentStepLabel,
                style = MaterialTheme.typography.titleLarge,
                color = TvColors.TextPrimary
            )
        }
        if (progress.totalSteps > 0) {
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (progress.currentStepIndex.toFloat() / progress.totalSteps).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (progress.isFinished) TvColors.SuccessGreen else TvColors.FocusCyan,
                trackColor = TvColors.Surface
            )
        }
        if (progress.reportLines.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Sonuç Raporu:",
                style = MaterialTheme.typography.titleMedium,
                color = TvColors.FocusCyan
            )
            Spacer(modifier = Modifier.height(6.dp))
            progress.reportLines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvColors.TextPrimary,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AnimationsScreen(
    isConnected: Boolean,
    scales: AnimationScales,
    isBusy: Boolean,
    onSelectScale: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            TvSectionHeader(
                title = "Animasyonlar",
                subtitle = "Pencere, geçiş ve animatör süre ölçeklerinin üçünü birlikte ayarlar."
            )
        }
        item {
            TvPanelCard {
                Text(
                    text = "Mevcut Değerler",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "window_animation_scale: ${scales.windowScale}   |   transition_animation_scale: ${scales.transitionScale}   |   animator_duration_scale: ${scales.animatorScale}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvColors.FocusCyan
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val options = listOf(
                    Triple("0", "0x (Kapalı)", "Animasyonları tamamen kapatır. En seri tepkiyi verir."),
                    Triple("0.5", "0.5x (Hızlı - Önerilen)", "Akıcılığı korurken menü geçişlerini iki kat hızlandırır."),
                    Triple("1", "1x (Varsayılan)", "Android TV standart animasyon hızına geri döner.")
                )
                options.forEach { (value, title, desc) ->
                    val isCurrent = scales.windowScale == value &&
                        scales.transitionScale == value &&
                        scales.animatorScale == value
                    TvFocusableCard(
                        onClick = { onSelectScale(value) },
                        enabled = isConnected && !isBusy,
                        containerColor = if (isCurrent) TvColors.PrimaryContainer else TvColors.Surface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Animation,
                                contentDescription = null,
                                tint = if (isCurrent) TvColors.SuccessGreen else TvColors.FocusCyan,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvColors.TextSecondary
                        )
                        if (isCurrent) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "✓ Şu an aktif",
                                style = MaterialTheme.typography.labelLarge,
                                color = TvColors.SuccessGreen
                            )
                        }
                    }
                }
            }
        }
    }
}
