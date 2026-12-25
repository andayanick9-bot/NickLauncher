package com.movtery.zalithlauncher.setting

import android.content.Context
import com.movtery.zalithlauncher.utils.device.Architecture
import com.movtery.zalithlauncher.utils.platform.bytesToMB
import com.movtery.zalithlauncher.utils.platform.getFreeMemory
import com.movtery.zalithlauncher.utils.platform.getMaxMemoryForSettings
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import nick.performance.DeviceProfiler

/** Choices shown in the game settings. CUSTOM keeps whatever the user set by hand. */
enum class PerformanceChoice { CUSTOM, AUTO, LOW_END, BALANCED, HIGH_PERFORMANCE }

/** Saves the choice, then writes its memory and resolution to the global settings. */
fun applyPerformanceChoice(context: Context, choice: PerformanceChoice) {
    GameSettings.performanceChoice.save(choice)
    val override = when (choice) {
        PerformanceChoice.CUSTOM -> return
        PerformanceChoice.AUTO -> null
        PerformanceChoice.LOW_END -> DeviceProfiler.Profile.LOW_END
        PerformanceChoice.BALANCED -> DeviceProfiler.Profile.BALANCED
        PerformanceChoice.HIGH_PERFORMANCE -> DeviceProfiler.Profile.HIGH_PERFORMANCE
    }
    val settings = DeviceProfiler.recommend(
        getTotalMemory(context).bytesToMB().toInt(),
        getFreeMemory(context).bytesToMB().toInt(),
        Runtime.getRuntime().availableProcessors(),
        Architecture.is64BitsDevice,
        override
    )
    GameSettings.ramAllocation.save(minOf(settings.heapMb, getMaxMemoryForSettings(context)))
    RendererSettings.resolutionRatio.save(settings.renderScalePercent)
}
