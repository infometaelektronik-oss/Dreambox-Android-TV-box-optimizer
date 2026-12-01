package com.example.domain

import android.content.Context
import android.content.pm.PackageManager
import com.example.data.OptimizationHistoryStore
import com.example.shell.ShellResult
import com.example.shell.UnifiedShellManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OptimizerRepository(
    private val context: Context,
    private val shell: UnifiedShellManager,
    val historyStore: OptimizationHistoryStore
) {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    suspend fun fetchSystemStatus(): SystemStatusSnapshot = withContext(Dispatchers.IO) {
        val memOut = shell.execSilent("cat /proc/meminfo", 5).stdout
        var memTotalKb = 0L
        var memAvailKb = 0L
        var swapTotalKb = 0L
        var swapFreeKb = 0L
        memOut.lineSequence().forEach { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size >= 2) {
                val kb = parts[1].toLongOrNull() ?: 0L
                when {
                    line.startsWith("MemTotal:") -> memTotalKb = kb
                    line.startsWith("MemAvailable:") -> memAvailKb = kb
                    line.startsWith("SwapTotal:") -> swapTotalKb = kb
                    line.startsWith("SwapFree:") -> swapFreeKb = kb
                }
            }
        }

        val dfLine = shell.execSilent("df -h /data | tail -n 1", 5).stdout.trim()
        val disk = parseDiskLine(dfLine)

        val gov = shell.execSilent(
            "cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor 2>/dev/null",
            5
        ).stdout.trim().ifBlank { "-" }
        val freqRaw = shell.execSilent(
            "cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq 2>/dev/null",
            5
        ).stdout.trim().toLongOrNull() ?: 0L
        val freqMhz = if (freqRaw > 10_000L) freqRaw / 1000L else freqRaw

        val thermOut = shell.execSilent(
            "for z in /sys/class/thermal/thermal_zone*; do echo \$(cat \$z/type 2>/dev/null) \$(cat \$z/temp 2>/dev/null); done",
            5
        ).stdout
        val thermalZones = thermOut.lineSequence().mapNotNull { line ->
            val tokens = line.trim().split(Regex("\\s+"))
            if (tokens.size >= 2) {
                val rawTemp = tokens.last().toFloatOrNull()
                if (rawTemp != null) {
                    val tempC = if (rawTemp > 1000f) rawTemp / 1000f else rawTemp
                    val name = tokens.dropLast(1).joinToString(" ").ifBlank { "zone" }
                    ThermalZoneReading(name = name, tempCelsius = tempC)
                } else null
            } else null
        }.toList()

        val userAppsOut = shell.execSilent("pm list packages -3", 8).stdout
        val userAppsCount = userAppsOut.lineSequence().count { it.startsWith("package:") }

        val disabledAppsOut = shell.execSilent("pm list packages -d", 8).stdout
        val disabledAppsCount = disabledAppsOut.lineSequence().count { it.startsWith("package:") }

        val memInfoOut = shell.execSilent("dumpsys meminfo", 12).stdout
        val topProcesses = parseTopMemInfoProcesses(memInfoOut)

        SystemStatusSnapshot(
            memTotalMb = memTotalKb / 1024L,
            memAvailableMb = memAvailKb / 1024L,
            swapTotalMb = swapTotalKb / 1024L,
            swapFreeMb = swapFreeKb / 1024L,
            disk = disk,
            cpuGovernor = gov,
            cpuCurFreqMhz = freqMhz,
            thermalZones = thermalZones,
            userAppsCount = userAppsCount,
            disabledAppsCount = disabledAppsCount,
            topRamProcesses = topProcesses,
            lastUpdatedText = timeFormat.format(Date())
        )
    }

    private fun parseDiskLine(line: String): DiskUsageInfo {
        if (line.isBlank()) return DiskUsageInfo()
        val parts = line.split(Regex("\\s+"))
        return if (parts.size >= 5) {
            val pct = parts[4].removeSuffix("%").toIntOrNull() ?: 0
            DiskUsageInfo(
                filesystem = parts[0],
                total = parts[1],
                used = parts[2],
                available = parts[3],
                usePercent = pct,
                rawLine = line
            )
        } else {
            DiskUsageInfo(rawLine = line)
        }
    }

    private fun parseTopMemInfoProcesses(output: String): List<RamProcessItem> {
        val lines = output.lines()
        val headerIdx = lines.indexOfFirst { it.contains("Total PSS by process:", ignoreCase = true) }
        if (headerIdx < 0) return emptyList()
        val items = mutableListOf<RamProcessItem>()
        for (i in (headerIdx + 1) until lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) {
                if (items.isNotEmpty()) break else continue
            }
            if (items.size >= 10) break
            // Typical line: "123,456K: com.example.app (pid 1234 / activities)"
            val colonIdx = line.indexOf(':')
            if (colonIdx > 0) {
                val pssStr = line.substring(0, colonIdx).replace(",", "").replace("K", "", ignoreCase = true).trim()
                val pssKb = pssStr.toLongOrNull() ?: 0L
                val rest = line.substring(colonIdx + 1).trim()
                val pidMatch = Regex("pid\\s+(\\d+)").find(rest)
                val pid = pidMatch?.groupValues?.getOrNull(1) ?: "-"
                val procName = rest.substringBefore(" (").trim().ifBlank { rest }
                items += RamProcessItem(pid = pid, processName = procName, pssKb = pssKb, rawLine = line)
            } else {
                items += RamProcessItem(pid = "-", processName = line, pssKb = 0L, rawLine = line)
            }
        }
        return items
    }

    suspend fun getAnimationScales(): AnimationScales {
        val w = shell.execSilent("settings get global window_animation_scale", 5).stdout.trim().ifBlank { "-" }
        val t = shell.execSilent("settings get global transition_animation_scale", 5).stdout.trim().ifBlank { "-" }
        val a = shell.execSilent("settings get global animator_duration_scale", 5).stdout.trim().ifBlank { "-" }
        return AnimationScales(windowScale = w, transitionScale = t, animatorScale = a)
    }

    suspend fun setAnimationScale(scale: String): Boolean {
        val keys = listOf(
            "window_animation_scale",
            "transition_animation_scale",
            "animator_duration_scale"
        )
        var allOk = true
        for (key in keys) {
            val prev = shell.execSilent("settings get global $key", 5).stdout.trim().ifBlank { "null" }
            historyStore.recordSettingChange("global", key, prev, scale)
            val res = shell.exec("settings put global $key $scale", 5)
            if (!res.success) allOk = false
        }
        return allOk
    }

    suspend fun loadSystemSettings(): List<SystemSettingState> {
        return SystemCatalog.SYSTEM_SETTINGS_LIST.map { spec ->
            val res = shell.execSilent("settings get ${spec.table} ${spec.key}", 5)
            val valStr = res.stdout.trim().ifBlank { "null" }
            val optimized = valStr == spec.optimizedValue
            SystemSettingState(spec = spec, currentValue = valStr, isOptimized = optimized)
        }
    }

    suspend fun toggleSystemSetting(spec: SystemSettingSpec, enableOptimization: Boolean): ShellResult {
        val prev = shell.execSilent("settings get ${spec.table} ${spec.key}", 5).stdout.trim().ifBlank { "null" }
        val targetValue = if (enableOptimization) spec.optimizedValue else spec.offRestoreFallback
        historyStore.recordSettingChange(spec.table, spec.key, prev, targetValue)
        return if (!enableOptimization && targetValue == "null") {
            shell.exec("settings delete ${spec.table} ${spec.key}", 5)
        } else {
            shell.exec("settings put ${spec.table} ${spec.key} $targetValue", 5)
        }
    }

    suspend fun loadEnabledBloatware(): List<BloatwareStatusItem> {
        val enabledOut = shell.exec("pm list packages -e", 10).stdout
        val enabledSet = enabledOut.lineSequence()
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .toSet()

        return SystemCatalog.SAFE_BLOATWARE_LIST
            .filter { it.packageName in enabledSet }
            .map { BloatwareStatusItem(entry = it, isEnabledOnDevice = true) }
    }

    suspend fun disablePackages(packages: List<String>): Map<String, ShellResult> {
        val results = linkedMapOf<String, ShellResult>()
        val succeeded = mutableListOf<String>()
        for (pkg in packages) {
            val res = shell.exec("pm disable-user --user 0 $pkg", 10)
            results[pkg] = res
            if (res.success) succeeded += pkg
        }
        historyStore.addDisabledPackages(succeeded)
        return results
    }

    suspend fun enablePackage(pkg: String): ShellResult {
        val res = shell.exec("pm enable $pkg", 10)
        if (res.success) {
            historyStore.removeDisabledPackages(listOf(pkg))
        }
        return res
    }

    suspend fun loadManagedApps(includeSystem: Boolean): List<ManagedAppItem> = withContext(Dispatchers.IO) {
        val cmd = if (includeSystem) "pm list packages -s -e" else "pm list packages -3 -e"
        val out = shell.exec(cmd, 12).stdout
        val pm = context.packageManager
        val restrictedSet = historyStore.current().restrictedPackages.toSet()

        out.lineSequence()
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { pkg ->
                if (includeSystem) !SystemCatalog.isProtectedSystemPackage(pkg) else pkg != context.packageName
            }
            .distinct()
            .map { pkg ->
                val label = resolveAppLabel(pm, pkg)
                ManagedAppItem(
                    packageName = pkg,
                    appLabel = label,
                    isSystem = includeSystem,
                    isRestricted = pkg in restrictedSet
                )
            }
            .sortedBy { it.appLabel.lowercase() }
            .toList()
    }

    private fun resolveAppLabel(pm: PackageManager, pkg: String): String {
        return try {
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString().ifBlank { pkg }
        } catch (_: Throwable) {
            pkg
        }
    }

    suspend fun restrictBackgroundPackages(packages: List<String>): List<String> {
        val logs = mutableListOf<String>()
        val succeeded = mutableListOf<String>()
        for (pkg in packages) {
            val r1 = shell.exec("cmd appops set $pkg RUN_IN_BACKGROUND ignore", 8)
            val r2 = shell.exec("cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore", 8)
            val r3 = shell.exec("am set-standby-bucket $pkg restricted", 8)
            val r4 = shell.exec("am force-stop $pkg", 8)
            val ok = r1.success && r2.success
            if (ok) succeeded += pkg
            logs += "$pkg: appops=${r1.success && r2.success}, bucket=${r3.success}, stop=${r4.success}"
        }
        historyStore.addRestrictedPackages(succeeded)
        return logs
    }

    suspend fun unrestrictBackgroundPackages(packages: List<String>): List<String> {
        val logs = mutableListOf<String>()
        val succeeded = mutableListOf<String>()
        for (pkg in packages) {
            val r1 = shell.exec("cmd appops set $pkg RUN_IN_BACKGROUND default", 8)
            val r2 = shell.exec("cmd appops set $pkg RUN_ANY_IN_BACKGROUND default", 8)
            val r3 = shell.exec("am set-standby-bucket $pkg active", 8)
            if (r1.success && r2.success) succeeded += pkg
            logs += "$pkg: kısıt kaldırıldı (${r1.success && r2.success && r3.success})"
        }
        historyStore.removeRestrictedPackages(succeeded)
        return logs
    }

    suspend fun forceStopPackages(packages: List<String>): List<String> {
        return packages.map { pkg ->
            val res = shell.exec("am force-stop $pkg", 8)
            "$pkg: ${if (res.success) "durduruldu" else res.combinedOutput}"
        }
    }

    private suspend fun takeCleanSnapshot(): CleanSnapshot {
        val dfLine = shell.execSilent("df -h /data | tail -n 1", 5).stdout.trim()
        val diskAvail = parseDiskLine(dfLine).available
        val memOut = shell.execSilent("cat /proc/meminfo", 5).stdout
        val availKb = memOut.lineSequence()
            .firstOrNull { it.startsWith("MemAvailable:") }
            ?.split(Regex("\\s+"))
            ?.getOrNull(1)
            ?.toLongOrNull() ?: 0L
        return CleanSnapshot(diskAvailable = diskAvail, ramAvailableMb = availKb / 1024L)
    }

    suspend fun runCleaning(isRoot: Boolean): CleanReport {
        val before = takeCleanSnapshot()
        val steps = mutableListOf<String>()

        val r1 = shell.exec("pm trim-caches 999G", 20)
        steps += "pm trim-caches 999G -> ${if (r1.success) "Tamam" else r1.combinedOutput}"

        val r2 = shell.exec("am kill-all", 10)
        steps += "am kill-all -> ${if (r2.success) "Tamam" else r2.combinedOutput}"

        val r3 = shell.exec("logcat -b all -c", 10)
        steps += "logcat -b all -c -> ${if (r3.success) "Tamam" else r3.combinedOutput}"

        val r4 = shell.exec("rm -rf /sdcard/Android/data/*/cache/* 2>/dev/null", 20)
        steps += "Uygulama önbellekleri (/sdcard/Android/data/*/cache/*) -> ${if (r4.success) "Tamam" else r4.combinedOutput}"

        if (isRoot) {
            val r5 = shell.exec("rm -rf /data/tombstones/* /data/anr/* /data/system/dropbox/* 2>/dev/null", 15)
            steps += "Root sistem dökümleri (tombstones/anr/dropbox) -> ${if (r5.success) "Tamam" else r5.combinedOutput}"

            val r6 = shell.exec("sync; echo 3 > /proc/sys/vm/drop_caches; echo 1 > /proc/sys/vm/compact_memory", 15)
            steps += "Bellek önbelleği boşaltma ve sıkıştırma -> ${if (r6.success) "Tamam" else r6.combinedOutput}"
        }

        val after = takeCleanSnapshot()
        return CleanReport(
            before = before,
            after = after,
            usedRootCommands = isRoot,
            stepSummaries = steps
        )
    }

    suspend fun runDexCompile(mode: String): List<String> {
        val summaries = mutableListOf<String>()
        when (mode) {
            "speed-profile", "speed" -> {
                val r1 = shell.exec("cmd package compile -m $mode -a", 3600)
                summaries += "cmd package compile -m $mode -a -> ${if (r1.success) "Başarılı" else r1.combinedOutput}"
                val r2 = shell.exec("cmd package bg-dexopt-job", 600)
                summaries += "cmd package bg-dexopt-job -> ${if (r2.success) "Başarılı" else r2.combinedOutput}"
                val r3 = shell.exec("sm idle-maint run", 300)
                summaries += "sm idle-maint run (fstrim) -> ${if (r3.success) "Başarılı" else r3.combinedOutput}"
                if (r1.success) historyStore.setDexCompiled(true)
            }
            "reset" -> {
                val r1 = shell.exec("cmd package compile --reset -a", 600)
                summaries += "cmd package compile --reset -a -> ${if (r1.success) "Sıfırlandı" else r1.combinedOutput}"
                val r2 = shell.exec("sm idle-maint run", 300)
                summaries += "sm idle-maint run (fstrim) -> ${if (r2.success) "Tamam" else r2.combinedOutput}"
                if (r1.success) historyStore.setDexCompiled(false)
            }
        }
        return summaries
    }

    suspend fun runFstrimOnly(): ShellResult {
        return shell.exec("sm idle-maint run", 300)
    }

    suspend fun loadKernelCpuState(): KernelCpuState {
        suspend fun readNode(path: String): String {
            val r = shell.execSilent("cat $path 2>/dev/null", 5)
            return r.stdout.trim().ifBlank { "-" }
        }
        val swappiness = readNode("/proc/sys/vm/swappiness")
        val vfs = readNode("/proc/sys/vm/vfs_cache_pressure")
        val pageCluster = readNode("/proc/sys/vm/page-cluster")
        val dirty = readNode("/proc/sys/vm/dirty_ratio")
        val dirtyBg = readNode("/proc/sys/vm/dirty_background_ratio")
        val readAhead = shell.execSilent(
            "cat /sys/block/mmcblk*/queue/read_ahead_kb 2>/dev/null | head -n 1",
            5
        ).stdout.trim().ifBlank { "-" }
        val curGov = readNode("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
        val availGovRaw = readNode("/sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors")
        val availGovs = if (availGovRaw == "-") emptyList() else availGovRaw.split(Regex("\\s+")).filter { it.isNotBlank() }

        return KernelCpuState(
            swappiness = swappiness,
            vfsCachePressure = vfs,
            pageCluster = pageCluster,
            dirtyRatio = dirty,
            dirtyBackgroundRatio = dirtyBg,
            readAheadKb = readAhead,
            currentGovernor = curGov,
            availableGovernors = availGovs
        )
    }

    suspend fun applyBalancedKernelProfile(): List<String> {
        val results = mutableListOf<String>()
        for ((key, value) in SystemCatalog.KERNEL_BALANCED_VM_PARAMS) {
            val r = shell.exec("echo $value > /proc/sys/vm/$key", 5)
            results += "/proc/sys/vm/$key = $value -> ${if (r.success) "Uygulandı" else r.combinedOutput}"
        }
        val ra = shell.exec("for f in /sys/block/mmcblk*/queue/read_ahead_kb; do echo 512 > \$f; done", 5)
        results += "mmcblk read_ahead_kb = 512 -> ${if (ra.success) "Uygulandı" else ra.combinedOutput}"
        return results
    }

    suspend fun applyCpuGovernor(governor: String): ShellResult {
        return shell.exec(
            "for c in /sys/devices/system/cpu/cpu[0-9]*/cpufreq; do echo $governor > \$c/scaling_governor; done",
            8
        )
    }

    suspend fun rollbackSettings(): List<String> {
        val saved = historyStore.current().savedSettings
        if (saved.isEmpty()) return listOf("Kaydedilmiş ayar değişikliği bulunamadı.")
        val logs = mutableListOf<String>()
        for (entry in saved) {
            val cmd = if (entry.previousValue == "null" || entry.previousValue.isBlank()) {
                "settings delete ${entry.table} ${entry.key}"
            } else {
                "settings put ${entry.table} ${entry.key} ${entry.previousValue}"
            }
            val r = shell.exec(cmd, 6)
            if (r.success) {
                historyStore.removeSettingRecord(entry.table, entry.key)
            }
            logs += "${entry.key} -> ${entry.previousValue} (${if (r.success) "Geri alındı" else r.combinedOutput})"
        }
        return logs
    }

    suspend fun rollbackDisabledPackages(): List<String> {
        val pkgs = historyStore.current().disabledPackages
        if (pkgs.isEmpty()) return listOf("Devre dışı bırakılmış uygulama kaydı yok.")
        val logs = mutableListOf<String>()
        for (pkg in pkgs) {
            val r = shell.exec("pm enable $pkg", 10)
            if (r.success) historyStore.removeDisabledPackages(listOf(pkg))
            logs += "$pkg -> ${if (r.success) "Etkinleştirildi" else r.combinedOutput}"
        }
        return logs
    }

    suspend fun rollbackRestrictedPackages(): List<String> {
        val pkgs = historyStore.current().restrictedPackages
        if (pkgs.isEmpty()) return listOf("Arka planı kısıtlanmış uygulama kaydı yok.")
        return unrestrictBackgroundPackages(pkgs)
    }

    suspend fun rollbackDex(): List<String> {
        return runDexCompile("reset")
    }

    suspend fun rebootDevice(mode: String): ShellResult {
        val cmd = when (mode) {
            "recovery" -> "reboot recovery"
            "userspace" -> "svc power reboot || reboot userspace"
            else -> "reboot"
        }
        return shell.exec(cmd, 10)
    }
}
