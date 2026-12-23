package com.teag3.sky

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

enum class DeviceTier { LOW, MEDIUM, HIGH }

data class DeviceSignals(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val memoryClassMb: Int,
    val cpuCores: Int,
    val lowRamDevice: Boolean,
    val powerSaveMode: Boolean,
    val thermalStatus: Int
)

data class DeviceProfile(
    val tier: DeviceTier,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val memoryClassMb: Int,
    val cpuCores: Int,
    val canOfferLocalLlm: Boolean,
    val recommendation: String
) {
    companion object {
        private const val MB = 1024L * 1024L
        private const val LOCAL_LLM_MIN_FREE_MB = 2_500L

        fun from(signals: DeviceSignals): DeviceProfile {
            val tier = when {
                signals.lowRamDevice ||
                    signals.totalRamMb < 4_096 ||
                    signals.memoryClassMb < 192 ||
                    signals.cpuCores <= 4 -> DeviceTier.LOW

                signals.totalRamMb >= 8_192 &&
                    signals.memoryClassMb >= 384 &&
                    signals.cpuCores >= 8 &&
                    !signals.powerSaveMode &&
                    signals.thermalStatus <= 2 -> DeviceTier.HIGH

                else -> DeviceTier.MEDIUM
            }

            // A 0.6B model's weights are only part of its footprint. Require
            // generous free memory before offering an on-device LLM.
            val canOfferLocalLlm = tier == DeviceTier.HIGH &&
                signals.availableRamMb >= LOCAL_LLM_MIN_FREE_MB

            val recommendation = when {
                canOfferLocalLlm -> "يمكن تجربة نموذج محلي صغير بعد تنزيله اختيارياً"
                tier == DeviceTier.HIGH -> "الجهاز قوي، لكن الذاكرة المتاحة حالياً لا تكفي بأمان للنموذج المحلي"
                tier == DeviceTier.MEDIUM -> "استخدم الأوامر المحلية الخفيفة، والسحابي عند إعداده"
                else -> "الوضع الخفيف: أوامر محلية أساسية، وتجنب تحميل نماذج كبيرة"
            }

            return DeviceProfile(
                tier = tier,
                totalRamMb = signals.totalRamMb,
                availableRamMb = signals.availableRamMb,
                memoryClassMb = signals.memoryClassMb,
                cpuCores = signals.cpuCores,
                canOfferLocalLlm = canOfferLocalLlm,
                recommendation = recommendation
            )
        }

        fun detect(context: Context): DeviceProfile {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val thermalStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                powerManager.currentThermalStatus
            } else {
                0
            }
            return from(
                DeviceSignals(
                    totalRamMb = memoryInfo.totalMem / MB,
                    availableRamMb = memoryInfo.availMem / MB,
                    memoryClassMb = activityManager.memoryClass,
                    cpuCores = Runtime.getRuntime().availableProcessors(),
                    lowRamDevice = activityManager.isLowRamDevice,
                    powerSaveMode = powerManager.isPowerSaveMode,
                    thermalStatus = thermalStatus
                )
            )
        }
    }
}
