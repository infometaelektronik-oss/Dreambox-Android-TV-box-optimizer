package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.shell.ConnectionStatus
import com.example.shell.LogEntry
import com.example.ui.theme.TvColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvSectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = TvColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = TvColors.TextSecondary
            )
        }
        if (action != null) {
            Spacer(modifier = Modifier.width(16.dp))
            action()
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = TvColors.PrimaryBlue,
    testTag: String? = null
) {
    val finalModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = finalModifier.height(52.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = ButtonDefaults.scale(focusedScale = 1.04f),
        border = ButtonDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(3.dp, TvColors.FocusCyan),
                shape = RoundedCornerShape(12.dp)
            )
        ),
        colors = ButtonDefaults.colors(
            containerColor = containerColor,
            contentColor = TvColors.Background,
            focusedContainerColor = TvColors.FocusCyan,
            focusedContentColor = TvColors.Background,
            disabledContainerColor = TvColors.SurfaceDisabled,
            disabledContentColor = TvColors.TextMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val finalModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = finalModifier.height(52.dp),
        shape = OutlinedButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = OutlinedButtonDefaults.scale(focusedScale = 1.04f),
        border = OutlinedButtonDefaults.border(
            border = Border(BorderStroke(1.5.dp, TvColors.BorderSubtle), shape = RoundedCornerShape(12.dp)),
            focusedBorder = Border(BorderStroke(3.dp, TvColors.FocusCyan), shape = RoundedCornerShape(12.dp))
        ),
        colors = OutlinedButtonDefaults.colors(
            containerColor = TvColors.SurfaceVariant,
            contentColor = TvColors.TextPrimary,
            focusedContainerColor = TvColors.PrimaryContainer,
            focusedContentColor = TvColors.TextPrimary,
            disabledContainerColor = TvColors.SurfaceDisabled,
            disabledContentColor = TvColors.TextMuted
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvPanelCard(
    modifier: Modifier = Modifier,
    containerColor: Color = TvColors.Surface,
    borderColor: Color = TvColors.BorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = SurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = TvColors.TextPrimary
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvFocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = TvColors.Surface,
    focusedContainerColor: Color = TvColors.SurfaceVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, TvColors.BorderSubtle), shape = RoundedCornerShape(16.dp)),
            focusedBorder = Border(BorderStroke(3.dp, TvColors.FocusCyan), shape = RoundedCornerShape(16.dp)),
            disabledBorder = Border(BorderStroke(1.dp, TvColors.SurfaceDisabled), shape = RoundedCornerShape(16.dp))
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = TvColors.TextPrimary,
            focusedContainerColor = focusedContainerColor,
            focusedContentColor = TvColors.TextPrimary,
            disabledContainerColor = TvColors.SurfaceDisabled,
            disabledContentColor = TvColors.TextMuted
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvMetricBarCard(
    title: String,
    primaryValue: String,
    secondaryValue: String,
    ratio: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = ratio.coerceIn(0f, 1f)
    TvPanelCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TvColors.TextSecondary
            )
            Text(
                text = "${(clamped * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = barColor,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = primaryValue,
            style = MaterialTheme.typography.headlineMedium,
            color = TvColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(TvColors.BackgroundElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(RoundedCornerShape(7.dp))
                    .background(barColor)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = secondaryValue,
            style = MaterialTheme.typography.bodyMedium,
            color = TvColors.TextSecondary
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvActionFeedbackBanner(
    message: String?,
    isBusy: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (message.isNullOrBlank() && !isBusy) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TvColors.PrimaryContainer)
            .border(1.dp, TvColors.FocusCyan, RoundedCornerShape(12.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = TvColors.FocusCyan,
                strokeWidth = 3.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = message.orEmpty(),
            style = MaterialTheme.typography.bodyLarge,
            color = TvColors.TextPrimary
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvConfirmationDialog(
    title: String,
    description: String,
    items: List<String> = emptyList(),
    confirmText: String = "Onayla ve Başlat",
    isDangerous: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        cancelFocus.requestFocus()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 520.dp, max = 780.dp)
                .padding(24.dp)
                .border(2.dp, if (isDangerous) TvColors.WarningAmber else TvColors.FocusCyan, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = SurfaceDefaults.colors(containerColor = TvColors.Surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(28.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isDangerous) TvColors.WarningAmber else TvColors.FocusCyan,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TvColors.TextPrimary
                    )
                }

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvColors.TextSecondary
                )

                if (items.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TvColors.BackgroundElevated)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items.forEach { item ->
                            Text(
                                text = "• $item",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvColors.TextPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvSecondaryButton(
                        text = "İptal",
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(cancelFocus),
                        testTag = "dialog_cancel_button"
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    TvActionButton(
                        text = confirmText,
                        onClick = {
                            onDismiss()
                            onConfirm()
                        },
                        containerColor = if (isDangerous) TvColors.WarningAmber else TvColors.PrimaryBlue,
                        testTag = "dialog_confirm_button"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ConnectionWizardDialog(
    status: ConnectionStatus,
    onAutoConnect: () -> Unit,
    onConnectCustom: (host: String, port: Int) -> Unit,
    onPairWireless: (host: String, pairPort: Int, code: String, connectPort: Int) -> Unit,
    onRequestShizuku: () -> Unit,
    onTryAdbRoot: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    var host by remember { mutableStateOf("127.0.0.1") }
    var connectPort by remember { mutableStateOf("5555") }
    var pairPort by remember { mutableStateOf("") }
    var pairCode by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 620.dp, max = 920.dp)
                .padding(24.dp)
                .border(2.dp, TvColors.FocusCyan, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = SurfaceDefaults.colors(containerColor = TvColors.Surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(28.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cihaz İçi ADB / Shizuku / Root Bağlantısı",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TvColors.TextPrimary
                    )
                    TvSecondaryButton(
                        text = "Kapat",
                        icon = Icons.Default.Close,
                        onClick = onDismiss,
                        testTag = "close_connection_dialog"
                    )
                }

                // Step-by-step TV instructions
                TvPanelCard(containerColor = TvColors.BackgroundElevated) {
                    Text(
                        text = "İlk Bağlantı ve TV Onayı Rehberi",
                        style = MaterialTheme.typography.titleMedium,
                        color = TvColors.FocusCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "1. TV Ayarları > Cihaz Tercihleri > Hakkında bölümünden Derleme numarasına 7 kez basıp Geliştirici Seçeneklerini açın.\n" +
                            "2. Geliştirici Seçenekleri içinde 'USB hata ayıklama' ve varsa 'Ağ üzerinden hata ayıklama' (port 5555) seçeneğini açın.\n" +
                            "3. İlk bağlantıda TV ekranında 'USB hata ayıklamaya izin verilsin mi?' penceresi çıkar. Kumandayla 'Bu bilgisayardan her zaman izin ver' kutucuğunu işaretleyip Tamam'a basın.\n" +
                            "4. 5555 portu kapalıysa aşağıdan Kablosuz Hata Ayıklama (Eşleştirme kodu + port) bilgilerini girin veya Shizuku kullanın.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvColors.TextSecondary
                    )
                }

                if (!status.lastError.isNullOrBlank()) {
                    TvPanelCard(
                        containerColor = TvColors.ErrorBg,
                        borderColor = TvColors.ErrorRed
                    ) {
                        Text(
                            text = "Gerçek Bağlantı Hatası:",
                            style = MaterialTheme.typography.titleMedium,
                            color = TvColors.ErrorRed
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = status.lastError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvColors.TextPrimary
                        )
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvColors.ErrorRed
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvActionButton(
                        text = "Otomatik Bağlan (ADB → Shizuku → Root)",
                        icon = Icons.Default.Refresh,
                        onClick = onAutoConnect,
                        testTag = "auto_connect_button"
                    )
                    TvSecondaryButton(
                        text = "Shizuku İzni İste",
                        onClick = onRequestShizuku,
                        testTag = "request_shizuku_button"
                    )
                    if (status.isConnected && !status.isRoot) {
                        TvSecondaryButton(
                            text = "adbd Root Dene",
                            onClick = onTryAdbRoot,
                            testTag = "try_adb_root_button"
                        )
                    }
                }

                // Direct & Wireless ADB inputs
                TvPanelCard(containerColor = TvColors.BackgroundElevated) {
                    Text(
                        text = "Özel Port veya Kablosuz Hata Ayıklama Eşleştirmesi",
                        style = MaterialTheme.typography.titleMedium,
                        color = TvColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TvColors.TextPrimary,
                        unfocusedTextColor = TvColors.TextPrimary,
                        focusedBorderColor = TvColors.FocusCyan,
                        unfocusedBorderColor = TvColors.BorderSubtle,
                        focusedLabelColor = TvColors.FocusCyan,
                        unfocusedLabelColor = TvColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it },
                            label = { Text("IP Adresi", color = TvColors.TextSecondary) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = connectPort,
                            onValueChange = { connectPort = it },
                            label = { Text("Bağlantı Portu", color = TvColors.TextSecondary) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = pairPort,
                            onValueChange = { pairPort = it },
                            label = { Text("Eşleştirme Portu", color = TvColors.TextSecondary) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pairCode,
                            onValueChange = { pairCode = it },
                            label = { Text("6 Haneli Eşleştirme Kodu", color = TvColors.TextSecondary) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvSecondaryButton(
                            text = "IP:Port ile Bağlan",
                            onClick = {
                                val p = connectPort.toIntOrNull()
                                if (p == null || p !in 1..65535) {
                                    localError = "Geçerli bir bağlantı portu girin (örn. 5555)."
                                } else {
                                    localError = null
                                    onConnectCustom(host, p)
                                }
                            },
                            testTag = "connect_custom_port_button"
                        )
                        TvActionButton(
                            text = "Kablosuz Eşleştir ve Bağlan",
                            onClick = {
                                val pp = pairPort.toIntOrNull()
                                val cp = connectPort.toIntOrNull()
                                if (pp == null || cp == null || pairCode.isBlank()) {
                                    localError = "Eşleştirme portu, 6 haneli kod ve bağlantı portunu doldurun."
                                } else {
                                    localError = null
                                    onPairWireless(host, pp, pairCode, cp)
                                }
                            },
                            testTag = "pair_wireless_button"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LiveLogPanel(
    logs: List<LogEntry>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(TvColors.BackgroundElevated)
            .border(1.dp, TvColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = TvColors.FocusCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Canlı Günlük",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvColors.TextPrimary
                )
            }
            TvSecondaryButton(
                text = "Temizle",
                icon = Icons.Default.DeleteSweep,
                onClick = onClear,
                modifier = Modifier.height(40.dp),
                testTag = "clear_logs_button"
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Henüz çalıştırılan komut yok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs, key = { it.id }) { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TvColors.Surface)
                            .border(
                                1.dp,
                                if (entry.isSuccess) TvColors.BorderSubtle else TvColors.ErrorRed,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (entry.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                    contentDescription = null,
                                    tint = if (entry.isSuccess) TvColors.SuccessGreen else TvColors.ErrorRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${entry.timestamp} • ${entry.durationMs}ms",
                                    fontSize = 12.sp,
                                    color = TvColors.TextMuted
                                )
                            }
                            Text(
                                text = "kod=${entry.exitCode}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (entry.isSuccess) TvColors.SuccessGreen else TvColors.ErrorRed
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$ ${entry.command}",
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = TvColors.FocusCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.output,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TvColors.TextSecondary,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
