// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

/** level: 0 nimic, 1 scăzută, 2 foarte scăzută; beep: sună acum. */
data class AlarmOut(val level: Int, val beep: Boolean)

/**
 * Hipo la televizor, cu pragurile laptopului: intră sub 70 (sub 54 foarte scăzută) și iese abia la 75 (59),
 * ca să nu clipească între 69 și 71. Sună la intrare, apoi la 5 minute; OK tace 15 minute. Valorile vechi nu sună.
 */
class LowAlarm(private val snoozeMs: Long = 15 * kMinute, private val repeatMs: Long = 5 * kMinute) {
  private var level = 0
  private var lastBeepMs: Long? = null
  private var snoozeUntilMs = 0L

  fun tick(latest: Reading?, nowMs: Long, sound: Boolean): AlarmOut {
    if (latest == null || freshness(latest.tMs, nowMs) == Freshness.Stale) return clear()
    val v = latest.mgdl
    val was = level
    val now = when {
      v < 54 || (was == 2 && v < 59) -> 2
      v < 70 || (was >= 1 && v < 75) -> 1
      else -> 0
    }
    if (now == 0) return clear()
    level = now
    val worse = now > was
    if (worse) snoozeUntilMs = 0  // a coborât mai jos: se spune imediat, chiar dacă omul amânase
    val last = lastBeepMs
    val beep = sound && (worse || (nowMs >= snoozeUntilMs && (last == null || nowMs - last >= repeatMs)))
    if (beep) lastBeepMs = nowMs
    return AlarmOut(now, beep)
  }

  fun snooze(nowMs: Long) { snoozeUntilMs = nowMs + snoozeMs }

  /** OK ține numai până trece hipo sau până coboară mai jos; atunci telecomanda trebuie să poată opri iar sunetul. */
  fun snoozed(nowMs: Long): Boolean = nowMs < snoozeUntilMs

  private fun clear(): AlarmOut {
    level = 0; lastBeepMs = null; snoozeUntilMs = 0
    return AlarmOut(0, false)
  }
}
