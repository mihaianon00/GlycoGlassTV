// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import kotlin.math.roundToInt

// Unde stă bara și cum se mișcă încet, ca să nu lase urme pe ecranele OLED. Totul depinde numai de oră.

private val kShifts = intArrayOf(0, 4, 8, 3, -2, -6, -8, -4, 1, 6)

/** Cât se mută bara stânga-dreapta: un pas la 3 minute, cel mult 8 puncte. Sus e lipită de margine, deci nu urcă și nu coboară. */
fun barShiftPx(nowMs: Long): Int = kShifts[Math.floorMod(nowMs / 180_000L, kShifts.size.toLong()).toInt()]

/** Înălțimea barei: Mică 30, Medie 40, Mare 52 la un ecran de 1080, crescută odată cu ecranul; dublă la hipo. */
fun barHeightPx(size: BarSize, screenH: Int, alarm: Boolean): Int {
  val h = (size.heightPx * screenH / 1080.0).roundToInt()
  return if (alarm) h * 2 else h
}

/** „Coboară bara”: pentru televizoarele care taie marginile imaginii. */
fun barTopPx(dropPct: Int, screenH: Int): Int = screenH * dropPct.coerceIn(0, 5) / 100

private fun triangle(p: Long, len: Int): Int {
  if (len <= 0) return 0
  val m = Math.floorMod(p, 2L * len).toInt()
  return if (m <= len) m else 2 * len - m
}

/** Colțul blocului din screensaver, în spațiul liber roomW × roomH: 2 puncte pe minut pe orizontală, 1 pe verticală. */
fun dreamOffset(nowMs: Long, roomW: Int, roomH: Int): Pair<Int, Int> {
  val min = nowMs / 60_000L
  return triangle(min * 2, roomW) to triangle(min + roomH / 3, roomH)
}

/** Punctele graficului, de la stânga (acum spanMs) la dreapta (acum); 40–300 mg/dL de jos în sus, tăiate la margini. */
fun chartPoints(r: List<Reading>, nowMs: Long, w: Float, h: Float, spanMs: Long = 3 * 3_600_000L): List<Pair<Float, Float>> =
  r.filter { nowMs - it.tMs in 0..spanMs }.map {
    val x = w * (1f - (nowMs - it.tMs).toFloat() / spanMs)
    val y = h * (1f - (it.mgdl.coerceIn(40, 300) - 40) / 260f)
    x to y
  }
