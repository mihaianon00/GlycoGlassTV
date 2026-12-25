// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlanceTest {
  private val m = 60_000L
  private val now = 1766700000000

  @Test fun freshness_like_the_laptop() {
    assertEquals(Freshness.Fresh, freshness(now - 9 * m, now))
    assertEquals(Freshness.Aging, freshness(now - 10 * m, now))
    assertEquals(Freshness.Stale, freshness(now - 15 * m, now))
    assertEquals(Freshness.Stale, freshness(now + 3 * m, now))
    assertEquals(Freshness.Fresh, freshness(now + m, now))
  }

  @Test fun zones() {
    assertEquals(Zone.Low, zoneOf(69, 70, 180))
    assertEquals(Zone.InRange, zoneOf(70, 70, 180))
    assertEquals(Zone.InRange, zoneOf(180, 70, 180))
    assertEquals(Zone.High, zoneOf(181, 70, 180))
  }

  @Test fun delta_against_five_minutes_ago_even_with_one_minute_data() {
    val oneMin = (0..10).map { Reading(now - (10 - it) * m, 100 + it, Trend.Flat) }   // 100..110, la un minut
    assertEquals(5, deltaOf(oneMin))
    assertEquals(-4, deltaOf(listOf(Reading(now - 5 * m, 108, Trend.Flat), Reading(now, 104, Trend.Flat))))
    assertNull(deltaOf(listOf(Reading(now - 20 * m, 108, Trend.Flat), Reading(now, 104, Trend.Flat))))
    assertNull(deltaOf(listOf(Reading(now, 104, Trend.Flat))))
  }

  @Test fun formats() {
    assertEquals("104", formatValue(104, false, true))
    assertEquals("5,8", formatValue(104, true, true))
    assertEquals("5.8", formatValue(104, true, false))
    assertEquals("−4", formatDelta(-4, false, true))
    assertEquals("+3", formatDelta(3, false, true))
    assertEquals("0", formatDelta(0, false, true))
    assertEquals("−0,2", formatDelta(-4, true, true))
    assertEquals("−0,1", formatDelta(-1, true, true))
  }

  @Test fun the_pill_of_the_presentation() {
    val g = glance(listOf(Reading(now - 6 * m, 108, Trend.Flat), Reading(now - m, 104, Trend.FortyFiveDown)), now, Look())
    assertEquals(Glance("104", "mg/dL", "↘", "−4", 1, Freshness.Fresh, Zone.InRange, true), g)
    assertEquals(Palette.ok, colorOf(g))
  }

  @Test fun outside_target_mode_hides_good_values_but_not_old_ones() {
    val look = Look(mode = PillMode.OutsideTarget)
    assertFalse(glance(listOf(Reading(now, 104, Trend.Flat)), now, look).visible)
    assertTrue(glance(listOf(Reading(now, 65, Trend.Flat)), now, look).visible)
    val old = glance(listOf(Reading(now - 23 * m, 104, Trend.Flat)), now, look)
    assertTrue(old.visible)
    assertEquals(23, old.ageMin)
    assertEquals(Palette.grey, colorOf(old))
    assertTrue(glance(emptyList(), now, look).visible)
    assertFalse(glance(listOf(Reading(now, 65, Trend.Flat)), now, Look(mode = PillMode.Hidden)).visible)
  }

  @Test fun no_data() {
    val g = glance(emptyList(), now, Look())
    assertEquals("—", g.value)
    assertNull(g.zone)
    assertEquals(Palette.grey, colorOf(g))
  }

  @Test fun colours_follow_the_zone_and_mmol_unit() {
    assertEquals(Palette.low, colorOf(glance(listOf(Reading(now, 65, Trend.Flat)), now, Look())))
    assertEquals(Palette.high, colorOf(glance(listOf(Reading(now, 200, Trend.Flat)), now, Look())))
    assertEquals("mmol/L", glance(listOf(Reading(now, 104, Trend.Flat)), now, Look(mmol = true)).unit)
  }
}
