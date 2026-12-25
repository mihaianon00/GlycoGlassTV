// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Valori inventate, numai pentru pozele de prezentare (varianta compilată cu -Pdemo), ca pe laptop: 104 la final.
 * Trei ore, la 5 minute, ultima de acum un minut; cu 5 minute înainte e cu 4 mai sus, deci schimbarea e −4.
 */
fun demoReadings(nowMs: Long, endMg: Int): List<Reading> {
  val last = nowMs - kMinute
  return (36 downTo 0).map { k ->
    val mg = when (k) { 0 -> endMg; 1 -> endMg + 4; else -> (endMg + 4 + 26 * sin(k / 6.0) + 6 * sin(k / 2.3)).roundToInt() }
    Reading(last - k * 5 * kMinute, mg.coerceIn(45, 320), Trend.Flat)
  }
}
