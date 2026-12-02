package com.safeguard.android

import java.util.PriorityQueue

/** Metadata retained for troubleshooting notification sources; notification content is never read. */
data class NotificationEvent(
    val packageName: String,
    val postedAtMillis: Long
)

/** Pure retention and parsing rules; time is explicit for deterministic tests. */
internal object NotificationEventCodec {
    private const val MAX_EVENTS = 100
    const val RETENTION_MILLIS = 24L * 60L * 60L * 1000L
    private val order = compareBy<NotificationEvent> { it.postedAtMillis }.thenBy { it.packageName }

    private fun isRetained(event: NotificationEvent, nowMillis: Long): Boolean =
        event.packageName.isNotBlank() &&
            event.packageName.none { it == '|' || it == '\n' || it == '\r' } &&
            event.postedAtMillis > 0L && event.postedAtMillis <= nowMillis &&
            nowMillis - event.postedAtMillis <= RETENTION_MILLIS

    fun encode(events: Iterable<NotificationEvent>, nowMillis: Long): String = events
        .filter { isRetained(it, nowMillis) }
        .sortedWith(order)
        .takeLast(MAX_EVENTS)
        .joinToString("\n") { "${it.postedAtMillis}|${it.packageName}" }

    /** Discard invalid/expired rows before applying the bounded newest-first selection. */
    fun decode(encoded: String?, nowMillis: Long): List<NotificationEvent> {
        val newest = PriorityQueue<NotificationEvent>(order)

        encoded.orEmpty().lineSequence().forEach { line ->
            val separator = line.indexOf('|')
            if (separator <= 0 || separator == line.lastIndex) return@forEach
            val timestamp = line.substring(0, separator).toLongOrNull() ?: return@forEach
            val event = NotificationEvent(line.substring(separator + 1), timestamp)
            if (!isRetained(event, nowMillis)) return@forEach
            if (newest.size < MAX_EVENTS) {
                newest.add(event)
            } else if (order.compare(event, newest.peek()) > 0) {
                newest.poll()
                newest.add(event)
            }
        }
        return newest.sortedWith(order.reversed())
    }
}
