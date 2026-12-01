package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OptimizationHistory
import com.example.data.OptimizationHistoryStore
import com.example.domain.AnimationScales
import com.example.domain.BloatwareStatusItem
import com.example.domain.CleanReport
import com.example.domain.KernelCpuState
import com.example.domain.ManagedAppItem
import com.example.domain.NavScreen
import com.example.domain.OptimizationProgress
import com.example.domain.OptimizerRepository
import com.example.domain.SystemCatalog
import com.example.domain.SystemSettingSpec
import com.example.domain.SystemSettingState
import com.example.domain.SystemStatusSnapshot
import com.example.shell.ConnectionStatus
import com.example.shell.LogEntry
import com.example.shell.UnifiedShellManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class OptimizerViewModel(application: Application) : AndroidViewModel(application) {

    val shellManager = UnifiedShellManager(application)
    private val historyStore = OptimizationHistoryStore(application)
    private val repository = OptimizerRepository(application, shellManager, historyStore)

    val connectionStatus: StateFlow<ConnectionStatus> = shellManager.status
    val logs: StateFlow<List<LogEntry>> = shellManager.logs
    val history: StateFlow<OptimizationHistory> = historyStore.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OptimizationHistory()
    )

    private val _currentScreen = MutableStateFlow(NavScreen.STATUS)
    val currentScreen: StateFlow<NavScreen> = _currentScreen.asStateFlow()

    private val _statusSnapshot = MutableStateFlow(SystemStatusSnapshot())
    val statusSnapshot: StateFlow<SystemStatusSnapshot> = _statusSnapshot.asStateFlow()

    private val _animationScales = MutableStateFlow(AnimationScales())
    val animationScales: StateFlow<AnimationScales> = _animationScales.asStateFlow()

    private val _systemSettings = MutableStateFlow<List<SystemSettingState>>(
        SystemCatalog.SYSTEM_SETTINGS_LIST.map { SystemSettingState(it) }
    )
    val systemSettings: StateFlow<List<SystemSettingState>> = _systemSettings.asStateFlow()

    private val _bloatwareItems = MutableStateFlow<List<BloatwareStatusItem>>(emptyList())
    val bloatwareItems: StateFlow<List<BloatwareStatusItem>> = _bloatwareItems.asStateFlow()

    private val _managedApps = MutableStateFlow<List<ManagedAppItem>>(emptyList())
    val managedApps: StateFlow<List<ManagedAppItem>> = _managedApps.asStateFlow()

    private val _appManagerShowSystem = MutableStateFlow(false)
    val appManagerShowSystem: StateFlow<Boolean> = _appManagerShowSystem.asStateFlow()

    private val _cleanReport = MutableStateFlow<CleanReport?>(null)
    val cleanReport: StateFlow<CleanReport?> = _cleanReport.asStateFlow()

    private val _dexProgress = MutableStateFlow(OptimizationProgress())
    val dexProgress: StateFlow<OptimizationProgress> = _dexProgress.asStateFlow()

    private val _kernelState = MutableStateFlow(KernelCpuState())
    val kernelState: StateFlow<KernelCpuState> = _kernelState.asStateFlow()

    private val _quickOptProgress = MutableStateFlow(OptimizationProgress())
    val quickOptProgress: StateFlow<OptimizationProgress> = _quickOptProgress.asStateFlow()

    private val _fullOptProgress = MutableStateFlow(OptimizationProgress())
    val fullOptProgress: StateFlow<OptimizationProgress> = _fullOptProgress.asStateFlow()

    private val _showConnectionDialog = MutableStateFlow(false)
    val showConnectionDialog: StateFlow<Boolean> = _showConnectionDialog.asStateFlow()

    private val _showLogPanel = MutableStateFlow(true)
    val showLogPanel: StateFlow<Boolean> = _showLogPanel.asStateFlow()

    private val _isActionRunning = MutableStateFlow(false)
    val isActionRunning: StateFlow<Boolean> = _isActionRunning.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var statusPollingJob: Job? = null
    private var isLifecycleStarted = true

    init {
        autoConnect()
    }

    fun onLifecycleStateChanged(started: Boolean) {
        isLifecycleStarted = started
        if (started && _currentScreen.value == NavScreen.STATUS && connectionStatus.value.isConnected) {
            startStatusPolling()
        } else if (!started) {
            statusPollingJob?.cancel()
        }
    }

    fun selectScreen(screen: NavScreen) {
        _currentScreen.value = screen
        _actionMessage.value = null
        if (screen == NavScreen.STATUS) {
            if (connectionStatus.value.isConnected && isLifecycleStarted) {
                startStatusPolling()
            }
        } else {
            statusPollingJob?.cancel()
        }
        if (connectionStatus.value.isConnected) {
            refreshScreenData(screen)
        }
    }

    fun setShowConnectionDialog(show: Boolean) {
        _showConnectionDialog.value = show
    }

    fun toggleLogPanel() {
        _showLogPanel.value = !_showLogPanel.value
    }

    fun clearLogs() {
        shellManager.clearLogs()
    }

    fun autoConnect() {
        viewModelScope.launch {
            val st = shellManager.connectAuto()
            if (st.isConnected) {
                refreshScreenData(_currentScreen.value)
                if (_currentScreen.value == NavScreen.STATUS && isLifecycleStarted) {
                    startStatusPolling()
                }
            } else if (st.needsAdbAuthorizationHint) {
                _showConnectionDialog.value = true
            }
        }
    }

    fun connectCustomAdb(host: String, port: Int) {
        viewModelScope.launch {
            val res = shellManager.connectCustomAdb(host, port)
            if (res.isSuccess) {
                _showConnectionDialog.value = false
                refreshScreenData(_currentScreen.value)
                if (_currentScreen.value == NavScreen.STATUS && isLifecycleStarted) {
                    startStatusPolling()
                }
            }
        }
    }

    fun pairAndConnectWireless(host: String, pairPort: Int, code: String, connectPort: Int) {
        viewModelScope.launch {
            val res = shellManager.pairAndConnectWireless(host, pairPort, code, connectPort)
            if (res.isSuccess) {
                _showConnectionDialog.value = false
                refreshScreenData(_currentScreen.value)
                if (_currentScreen.value == NavScreen.STATUS && isLifecycleStarted) {
                    startStatusPolling()
                }
            }
        }
    }

    fun tryAdbRoot() {
        viewModelScope.launch {
            val res = shellManager.tryEscalateAdbRoot()
            _actionMessage.value = when {
                res.isFailure -> "Root denemesi başarısız: ${res.exceptionOrNull()?.message}"
                res.getOrDefault(false) -> "adbd root yetkisine geçirildi."
                else -> "Bu cihazda adbd root yetkisine geçirilemedi (production build olabilir)."
            }
            if (connectionStatus.value.isConnected) {
                refreshScreenData(_currentScreen.value)
            }
        }
    }

    fun requestShizukuPermission() {
        val ok = shellManager.shizukuExecutor.requestPermission()
        if (!ok) {
            _actionMessage.value = "Shizuku servisi çalışmıyor. Önce Shizuku uygulamasını başlatın."
        }
    }

    private fun startStatusPolling() {
        statusPollingJob?.cancel()
        statusPollingJob = viewModelScope.launch {
            while (isActive && isLifecycleStarted && _currentScreen.value == NavScreen.STATUS) {
                if (connectionStatus.value.isConnected) {
                    _statusSnapshot.value = repository.fetchSystemStatus()
                }
                delay(3000L)
            }
        }
    }

    fun refreshCurrentScreen() {
        if (connectionStatus.value.isConnected) {
            refreshScreenData(_currentScreen.value)
        }
    }

    private fun refreshScreenData(screen: NavScreen) {
        viewModelScope.launch {
            when (screen) {
                NavScreen.STATUS -> _statusSnapshot.value = repository.fetchSystemStatus()
                NavScreen.ANIMATIONS -> _animationScales.value = repository.getAnimationScales()
                NavScreen.SYSTEM_SETTINGS -> _systemSettings.value = repository.loadSystemSettings()
                NavScreen.BLOATWARE -> _bloatwareItems.value = repository.loadEnabledBloatware()
                NavScreen.APP_MANAGER -> _managedApps.value = repository.loadManagedApps(_appManagerShowSystem.value)
                NavScreen.KERNEL_CPU -> if (connectionStatus.value.isRoot) {
                    _kernelState.value = repository.loadKernelCpuState()
                }
                else -> Unit
            }
        }
    }

    // Animations
    fun applyAnimationScale(scale: String) {
        runAction("Animasyon hızı $scale olarak ayarlanıyor...") {
            val ok = repository.setAnimationScale(scale)
            _animationScales.value = repository.getAnimationScales()
            _actionMessage.value = if (ok) {
                "Tüm animasyon ölçekleri $scale yapıldı."
            } else {
                "Bazı animasyon ayarları yazılamadı. Günlüğü kontrol edin."
            }
        }
    }

    // System settings
    fun toggleSystemSetting(spec: SystemSettingSpec, enableOptimization: Boolean) {
        runAction("${spec.title} güncelleniyor...") {
            val res = repository.toggleSystemSetting(spec, enableOptimization)
            _systemSettings.value = repository.loadSystemSettings()
            _actionMessage.value = if (res.success) {
                "${spec.title} güncellendi."
            } else {
                "Ayar değiştirilemedi: ${res.combinedOutput}"
            }
        }
    }

    fun applyAllSystemSettings() {
        runAction("Tüm sistem ayarları uygulanıyor...") {
            var okCount = 0
            for (spec in SystemCatalog.SYSTEM_SETTINGS_LIST) {
                val res = repository.toggleSystemSetting(spec, true)
                if (res.success) okCount++
            }
            _systemSettings.value = repository.loadSystemSettings()
            _actionMessage.value = "$okCount / ${SystemCatalog.SYSTEM_SETTINGS_LIST.size} sistem ayarı uygulandı."
        }
    }

    // Bloatware
    fun disableAllSafeBloatware() {
        runAction("Güvenli listedeki etkin uygulamalar devre dışı bırakılıyor...") {
            val enabled = repository.loadEnabledBloatware().map { it.entry.packageName }
            if (enabled.isEmpty()) {
                _actionMessage.value = "Devre dışı bırakılacak etkin gereksiz uygulama bulunamadı."
                return@runAction
            }
            val results = repository.disablePackages(enabled)
            val ok = results.values.count { it.success }
            _bloatwareItems.value = repository.loadEnabledBloatware()
            _actionMessage.value = "$ok / ${enabled.size} uygulama devre dışı bırakıldı."
        }
    }

    fun disableSingleBloatware(pkg: String) {
        runAction("$pkg devre dışı bırakılıyor...") {
            val res = repository.disablePackages(listOf(pkg))[pkg]
            _bloatwareItems.value = repository.loadEnabledBloatware()
            _actionMessage.value = if (res?.success == true) {
                "$pkg devre dışı bırakıldı."
            } else {
                "$pkg devre dışı bırakılamadı: ${res?.combinedOutput}"
            }
        }
    }

    // App Manager
    fun setAppManagerTab(showSystem: Boolean) {
        _appManagerShowSystem.value = showSystem
        if (connectionStatus.value.isConnected) {
            runAction(if (showSystem) "Sistem uygulamaları listeleniyor..." else "Kullanıcı uygulamaları listeleniyor...") {
                _managedApps.value = repository.loadManagedApps(showSystem)
            }
        }
    }

    fun toggleAppSelection(packageName: String) {
        _managedApps.value = _managedApps.value.map {
            if (it.packageName == packageName) it.copy(isSelected = !it.isSelected) else it
        }
    }

    fun clearAppSelection() {
        _managedApps.value = _managedApps.value.map { it.copy(isSelected = false) }
    }

    fun disableSelectedApps() {
        val selected = _managedApps.value.filter { it.isSelected }.map { it.packageName }
        if (selected.isEmpty()) return
        runAction("${selected.size} uygulama devre dışı bırakılıyor...") {
            val results = repository.disablePackages(selected)
            val ok = results.values.count { it.success }
            _managedApps.value = repository.loadManagedApps(_appManagerShowSystem.value)
            _actionMessage.value = "$ok / ${selected.size} uygulama devre dışı bırakıldı."
        }
    }

    fun restrictSelectedApps() {
        val selected = _managedApps.value.filter { it.isSelected }.map { it.packageName }
        if (selected.isEmpty()) return
        runAction("${selected.size} uygulamanın arka planı kısıtlanıyor...") {
            repository.restrictBackgroundPackages(selected)
            _managedApps.value = repository.loadManagedApps(_appManagerShowSystem.value)
            _actionMessage.value = "${selected.size} uygulama için arka plan kısıtı uygulandı."
        }
    }

    fun unrestrictSelectedApps() {
        val selected = _managedApps.value.filter { it.isSelected }.map { it.packageName }
        if (selected.isEmpty()) return
        runAction("${selected.size} uygulamanın kısıtı kaldırılıyor...") {
            repository.unrestrictBackgroundPackages(selected)
            _managedApps.value = repository.loadManagedApps(_appManagerShowSystem.value)
            _actionMessage.value = "${selected.size} uygulama kısıtı kaldırıldı."
        }
    }

    fun forceStopSelectedApps() {
        val selected = _managedApps.value.filter { it.isSelected }.map { it.packageName }
        if (selected.isEmpty()) return
        runAction("${selected.size} uygulama zorla durduruluyor...") {
            repository.forceStopPackages(selected)
            _actionMessage.value = "${selected.size} uygulama zorla durduruldu."
        }
    }

    // Cleaning
    fun runCleaning() {
        runAction("Temizlik başlatıldı...") {
            val report = repository.runCleaning(connectionStatus.value.isRoot)
            _cleanReport.value = report
            _actionMessage.value = "Temizlik tamamlandı."
        }
    }

    // Dex & fstrim
    fun runDexCompilation(mode: String) {
        if (_dexProgress.value.isRunning) return
        viewModelScope.launch {
            _dexProgress.value = OptimizationProgress(
                isRunning = true,
                currentStepIndex = 1,
                totalSteps = if (mode == "reset") 2 else 3,
                currentStepLabel = when (mode) {
                    "speed-profile" -> "speed-profile derlemesi çalışıyor (5-20 dakika sürebilir)..."
                    "speed" -> "Tam speed derlemesi çalışıyor (5-20 dakika sürebilir)..."
                    else -> "Dex derlemesi sıfırlanıyor..."
                }
            )
            val lines = repository.runDexCompile(mode)
            _dexProgress.value = OptimizationProgress(
                isRunning = false,
                currentStepIndex = if (mode == "reset") 2 else 3,
                totalSteps = if (mode == "reset") 2 else 3,
                currentStepLabel = "Tamamlandı",
                reportLines = lines,
                isFinished = true
            )
        }
    }

    fun runFstrimOnly() {
        runAction("Depolama bakımı (sm idle-maint run) çalıştırılıyor...") {
            val res = repository.runFstrimOnly()
            _actionMessage.value = if (res.success) {
                "Depolama bakımı (fstrim) tamamlandı."
            } else {
                "Depolama bakımı hatası: ${res.combinedOutput}"
            }
        }
    }

    // Kernel & CPU (root)
    fun applyBalancedKernel() {
        runAction("Dengeli çekirdek bellek profili uygulanıyor...") {
            val lines = repository.applyBalancedKernelProfile()
            _kernelState.value = repository.loadKernelCpuState()
            _actionMessage.value = lines.joinToString(" | ")
        }
    }

    fun applyCpuGovernor(governor: String) {
        runAction("CPU yöneticisi '$governor' yapılıyor...") {
            val res = repository.applyCpuGovernor(governor)
            _kernelState.value = repository.loadKernelCpuState()
            _actionMessage.value = if (res.success) {
                "Tüm CPU çekirdekleri '$governor' moduna alındı."
            } else {
                "CPU yöneticisi değiştirilemedi: ${res.combinedOutput}"
            }
        }
    }

    // Quick Optimization
    fun runQuickOptimization() {
        if (_quickOptProgress.value.isRunning) return
        viewModelScope.launch {
            val steps = mutableListOf<String>()
            _quickOptProgress.value = OptimizationProgress(
                isRunning = true,
                currentStepIndex = 1,
                totalSteps = 2,
                currentStepLabel = "Adım 1/2: Animasyonlar 0.5x yapılıyor..."
            )
            val animOk = repository.setAnimationScale("0.5")
            steps += "Animasyon ölçeği (0.5): ${if (animOk) "Başarılı" else "Kısmen başarısız"}"

            _quickOptProgress.value = OptimizationProgress(
                isRunning = true,
                currentStepIndex = 2,
                totalSteps = 2,
                currentStepLabel = "Adım 2/2: Önbellek ve RAM temizleniyor...",
                completedSteps = steps.toList()
            )
            val clean = repository.runCleaning(connectionStatus.value.isRoot)
            steps += "Temizlik: Öncesi Disk ${clean.before.diskAvailable} / RAM ${clean.before.ramAvailableMb} MB -> Sonrası Disk ${clean.after.diskAvailable} / RAM ${clean.after.ramAvailableMb} MB"

            _quickOptProgress.value = OptimizationProgress(
                isRunning = false,
                currentStepIndex = 2,
                totalSteps = 2,
                currentStepLabel = "Hızlı optimizasyon tamamlandı",
                completedSteps = steps,
                reportLines = steps + clean.stepSummaries,
                isFinished = true
            )
        }
    }

    // Full Optimization
    fun runFullOptimization() {
        if (_fullOptProgress.value.isRunning) return
        viewModelScope.launch {
            val hasRoot = connectionStatus.value.isRoot
            val total = if (hasRoot) 7 else 6
            val report = mutableListOf<String>()
            val done = mutableListOf<String>()

            fun update(step: Int, label: String) {
                _fullOptProgress.value = OptimizationProgress(
                    isRunning = true,
                    currentStepIndex = step,
                    totalSteps = total,
                    currentStepLabel = label,
                    completedSteps = done.toList()
                )
            }

            // 1. Animation 0.5
            update(1, "Adım 1/$total: Animasyonlar 0.5x yapılıyor...")
            val animOk = repository.setAnimationScale("0.5")
            val animMsg = "1. Animasyonlar 0.5: ${if (animOk) "Başarılı" else "Hata"}"
            done += animMsg; report += animMsg

            // 2. All system settings
            update(2, "Adım 2/$total: Sistem ayarları uygulanıyor...")
            var settingsOk = 0
            for (spec in SystemCatalog.SYSTEM_SETTINGS_LIST) {
                if (repository.toggleSystemSetting(spec, true).success) settingsOk++
            }
            val setMsg = "2. Sistem ayarları: $settingsOk/${SystemCatalog.SYSTEM_SETTINGS_LIST.size} uygulandı"
            done += setMsg; report += setMsg

            // 3. Safe bloatware list
            update(3, "Adım 3/$total: Gereksiz uygulamalar devre dışı bırakılıyor...")
            val enabledBloat = repository.loadEnabledBloatware().map { it.entry.packageName }
            val bloatResults = repository.disablePackages(enabledBloat)
            val bloatOk = bloatResults.values.count { it.success }
            val bloatMsg = "3. Gereksiz uygulamalar: $bloatOk/${enabledBloat.size} devre dışı bırakıldı"
            done += bloatMsg; report += bloatMsg

            // 4. Cleaning
            update(4, "Adım 4/$total: Temizlik yapılıyor...")
            val clean = repository.runCleaning(hasRoot)
            val cleanMsg = "4. Temizlik: Disk ${clean.before.diskAvailable} -> ${clean.after.diskAvailable}, Boş RAM ${clean.before.ramAvailableMb} MB -> ${clean.after.ramAvailableMb} MB"
            done += cleanMsg; report += cleanMsg

            // 5. Dex (speed-profile)
            update(5, "Adım 5/$total: Uygulamalar derleniyor (speed-profile, 5-20 dk sürebilir)...")
            val dexLines = repository.runDexCompile("speed-profile")
            val dexMsg = "5. Dex & fstrim: ${dexLines.firstOrNull() ?: "Tamamlandı"}"
            done += dexMsg; report += dexLines

            // 6. Kernel (if root)
            if (hasRoot) {
                update(6, "Adım 6/$total: Çekirdek ve bellek ayarları (root) uygulanıyor...")
                val kLines = repository.applyBalancedKernelProfile()
                val kMsg = "6. Çekirdek profili: Uygulandı"
                done += kMsg; report += kLines
            }

            // Final status refresh
            update(total, "Son adım: Sistem durumu yenileniyor...")
            _statusSnapshot.value = repository.fetchSystemStatus()
            historyStore.setLastOptimizationSummary(report.joinToString("\n"))

            _fullOptProgress.value = OptimizationProgress(
                isRunning = false,
                currentStepIndex = total,
                totalSteps = total,
                currentStepLabel = "Tam optimizasyon tamamlandı",
                completedSteps = done,
                reportLines = report,
                isFinished = true
            )
        }
    }

    // Rollback
    fun rollbackSettingsOnly() {
        runAction("Kaydedilen sistem ve animasyon ayarları geri alınıyor...") {
            val lines = repository.rollbackSettings()
            _actionMessage.value = lines.joinToString("\n")
        }
    }

    fun rollbackDisabledPackagesOnly() {
        runAction("Devre dışı bırakılan uygulamalar yeniden açılıyor...") {
            val lines = repository.rollbackDisabledPackages()
            _actionMessage.value = lines.joinToString("\n")
        }
    }

    fun rollbackRestrictedPackagesOnly() {
        runAction("Arka plan kısıtları kaldırılıyor...") {
            val lines = repository.rollbackRestrictedPackages()
            _actionMessage.value = lines.joinToString("\n")
        }
    }

    fun rollbackDexOnly() {
        runAction("Dex derlemesi sıfırlanıyor...") {
            val lines = repository.rollbackDex()
            _actionMessage.value = lines.joinToString("\n")
        }
    }

    fun rollbackEverything() {
        runAction("Yapılan tüm değişiklikler geri alınıyor...") {
            val all = mutableListOf<String>()
            all += repository.rollbackSettings()
            all += repository.rollbackDisabledPackages()
            all += repository.rollbackRestrictedPackages()
            if (history.value.dexCompiled) {
                all += repository.rollbackDex()
            }
            _actionMessage.value = if (all.isEmpty()) "Geri alınacak değişiklik yok." else all.joinToString("\n")
        }
    }

    // Reboot
    fun rebootDevice(mode: String) {
        runAction("Cihaz yeniden başlatılıyor ($mode)...") {
            val res = repository.rebootDevice(mode)
            if (!res.success) {
                _actionMessage.value = "Yeniden başlatma komutu başarısız: ${res.combinedOutput}"
            }
        }
    }

    private fun runAction(message: String, block: suspend () -> Unit) {
        if (_isActionRunning.value) return
        viewModelScope.launch {
            _isActionRunning.value = true
            _actionMessage.value = message
            try {
                block()
            } catch (t: Throwable) {
                _actionMessage.value = "Hata: ${t.message ?: t.javaClass.simpleName}"
            } finally {
                _isActionRunning.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        statusPollingJob?.cancel()
        shellManager.shizukuExecutor.unbind()
        shellManager.adbManager.closeQuietly()
    }
}
