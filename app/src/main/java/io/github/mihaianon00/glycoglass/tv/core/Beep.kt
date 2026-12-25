// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Semnalul nostru de hipo: două tonuri scurte, 880 Hz și 1320 Hz, a câte 0,2 s, cu 0,1 s de liniște între ele. */
fun beepSamples(rate: Int): ShortArray {
  val tone = (rate * 0.2).toInt()
  val gap = (rate * 0.1).toInt()
  val edge = (rate * 0.01).toInt().coerceAtLeast(1)
  val out = ShortArray(tone * 2 + gap)
  fun put(at: Int, hz: Double) {
    for (i in 0 until tone) {
      val env = min(1.0, min(i.toDouble() / edge, (tone - 1 - i).toDouble() / edge))
      out[at + i] = (sin(2 * PI * hz * i / rate) * env * 0.6 * Short.MAX_VALUE).toInt().toShort()
    }
  }
  put(0, 880.0)
  put(tone + gap, 1320.0)
  return out
}
