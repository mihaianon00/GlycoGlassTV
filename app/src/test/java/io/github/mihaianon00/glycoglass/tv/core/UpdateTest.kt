// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {
  private val json = """{"tag_name":"v0.2.0","name":"GlycoGlass TV 0.2.0","body":"**Nou în 0.2.0**\n- Actualizări din aplicație",
    "assets":[{"name":"permisiuni.ps1","browser_download_url":"https://github.com/mihaianon00/GlycoGlassTV/releases/download/v0.2.0/permisiuni.ps1"},
              {"name":"GlycoGlass-TV.apk","browser_download_url":"https://github.com/mihaianon00/GlycoGlassTV/releases/download/v0.2.0/GlycoGlass-TV.apk","size":2500000}]}"""

  @Test fun reads_the_latest_release_from_github() {
    val r = parseRelease(json)!!
    assertEquals("0.2.0", r.version)
    assertEquals("https://github.com/mihaianon00/GlycoGlassTV/releases/download/v0.2.0/GlycoGlass-TV.apk", r.apkUrl)
  }

  @Test fun no_apk_or_bad_answer_means_no_update() {
    assertNull(parseRelease("""{"tag_name":"v0.2.0","assets":[]}"""))
    assertNull(parseRelease("<html>"))
    assertNull(parseRelease("""{"tag_name":"v0.2.0","assets":[{"name":"GlycoGlass-TV.apk","browser_download_url":"http://alt.site/x.apk"}]}"""))   // doar de pe GitHub, prin https
  }

  @Test fun compares_versions_by_numbers() {
    assertTrue(newerVersion("0.2.0", "0.1.0")); assertTrue(newerVersion("0.10.0", "0.9.3")); assertTrue(newerVersion("1.0", "0.9.9"))
    assertFalse(newerVersion("0.1.0", "0.1.0")); assertFalse(newerVersion("0.1.0", "0.2.0")); assertFalse(newerVersion("ciudat", "0.1.0"))
  }
}
