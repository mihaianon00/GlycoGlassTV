// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LowAlarmTest {
  private val m = 60_000L
  private val t0 = 1766700000000
  private fun r(v: Int, at: Long) = Reading(at, v, Trend.Flat)

  @Test fun beeps_when_low_then_every_five_minutes() {
    val a = LowAlarm()
    assertEquals(AlarmOut(1, true), a.tick(r(69, t0), t0, true))
    assertEquals(AlarmOut(1, false), a.tick(r(68, t0 + m), t0 + m, true))
    assertEquals(AlarmOut(1, true), a.tick(r(67, t0 + 5 * m), t0 + 5 * m, true))
  }

  @Test fun ok_silences_for_fifteen_minutes_but_stays_red() {
    val a = LowAlarm()
    a.tick(r(65, t0), t0, true)
    a.snooze(t0 + m)
    assertEquals(AlarmOut(1, false), a.tick(r(64, t0 + 10 * m), t0 + 10 * m, true))
    assertEquals(AlarmOut(1, true), a.tick(r(64, t0 + 16 * m), t0 + 16 * m, true))
  }

  @Test fun leaves_only_at_seventy_five_and_very_low_at_fifty_four() {
    val a = LowAlarm()
    a.tick(r(69, t0), t0, true)
    assertEquals(1, a.tick(r(72, t0 + m), t0 + m, true).level)
    assertEquals(0, a.tick(r(75, t0 + 2 * m), t0 + 2 * m, true).level)
    assertEquals(AlarmOut(2, true), a.tick(r(53, t0 + 3 * m), t0 + 3 * m, true))
    assertEquals(2, a.tick(r(57, t0 + 4 * m), t0 + 4 * m, true).level)
  }

  @Test fun old_values_and_sound_off_never_beep() {
    assertEquals(AlarmOut(0, false), LowAlarm().tick(r(50, t0 - 20 * m), t0, true))
    assertEquals(AlarmOut(2, false), LowAlarm().tick(r(50, t0), t0, false))
    assertEquals(AlarmOut(0, false), LowAlarm().tick(null, t0, true))
  }

  @Test fun a_new_low_after_recovery_beeps_again_even_if_snoozed_before() {
    val a = LowAlarm()
    a.tick(r(65, t0), t0, true)
    a.snooze(t0)
    a.tick(r(80, t0 + 2 * m), t0 + 2 * m, true)
    assertEquals(AlarmOut(1, true), a.tick(r(66, t0 + 4 * m), t0 + 4 * m, true))
  }

  @Test fun going_very_low_beeps_at_once_even_when_snoozed() {
    val a = LowAlarm()
    a.tick(r(65, t0), t0, true)
    a.snooze(t0 + m)
    assertEquals(AlarmOut(2, true), a.tick(r(52, t0 + 2 * m), t0 + 2 * m, true))
  }

  @Test fun ok_holds_only_until_recovery_or_a_deeper_low() {
    val a = LowAlarm()
    a.tick(r(65, t0), t0, true)
    a.snooze(t0)
    assertTrue(a.snoozed(t0 + m))
    a.tick(r(52, t0 + 2 * m), t0 + 2 * m, true)
    assertFalse(a.snoozed(t0 + 2 * m))
    a.snooze(t0 + 3 * m)
    a.tick(r(80, t0 + 4 * m), t0 + 4 * m, true)
    assertFalse(a.snoozed(t0 + 4 * m))
    val b = LowAlarm()
    b.tick(r(65, t0), t0, true)
    b.snooze(t0)
    assertFalse(b.snoozed(t0 + 15 * m))
  }

  @Test fun beep_is_short_and_clean() {
    val s = beepSamples(48000)
    assertTrue(s.size in 24000..48000)
    assertTrue(s.any { it > 8000 })
    assertEquals(0, s.last().toInt())
  }
}
