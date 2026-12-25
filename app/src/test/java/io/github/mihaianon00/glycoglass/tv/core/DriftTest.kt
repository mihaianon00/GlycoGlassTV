// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DriftTest {
  private val t0 = 1766700000000
  private val m = 60_000L
  private val h3 = 3 * 3_600_000L

  @Test fun bar_shift_stays_small_and_changes_every_three_minutes() {
    for (i in 0 until 1000) assertTrue(abs(barShiftPx(t0 + i * 97_003L)) <= 8)
    val w = t0 - t0 % 180_000
    assertEquals(barShiftPx(w), barShiftPx(w + 179_999))
    assertTrue((0 until 10).map { barShiftPx(w + it * 180_000L) }.toSet().size >= 2)
  }

  @Test fun bar_height_follows_size_screen_and_alarm() {
    assertEquals(30, barHeightPx(BarSize.Small, 1080, false))
    assertEquals(40, barHeightPx(BarSize.Medium, 1080, false))
    assertEquals(104, barHeightPx(BarSize.Large, 2160, false))
    assertEquals(40, barHeightPx(BarSize.Small, 720, true))
  }

  @Test fun bar_top_is_the_edge_unless_lowered() {
    assertEquals(0, barTopPx(0, 1080))
    assertEquals(54, barTopPx(5, 1080))
  }

  @Test fun dream_moves_gently_and_visits_the_whole_screen_in_a_day() {
    val roomW = 1200; val roomH = 700
    var last = dreamOffset(t0, roomW, roomH)
    val quarters = HashSet<Pair<Boolean, Boolean>>()
    for (i in 1..1440) {
      val p = dreamOffset(t0 + i * m, roomW, roomH)
      assertTrue(p.first in 0..roomW && p.second in 0..roomH)
      assertTrue(abs(p.first - last.first) <= 2 && abs(p.second - last.second) <= 2)
      quarters += (p.first > roomW / 2) to (p.second > roomH / 2)
      last = p
    }
    assertEquals(4, quarters.size)
  }

  @Test fun chart_maps_time_and_glucose() {
    val r = listOf(Reading(t0 - 4 * 3_600_000L, 100, Trend.Flat), Reading(t0 - h3, 40, Trend.Flat), Reading(t0 - 90 * m, 30, Trend.Flat), Reading(t0, 300, Trend.Flat))
    val p = chartPoints(r, t0, 200f, 100f)
    assertEquals(3, p.size)
    assertEquals(0f to 100f, p[0])
    assertEquals(100f, p[1].first, 0.01f); assertEquals(100f, p[1].second, 0.01f)
    assertEquals(200f to 0f, p[2])
    val hour = chartPoints(listOf(Reading(t0 - 60 * m, 170, Trend.Flat)), t0, 200f, 100f, 3_600_000L)
    assertEquals(0f, hour[0].first, 0.01f)
  }
}
