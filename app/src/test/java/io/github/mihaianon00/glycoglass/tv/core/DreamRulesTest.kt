// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import io.github.mihaianon00.glycoglass.tv.core.scene.Scene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamRulesTest {
  @Test fun night_is_from_22_to_7_across_midnight() {
    assertTrue(nightNow(22 * 60, 22 * 60, 7 * 60)); assertTrue(nightNow(3 * 60, 22 * 60, 7 * 60)); assertTrue(nightNow(6 * 60 + 59, 22 * 60, 7 * 60))
    assertFalse(nightNow(7 * 60, 22 * 60, 7 * 60)); assertFalse(nightNow(21 * 60 + 59, 22 * 60, 7 * 60)); assertFalse(nightNow(12 * 60, 22 * 60, 7 * 60))
  }

  @Test fun night_window_inside_one_day_and_off() {
    assertTrue(nightNow(14 * 60, 13 * 60, 15 * 60)); assertFalse(nightNow(16 * 60, 13 * 60, 15 * 60))
    assertFalse(nightNow(23 * 60, 22 * 60, 22 * 60))   // același început și sfârșit = oprit
  }

  @Test fun scenes_change_every_five_minutes_or_stay_on_the_chosen_one() {
    val t0 = 1766700000000 - 1766700000000 % 300_000
    val seen = (0 until 5).map { sceneAt(t0 + it * 300_000L, null) }.toSet()
    assertEquals(5, seen.size)
    assertEquals(sceneAt(t0, null), sceneAt(t0 + 299_999, null))
    assertEquals(Scene.Beach, sceneAt(t0 + 123_456, Scene.Beach))
  }

  @Test fun a_new_scene_fades_in_over_three_seconds() {
    val t0 = 1766700000000 - 1766700000000 % 300_000
    assertEquals(sceneAt(t0 - 1, null), previousScene(t0 + 1000, null))
    assertEquals(0f, fadeIn(t0), 0.001f); assertEquals(0.5f, fadeIn(t0 + 1500), 0.001f); assertEquals(1f, fadeIn(t0 + 3000), 0.001f)
    assertNull(previousScene(t0 + 1000, Scene.Beach))
  }

  @Test fun trend_words_like_the_laptop() {
    assertEquals("stabilă", trendWord(Trend.Flat, true)); assertEquals("scade", trendWord(Trend.FortyFiveDown, true))
    assertEquals("crește repede", trendWord(Trend.DoubleUp, true)); assertEquals("steady", trendWord(Trend.Flat, false)); assertEquals("", trendWord(Trend.Unknown, true))
  }
}
