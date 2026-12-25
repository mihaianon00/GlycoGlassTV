// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SiteTest {
  @Test fun cleans_pasted_addresses() {
    val want = Site("https://ns.exemplu.ro", null)
    for (s in listOf(" https://ns.exemplu.ro/ ", "ns.exemplu.ro", "https://ns.exemplu.ro/api/v1", "https://ns.exemplu.ro/api/v1/")) assertEquals(s, want, parseSite(s))
    assertEquals(Site("http://192.168.1.5:1337", null), parseSite("http://192.168.1.5:1337"))
  }

  @Test fun takes_the_token_from_the_address() {
    assertEquals(Site("https://ns.exemplu.ro", "tv-abc123"), parseSite("https://ns.exemplu.ro/?token=tv-abc123"))
  }

  @Test fun refuses_non_addresses() {
    assertNull(parseSite(""))
    assertNull(parseSite("nu e o adresă"))
    assertNull(parseSite("ftp://x.ro"))
  }

  @Test fun asks_for_the_last_three_hours() {
    assertEquals(
      "https://ns.exemplu.ro/api/v1/entries/sgv.json?count=400&find%5Bdate%5D%5B%24gte%5D=1766689200000&token=tv-abc123",
      entriesUrl(Site("https://ns.exemplu.ro", "tv-abc123"), 1766700000000),
    )
  }

  @Test fun hashes_the_api_secret() {
    assertEquals("a94a8fe5ccb19ba61c4c0873d391e987982fbbd3", apiSecretHeader("test"))
  }
}
