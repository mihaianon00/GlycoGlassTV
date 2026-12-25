// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrTest {
  private val address = "http://192.168.1.23:48123/k/0123456789abcdef0123456789abcdef"

  @Test fun the_setup_address_fits_and_reads_back() {
    val q = qrCode(address)
    assertEquals(QR_SIDE * QR_SIDE, q.size)
    assertEquals(address, qrRead(q))
  }

  @Test fun too_long_gives_nothing() {
    assertTrue(qrCode("a".repeat(107)).isEmpty())
    assertEquals("a".repeat(106), qrRead(qrCode("a".repeat(106))))
  }

  @Test fun the_three_corner_squares_are_there() {
    val q = qrCode(address)
    for ((x, y) in listOf(0 to 0, 30 to 0, 0 to 30)) assertTrue("$x,$y", q[y * QR_SIDE + x])
    assertTrue(!q[1 * QR_SIDE + 1])  // inelul alb din pătratul de colț
  }
}
