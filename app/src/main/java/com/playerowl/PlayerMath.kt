package com.playerowl

import kotlin.math.min
import kotlin.math.roundToInt

private const val FULL_SWIPE_MS = 120_000L

fun seekTarget(startMs: Long, fraction: Float, durationMs: Long): Long {
    // Some fragmented MP4 files can seek but state no duration; the player stops at the real end.
    if (durationMs <= 0) return (startMs + (fraction * FULL_SWIPE_MS).toLong()).coerceAtLeast(0)
    val span = min(FULL_SWIPE_MS, durationMs)
    return (startMs + (fraction * span).toLong()).coerceIn(0, durationMs)
}

fun skipTarget(startMs: Long, deltaMs: Long, durationMs: Long): Long =
    (startMs + deltaMs).coerceIn(0, if (durationMs > 0) durationMs else Long.MAX_VALUE)

fun adjustLevel(start: Float, change: Float): Float = (start + change).coerceIn(0f, 1f)

/** Meter position from the left of the screen. It hugs the edge opposite the swiping thumb, so the thumb never covers it. */
fun meterX(event: GestureEvent, leftEdge: Float, rightEdge: Float, meterWidth: Float): Float? = when (event) {
    is GestureEvent.Volume -> leftEdge
    is GestureEvent.Brightness -> rightEdge - meterWidth
    else -> null
}

/** Video size in its own shape: the whole picture inside the box, or with [fill] the box covered and the overflow cut off. */
fun videoBox(videoW: Int, videoH: Int, pixelRatio: Float, boxW: Int, boxH: Int, fill: Boolean): Pair<Int, Int> {
    if (videoW <= 0 || videoH <= 0) return boxW to boxH
    val ratio = videoW * pixelRatio / videoH
    return if ((ratio > boxW.toFloat() / boxH) != fill) boxW to (boxW / ratio).roundToInt()
    else (boxH * ratio).roundToInt() to boxH
}

/** Menu name of an audio or subtitle track: its language, then its own label, e.g. "Hindi · Stereo". */
fun trackLabel(label: String?, language: String?, fallback: String): String {
    val languageName = language?.takeIf { it != "und" }?.let { java.util.Locale.forLanguageTag(it).displayName }
    return listOfNotNull(languageName, label).filter { it.isNotBlank() }.distinct().joinToString(" · ").ifEmpty { fallback }
}
