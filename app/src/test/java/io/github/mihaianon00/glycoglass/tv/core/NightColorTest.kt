// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Test

class NightColorTest {
  @Test fun night_colours_by_level() {
    assertEquals(NightColor.red, nightColor(69, 70, 180))
    assertEquals(NightColor.green, nightColor(70, 70, 180))
    assertEquals(NightColor.green, nightColor(180, 70, 180))
    assertEquals(NightColor.yellow, nightColor(181, 70, 180))
    assertEquals(NightColor.yellow, nightColor(250, 70, 180))
    assertEquals(NightColor.darkOrange, nightColor(251, 70, 180))
    assertEquals(NightColor.grey, nightColor(null, 70, 180))
  }

  @Test fun very_high_never_below_the_target() {   // o țintă de sus peste 250 mută și pragul de „foarte mare”
    assertEquals(NightColor.green, nightColor(270, 70, 280))
    assertEquals(NightColor.darkOrange, nightColor(281, 70, 280))
  }
}
