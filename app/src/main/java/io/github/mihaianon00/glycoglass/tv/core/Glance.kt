// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import kotlin.math.abs
import kotlin.math.roundToInt

const val kMinute = 60_000L
const val kMgPerMmol = 18.0182

enum class Freshness { Fresh, Aging, Stale }  // <10, 10-15, >=15 min, ca pe laptop
enum class Zone { Low, InRange, High }
enum class PillMode { Always, OutsideTarget, Hidden }
enum class BarStyle { Island, Glass }
enum class BarSize(val heightPx: Int) { Small(30), Medium(40), Large(52) }  // înălțimea la un ecran de 1080 de puncte

/** Cum vrea omul să vadă: unitatea, limba, ținta (mg/dL) și bara. */
data class Look(
  val mmol: Boolean = false, val ro: Boolean = true, val lo: Int = 70, val hi: Int = 180,
  val mode: PillMode = PillMode.Always, val style: BarStyle = BarStyle.Island, val size: BarSize = BarSize.Small,
  val long: Boolean = false, val dropPct: Int = 0,
  val veryHigh: Int = 250,   // de aici, noaptea, portocaliu închis; pragul îl alege omul
)

/** Ce scrie pe bară; freshness și zone sunt null când nu avem nicio valoare. */
data class Glance(
  val value: String, val unit: String, val arrow: String, val delta: String, val ageMin: Int,
  val freshness: Freshness?, val zone: Zone?, val visible: Boolean,
)

/** „Din viitor” cu mai mult de 2 minute înseamnă ceas greșit, deci nu știm cât e de veche. */
fun freshness(tMs: Long, nowMs: Long): Freshness {
  val age = nowMs - tMs
  if (age < -2 * kMinute || age >= 15 * kMinute) return Freshness.Stale
  return if (age < 10 * kMinute) Freshness.Fresh else Freshness.Aging
}

fun zoneOf(mgdl: Int, lo: Int, hi: Int): Zone = when {
  mgdl < lo -> Zone.Low
  mgdl > hi -> Zone.High
  else -> Zone.InRange
}

/** Față de valoarea cea mai apropiată de acum 5 minute, dacă e între 3 și 15 minute în urmă. */
fun deltaOf(r: List<Reading>): Int? {
  val last = r.lastOrNull() ?: return null
  val before = r.filter { last.tMs - it.tMs in 3 * kMinute..15 * kMinute }.minByOrNull { abs(last.tMs - 5 * kMinute - it.tMs) } ?: return null
  return last.mgdl - before.mgdl
}

private fun decimal(x: Double, ro: Boolean): String {
  val tenths = (x * 10).roundToInt()
  val s = "${abs(tenths) / 10}${if (ro) ',' else '.'}${abs(tenths) % 10}"
  return if (tenths < 0) "−$s" else s
}

fun formatValue(mgdl: Int, mmol: Boolean, ro: Boolean): String = if (!mmol) mgdl.toString() else decimal(mgdl / kMgPerMmol, ro)

/** −4, +3, 0; în mmol cu o zecimală. Minusul e cel lung (U+2212), ca pe laptop. */
fun formatDelta(d: Int, mmol: Boolean, ro: Boolean): String {
  if (!mmol) return if (d > 0) "+$d" else if (d < 0) "−${-d}" else "0"
  val tenths = (d / kMgPerMmol * 10).roundToInt()
  if (tenths == 0) return "0"
  val s = decimal(tenths / 10.0, ro)
  return if (tenths > 0) "+$s" else s
}

fun glance(r: List<Reading>, nowMs: Long, look: Look): Glance {
  val unit = if (look.mmol) "mmol/L" else "mg/dL"
  val last = r.lastOrNull() ?: return Glance("—", unit, "", "", 0, null, null, look.mode != PillMode.Hidden)
  val fr = freshness(last.tMs, nowMs)
  val zone = zoneOf(last.mgdl, look.lo, look.hi)
  val visible = when (look.mode) {
    PillMode.Always -> true
    PillMode.Hidden -> false
    PillMode.OutsideTarget -> zone != Zone.InRange || fr == Freshness.Stale  // fără date noi, omul trebuie să știe
  }
  return Glance(
    formatValue(last.mgdl, look.mmol, look.ro), unit, arrowOf(last.trend),
    deltaOf(r)?.let { formatDelta(it, look.mmol, look.ro) } ?: "",
    ((nowMs - last.tMs) / kMinute).coerceAtLeast(0).toInt(), fr, zone, visible,
  )
}

fun colorOf(g: Glance): Int = when {
  g.freshness == null || g.freshness == Freshness.Stale || g.zone == null -> Palette.grey
  g.zone == Zone.Low -> Palette.low
  g.zone == Zone.High -> Palette.high
  else -> Palette.ok
}
