package com.safeguard.android

/** Android dataBytes includes cacheBytes. Never add cache a second time. */
internal data class AppResourceStorage private constructor(
    val appBytes: Long,
    val dataWithoutCacheBytes: Long,
    val cacheBytes: Long,
    val totalBytes: Long
) {
    companion object {
        fun fromAndroid(app: Long, data: Long, cache: Long): AppResourceStorage? {
            if (app < 0 || data < 0 || cache < 0 || cache > data || app > Long.MAX_VALUE - data) return null
            return AppResourceStorage(app, data - cache, cache, app + data)
        }
    }
}

/** Aggregated Android foreground statistics, not an exact screen-time timer. */
internal data class AppResourceUsage private constructor(
    val foregroundMillis: Long,
    val lastUsedMillis: Long?,
    val intervalStartMillis: Long?,
    val intervalEndMillis: Long?
) {
    companion object {
        fun fromAndroid(duration: Long, lastUsed: Long, start: Long, end: Long, now: Long): AppResourceUsage? {
            if (duration < 0 || now <= 0) return null
            val validInterval = start > 0 && end >= start && start <= now
            return AppResourceUsage(
                duration,
                lastUsed.takeIf { it > 0 && it <= now },
                start.takeIf { validInterval },
                end.takeIf { validInterval }
            )
        }
    }
}

internal data class AppResourceSnapshot(
    val storage: AppResourceStorage?,
    val usage: AppResourceUsage?,
    val readAtMillis: Long
)
