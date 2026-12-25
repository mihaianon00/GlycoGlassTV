// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import javax.crypto.KeyGenerator

class SecretBoxTest {
  private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

  @Test fun the_secret_goes_in_locked_and_comes_out_the_same() {
    val box = SecretBox { key }
    val sealed = box.seal("taina-mea-123")
    assertFalse(sealed.contains("taina"))
    assertEquals("taina-mea-123", box.open(sealed))
  }

  @Test fun same_secret_locks_differently_each_time() {
    val box = SecretBox { key }
    assertNotEquals(box.seal("x"), box.seal("x"))
  }

  @Test fun a_changed_or_foreign_value_does_not_open() {
    val box = SecretBox { key }
    val other = SecretBox { KeyGenerator.getInstance("AES").apply { init(256) }.generateKey() }
    assertNull(other.open(box.seal("x")))
    assertNull(box.open("nu-e-criptat"))
    assertEquals("", box.open(box.seal("")))
  }
}
