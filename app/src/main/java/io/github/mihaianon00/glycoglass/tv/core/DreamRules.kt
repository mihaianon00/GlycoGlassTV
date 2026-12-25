// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import io.github.mihaianon00.glycoglass.tv.core.scene.Scene

// Regulile screensaverului: când e noapte, ce fundal se vede și cum se schimbă.

/** Screensaverul de noapte: din „from” până la „to”, în minute de la miezul nopții; trece și peste miezul nopții. from == to înseamnă oprit. */
fun nightNow(minuteOfDay: Int, from: Int, to: Int): Boolean = when {
  from == to -> false
  from < to -> minuteOfDay in from until to
  else -> minuteOfDay >= from || minuteOfDay < to
}

private const val kSlot = 300_000L   // un fundal ține 5 minute
private const val kFade = 3_000L     // și intră lin, în 3 secunde

/** Fundalul de acum: cel ales, sau pe rând câte 5 minute fiecare. */
fun sceneAt(nowMs: Long, only: Scene?): Scene = only ?: Scene.entries[Math.floorMod(nowMs / kSlot, Scene.entries.size.toLong()).toInt()]

/** Fundalul de dinainte, cât timp cel nou încă apare (primele 3 secunde); altfel null. */
fun previousScene(nowMs: Long, only: Scene?): Scene? =
  if (only != null || Math.floorMod(nowMs, kSlot) >= kFade) null else sceneAt(nowMs - kFade, null)

/** Cât de mult se vede fundalul nou: de la 0 la 1 în primele 3 secunde. */
fun fadeIn(nowMs: Long): Float = (Math.floorMod(nowMs, kSlot).toFloat() / kFade).coerceIn(0f, 1f)

/** Cuvântul de sub glicemie, ca pe laptop. */
fun trendWord(t: Trend, ro: Boolean): String = when (t) {
  Trend.DoubleUp -> if (ro) "crește repede" else "rising fast"
  Trend.SingleUp, Trend.FortyFiveUp -> if (ro) "crește" else "rising"
  Trend.Flat -> if (ro) "stabilă" else "steady"
  Trend.FortyFiveDown, Trend.SingleDown -> if (ro) "scade" else "falling"
  Trend.DoubleDown -> if (ro) "scade repede" else "falling fast"
  Trend.Unknown -> ""
}
