// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import java.security.Key
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/**
 * Cheia API și tokenul Nightscout stau pe televizor numai criptate (AES-GCM). Pe televizor cheia de criptare e ținută
 * de Android Keystore și nu poate fi scoasă din aparat; aici se primește doar o funcție care o dă.
 */
class SecretBox(private val key: () -> Key) {
  /** Textul criptat, cu prefixul „v1:”; altul de fiecare dată, chiar pentru același text. */
  fun seal(plain: String): String {
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.ENCRYPT_MODE, key())
    return "v1:" + Base64.getEncoder().encodeToString(c.iv + c.doFinal(plain.toByteArray(Charsets.UTF_8)))
  }

  /** Textul inițial, sau null dacă nu e un text criptat de noi cu aceeași cheie. */
  fun open(sealed: String): String? {
    if (!sealed.startsWith("v1:")) return null
    return try {
      val all = Base64.getDecoder().decode(sealed.removePrefix("v1:"))
      if (all.size < 13) return null
      val c = Cipher.getInstance("AES/GCM/NoPadding")
      c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, all, 0, 12))
      String(c.doFinal(all, 12, all.size - 12), Charsets.UTF_8)
    } catch (_: Exception) { null }
  }
}
