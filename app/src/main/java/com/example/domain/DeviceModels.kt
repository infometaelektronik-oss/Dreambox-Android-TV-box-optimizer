package com.example.domain

data class ThermalZoneReading(
    val name: String,
    val tempCelsius: Float
)

data class RamProcessItem(
    val pid: String,
    val processName: String,
    val pssKb: Long,
    val rawLine: String
)

data class DiskUsageInfo(
    val filesystem: String = "-",
    val total: String = "-",
    val used: String = "-",
    val available: String = "-",
    val usePercent: Int = 0,
    val rawLine: String = ""
)

data class SystemStatusSnapshot(
    val memTotalMb: Long = 0L,
    val memAvailableMb: Long = 0L,
    val swapTotalMb: Long = 0L,
    val swapFreeMb: Long = 0L,
    val disk: DiskUsageInfo = DiskUsageInfo(),
    val cpuGovernor: String = "-",
    val cpuCurFreqMhz: Long = 0L,
    val thermalZones: List<ThermalZoneReading> = emptyList(),
    val userAppsCount: Int = 0,
    val disabledAppsCount: Int = 0,
    val topRamProcesses: List<RamProcessItem> = emptyList(),
    val lastUpdatedText: String = "-"
) {
    val memUsedMb: Long get() = (memTotalMb - memAvailableMb).coerceAtLeast(0L)
    val memUsedRatio: Float get() = if (memTotalMb > 0) (memUsedMb.toFloat() / memTotalMb).coerceIn(0f, 1f) else 0f
    val swapUsedMb: Long get() = (swapTotalMb - swapFreeMb).coerceAtLeast(0L)
    val swapUsedRatio: Float get() = if (swapTotalMb > 0) (swapUsedMb.toFloat() / swapTotalMb).coerceIn(0f, 1f) else 0f
}

data class AnimationScales(
    val windowScale: String = "-",
    val transitionScale: String = "-",
    val animatorScale: String = "-"
)

data class SystemSettingState(
    val spec: SystemSettingSpec,
    val currentValue: String = "-",
    val isOptimized: Boolean = false
)

data class BloatwareStatusItem(
    val entry: BloatwareEntry,
    val isEnabledOnDevice: Boolean
)

data class ManagedAppItem(
    val packageName: String,
    val appLabel: String,
    val isSystem: Boolean,
    val isSelected: Boolean = false,
    val isRestricted: Boolean = false
)

data class CleanSnapshot(
    val diskAvailable: String = "-",
    val ramAvailableMb: Long = 0L
)

data class CleanReport(
    val before: CleanSnapshot,
    val after: CleanSnapshot,
    val usedRootCommands: Boolean,
    val stepSummaries: List<String>
)

data class KernelCpuState(
    val swappiness: String = "-",
    val vfsCachePressure: String = "-",
    val pageCluster: String = "-",
    val dirtyRatio: String = "-",
    val dirtyBackgroundRatio: String = "-",
    val readAheadKb: String = "-",
    val currentGovernor: String = "-",
    val availableGovernors: List<String> = emptyList()
)

data class OptimizationProgress(
    val isRunning: Boolean = false,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val currentStepLabel: String = "",
    val completedSteps: List<String> = emptyList(),
    val reportLines: List<String> = emptyList(),
    val isFinished: Boolean = false
)
