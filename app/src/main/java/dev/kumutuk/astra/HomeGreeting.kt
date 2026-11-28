package dev.kumutuk.astra

/** Returns a short Turkish greeting for the current local hour. */
internal fun greetingForHour(hour: Int): String {
    require(hour in 0..23) { "hour must be between 0 and 23" }
    return NativeCore.greetingForHour(hour) ?: when (hour) {
        in 5..11 -> "GÜNAYDIN"
        in 12..17 -> "İYİ GÜNLER"
        else -> "İYİ AKŞAMLAR"
    }
}
