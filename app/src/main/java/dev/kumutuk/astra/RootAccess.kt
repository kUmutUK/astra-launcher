package dev.kumutuk.astra

import java.io.IOException
import java.util.concurrent.TimeUnit

internal enum class RootAccessStatus {
    NOT_CHECKED, CHECKING, GRANTED, DENIED, UNAVAILABLE, TIMED_OUT, ERROR,
}

internal data class RootAccessResult(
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

/**
 * Performs one explicit, read-only root identity check.
 *
 * The command is deliberately fixed to `id -u`: no UI-provided text is ever
 * passed to `su`, and the launcher never requests root during startup.
 */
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
