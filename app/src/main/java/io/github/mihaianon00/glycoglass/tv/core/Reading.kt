// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

enum class Trend { DoubleUp, SingleUp, FortyFiveUp, Flat, FortyFiveDown, SingleDown, DoubleDown, Unknown }

data class Reading(val tMs: Long, val mgdl: Int, val trend: Trend)

/** Cum scrie Nightscout direcția („Flat”, „FortyFiveDown”...); orice altceva e necunoscut. */
fun trendOf(direction: String?): Trend = Trend.entries.firstOrNull { it != Trend.Unknown && it.name == direction } ?: Trend.Unknown

/** Aceleași săgeți ca în bara de sus de pe laptop. */
fun arrowOf(t: Trend): String = when (t) {
  Trend.DoubleUp -> "⇈"; Trend.SingleUp -> "↑"; Trend.FortyFiveUp -> "↗"; Trend.Flat -> "→"
  Trend.FortyFiveDown -> "↘"; Trend.SingleDown -> "↓"; Trend.DoubleDown -> "⇊"; Trend.Unknown -> ""
}

/** Valorile din /api/v1/entries/sgv.json, de la cea mai veche; fără valoare sau cu aceeași oră de două ori se sar. */
fun parseSgv(json: String): List<Reading> {
  val arr = parseJson(json) as? Js.Arr ?: return emptyList()
  val byTime = sortedMapOf<Long, Reading>()
  for (e in arr.v) {
    val o = (e as? Js.Obj)?.m ?: continue
    val mg = number(o["sgv"])?.toInt() ?: continue
    val t = number(o["date"])?.toLong() ?: continue
    if (mg <= 0 || t <= 0) continue
    byTime.putIfAbsent(t, Reading(t, mg, trendOf((o["direction"] as? Js.Str)?.s)))
  }
  return byTime.values.toList()
}

private fun number(v: Js?): Double? = when (v) {
  is Js.Num -> v.d
  is Js.Str -> v.s.trim().toDoubleOrNull()
  else -> null
}
