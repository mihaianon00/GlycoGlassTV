// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Test

class DemoTest {
  @Test fun demo_readings_end_on_the_chosen_value_like_the_laptop_pictures() {
    val now = 1766700000000
    val r = demoReadings(now, 104)
    assertEquals(37, r.size)
    assertEquals(104, r.last().mgdl); assertEquals(now - 60_000, r.last().tMs)
    assertEquals(-4, deltaOf(r))
    assertEquals(r.sortedBy { it.tMs }, r)
    assertEquals(62, demoReadings(now, 62).last().mgdl)
  }
}
