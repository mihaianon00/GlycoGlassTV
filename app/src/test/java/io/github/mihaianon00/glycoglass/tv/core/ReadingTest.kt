// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingTest {
  @Test fun reads_nightscout_entries_oldest_first() {
    val r = parseSgv("""[{"sgv":104,"date":1766700300000,"direction":"FortyFiveDown"},{"sgv":"108","date":1766700000000,"direction":"Flat"}]""")
    assertEquals(listOf(Reading(1766700000000, 108, Trend.Flat), Reading(1766700300000, 104, Trend.FortyFiveDown)), r)
  }

  @Test fun skips_entries_without_value_and_keeps_one_per_time() {
    val r = parseSgv("""[{"type":"mbg","mbg":120,"date":1},{"sgv":104,"date":5},{"sgv":104,"date":5},{"sgv":0,"date":7}]""")
    assertEquals(listOf(Reading(5, 104, Trend.Unknown)), r)
  }

  @Test fun bad_json_gives_nothing() {
    assertTrue(parseSgv("<html>").isEmpty())
    assertTrue(parseSgv("").isEmpty())
  }

  @Test fun arrows_match_the_laptop() {
    assertEquals("⇈↑↗→↘↓⇊", listOf("DoubleUp", "SingleUp", "FortyFiveUp", "Flat", "FortyFiveDown", "SingleDown", "DoubleDown").joinToString("") { arrowOf(trendOf(it)) })
    assertEquals("", arrowOf(trendOf("NOT COMPUTABLE")))
  }

  @Test fun json_reads_escapes_and_nesting() {
    val k = (parseJson("""{"k":["a\"b \u00e9"]}""") as Js.Obj).m["k"] as Js.Arr
    assertEquals(Js.Str("a\"b é"), k.v[0])
  }
}
