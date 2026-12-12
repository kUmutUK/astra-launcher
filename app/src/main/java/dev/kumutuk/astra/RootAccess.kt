package dev.kumutuk.astra

import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class RootAccessStatus {
    NOT_CHECKED, CHECKING, GRANTED, DENIED, UNAVAILABLE, TIMED_OUT, ERROR,
}

data class RootAccessResult(
    val status: RootAccessStatus,
    val message: String,
) {
    companion object {
        fun notChecked() = RootAccessResult(
            RootAccessStatus.NOT_CHECKED,
            "Henüz kontrol edilmedi. Root kontrolü yalnızca bu düğmeye dokunduğunda başlar.",
        )
        fun checking() = RootAccessResult(
            RootAccessStatus.CHECKING,
            "Root yöneticisinin yanıtı bekleniyor…",
        )
    }
}

internal object RootAccessProbe {
    const val TIMEOUT_SECONDS = 25L

    fun check(): RootAccessResult {
        val process = try {
            ProcessBuilder("su", "-c", "id -u")
                .redirectErrorStream(true)
                .start()
        } catch (_: IOException) {
            return RootAccessResult(
                RootAccessStatus.UNAVAILABLE,
                "su aracı bulunamadı; root yöneticisi erişimi kullanılamıyor.",
            )
        } catch (_: SecurityException) {
            return RootAccessResult(
                RootAccessStatus.ERROR,
                "Android, root denetimi sürecinin başlatılmasına izin vermedi.",
            )
        }

        return try {
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                RootAccessResult(
                    RootAccessStatus.TIMED_OUT,
                    "Root isteği 25 saniye içinde yanıtlanmadı.",
                )
            } else {
                val output = process.inputStream.bufferedReader().use { it.readText().trim() }
                if (isRootUid(process.exitValue(), output)) {
                    RootAccessResult(
                        RootAccessStatus.GRANTED,
                        "Root erişimi doğrulandı (UID 0).",
                    )
                } else {
                    RootAccessResult(
                        RootAccessStatus.DENIED,
                        "Root erişimi verilmedi veya istek reddedildi.",
                    )
                }
            }
        } catch (_: InterruptedException) {
            process.destroyForcibly()
            Thread.currentThread().interrupt()
            RootAccessResult(
                RootAccessStatus.ERROR,
                "Root denetimi uygulama kapatıldığı için durduruldu.",
            )
        } catch (_: IOException) {
            process.destroyForcibly()
            RootAccessResult(
                RootAccessStatus.ERROR,
                "Root denetiminin çıktısı okunamadı.",
            )
        } catch (_: SecurityException) {
            process.destroyForcibly()
            RootAccessResult(
                RootAccessStatus.ERROR,
                "Root denetimi işletim sistemi tarafından engellendi.",
            )
        }
    }

    internal fun isRootUid(exitCode: Int, output: String): Boolean =
        exitCode == 0 && output.trim() == "0"
}

data class SystemAnimationScales(
    val window: Float = 1f,
    val transition: Float = 1f,
    val animator: Float = 1f,
) {
    fun isValid(): Boolean =
        RootAnimationController.isValidScale(window) &&
            RootAnimationController.isValidScale(transition) &&
            RootAnimationController.isValidScale(animator)

    fun approximatelyEquals(other: SystemAnimationScales): Boolean =
        abs(window - other.window) < 0.01f &&
            abs(transition - other.transition) < 0.01f &&
            abs(animator - other.animator) < 0.01f

    companion object {
        fun defaults() = SystemAnimationScales()
        fun disabled() = SystemAnimationScales(0f, 0f, 0f)
    }
}

enum class RootAnimationStatus {
    NOT_LOADED, LOADING, APPLYING, READY, DENIED, UNAVAILABLE, TIMED_OUT, ERROR,
}

data class RootAnimationResult(
    val status: RootAnimationStatus,
    val message: String,
    val scales: SystemAnimationScales? = null,
) {
    companion object {
        fun notLoaded() = RootAnimationResult(
            RootAnimationStatus.NOT_LOADED,
            "Sistem animasyon değerleri henüz root üzerinden okunmadı.",
        )
        fun loading() = RootAnimationResult(
            RootAnimationStatus.LOADING,
            "Mevcut sistem animasyon değerleri okunuyor…",
        )
        fun applying() = RootAnimationResult(
            RootAnimationStatus.APPLYING,
            "Üç sistem animasyon ayarı uygulanıyor ve doğrulanıyor…",
        )
        fun error(message: String) = RootAnimationResult(
            RootAnimationStatus.ERROR,
            message,
        )
    }
}

/**
 * Reads and updates only Android's three global animation scale keys.
 * UI text is never interpreted as a shell command or a setting key.
 */
internal object RootAnimationController {
    const val TIMEOUT_SECONDS = 15L

    private const val READ_COMMAND =
        "set -e; " +
            "settings get global window_animation_scale; " +
            "settings get global transition_animation_scale; " +
            "settings get global animator_duration_scale"

    fun read(): RootAnimationResult {
        val execution = executeRootCommand(READ_COMMAND)
        if (execution.status != RootAnimationStatus.READY) {
            return RootAnimationResult(execution.status, execution.message)
        }
        val scales = parseScales(0, execution.output)
            ?: return RootAnimationResult.error(
                "Android animasyon değerlerini beklenen biçimde döndürmedi.",
            )
        return RootAnimationResult(
            RootAnimationStatus.READY,
            "Üç sistem animasyon değeri root ile okundu.",
            scales,
        )
    }

    fun apply(scales: SystemAnimationScales): RootAnimationResult {
        val command = buildApplyCommand(scales)
            ?: return RootAnimationResult.error(
                "Animasyon değerleri geçersiz. Her değer 0x ile 10x arasında olmalı.",
            )
        val execution = executeRootCommand(command)
        if (execution.status != RootAnimationStatus.READY) {
            return RootAnimationResult(execution.status, execution.message)
        }
        val actual = parseScales(0, execution.output)
            ?: return RootAnimationResult.error(
                "Ayar komutu tamamlandı ancak yeni değerler doğrulanamadı.",
            )
        if (!actual.approximatelyEquals(scales)) {
            return RootAnimationResult(
                RootAnimationStatus.ERROR,
                "ROM istenen değerleri tam uygulamadı. Okunan değerler aşağıda gösteriliyor.",
                actual,
            )
        }
        return RootAnimationResult(
            RootAnimationStatus.READY,
            "Üç sistem animasyon ayarı uygulandı ve tekrar okunarak doğrulandı.",
            actual,
        )
    }

    internal fun isValidScale(value: Float): Boolean =
        value.isFinite() && value >= 0f && value <= 10f

    internal fun parseScales(exitCode: Int, output: String): SystemAnimationScales? {
        if (exitCode != 0) return null
        val lines = output.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.size < 3) return null

        fun parse(value: String): Float? {
            val parsed = if (value.equals("null", ignoreCase = true)) {
                1f
            } else {
                value.toFloatOrNull() ?: return null
            }
            return if (isValidScale(parsed)) parsed else null
        }

        val values = lines.takeLast(3)
        val window = parse(values[0]) ?: return null
        val transition = parse(values[1]) ?: return null
        val animator = parse(values[2]) ?: return null
        return SystemAnimationScales(window, transition, animator)
    }

    internal fun buildApplyCommand(scales: SystemAnimationScales): String? {
        if (!scales.isValid()) return null
        return "set -e; " +
            "settings put global window_animation_scale ${formatScale(scales.window)}; " +
            "settings put global transition_animation_scale ${formatScale(scales.transition)}; " +
            "settings put global animator_duration_scale ${formatScale(scales.animator)}; " +
            "settings get global window_animation_scale; " +
            "settings get global transition_animation_scale; " +
            "settings get global animator_duration_scale"
    }

    private fun formatScale(value: Float): String =
        String.format(Locale.US, "%.2f", value)

    private data class CommandExecution(
        val status: RootAnimationStatus,
        val output: String = "",
        val message: String,
    )

    private fun executeRootCommand(command: String): CommandExecution {
        val process = try {
            ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
        } catch (_: IOException) {
            return CommandExecution(
                RootAnimationStatus.UNAVAILABLE,
                message = "su aracı bulunamadı veya başlatılamadı.",
            )
        } catch (_: SecurityException) {
            return CommandExecution(
                RootAnimationStatus.ERROR,
                message = "Android root komutunun başlatılmasını engelledi.",
            )
        }

        return try {
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                CommandExecution(
                    RootAnimationStatus.TIMED_OUT,
                    message = "Root yöneticisi 15 saniye içinde yanıt vermedi.",
                )
            } else {
                val output = process.inputStream.bufferedReader().use { it.readText().trim() }
                if (process.exitValue() == 0) {
                    CommandExecution(
                        RootAnimationStatus.READY,
                        output,
                        "Root komutu tamamlandı.",
                    )
                } else {
                    CommandExecution(
                        RootAnimationStatus.DENIED,
                        output,
                        "Root yöneticisi isteği reddetti veya ROM ayarı değiştirmeye izin vermedi.",
                    )
                }
            }
        } catch (_: InterruptedException) {
            process.destroyForcibly()
            Thread.currentThread().interrupt()
            CommandExecution(
                RootAnimationStatus.ERROR,
                message = "Root işlemi uygulama kapatıldığı için durduruldu.",
            )
        } catch (_: IOException) {
            process.destroyForcibly()
            CommandExecution(
                RootAnimationStatus.ERROR,
                message = "Root komutunun çıktısı okunamadı.",
            )
        } catch (_: SecurityException) {
            process.destroyForcibly()
            CommandExecution(
                RootAnimationStatus.ERROR,
                message = "Root işlemi işletim sistemi tarafından engellendi.",
            )
        }
    }
}
