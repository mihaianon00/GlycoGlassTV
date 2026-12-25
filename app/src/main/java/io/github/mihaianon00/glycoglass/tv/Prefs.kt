// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.content.Context
import io.github.mihaianon00.glycoglass.tv.core.BarSize
import io.github.mihaianon00.glycoglass.tv.core.BarStyle
import io.github.mihaianon00.glycoglass.tv.core.Look
import io.github.mihaianon00.glycoglass.tv.core.PillMode
import io.github.mihaianon00.glycoglass.tv.core.Site
import io.github.mihaianon00.glycoglass.tv.core.TvSettings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import io.github.mihaianon00.glycoglass.tv.core.SecretBox
import java.security.KeyStore
import java.util.Locale
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Setările stau numai pe televizor, în spațiul privat al aplicației. */
object Prefs {
  private fun sp(c: Context) = c.getSharedPreferences("glycoglass", Context.MODE_PRIVATE)

  fun romanian(): Boolean = Locale.getDefault().language == "ro"

  // cheia de criptare stă în Android Keystore: nu poate fi citită sau scoasă din televizor
  private val box = SecretBox {
    val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (ks.getKey("glycoglass-secrets", null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
      init(KeyGenParameterSpec.Builder("glycoglass-secrets", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
      generateKey()
    }
  }

  /** Valoarea decriptată; una veche, necriptată, se citește o dată și se criptează la următoarea salvare. */
  private fun reveal(v: String?): String? = when {
    v.isNullOrEmpty() -> null
    v.startsWith("v1:") -> box.open(v)
    else -> v
  }

  fun load(c: Context): TvSettings {
    val p = sp(c)
    val legacy = listOf("token", "secret").any { p.getString(it, null)?.let { v -> v.isNotEmpty() && !v.startsWith("v1:") } == true }
    val base = p.getString("site", null)
    val d = Look()
    val loaded = TvSettings(
      site = base?.let { Site(it, reveal(p.getString("token", null))) },
      secret = reveal(p.getString("secret", null)) ?: "",
      look = Look(
        mmol = p.getBoolean("mmol", false), ro = romanian(), lo = p.getInt("lo", d.lo), hi = p.getInt("hi", d.hi),
        mode = enumOr(p.getString("mode", null), PillMode.Always), style = enumOr(p.getString("style", null), BarStyle.Island),
        size = enumOr(p.getString("size", null), BarSize.Small), long = p.getBoolean("long", false), dropPct = p.getInt("drop", 0).coerceIn(0, 5), veryHigh = p.getInt("veryHigh", d.veryHigh),
      ),
      sound = p.getBoolean("sound", true),
      scene = io.github.mihaianon00.glycoglass.tv.core.scene.Scene.entries.firstOrNull { it.name == p.getString("scene", null) },
      nightFrom = p.getInt("nightFrom", 22 * 60), nightTo = p.getInt("nightTo", 7 * 60), keepOn = p.getBoolean("keepOn", true),
    )
    if (legacy) save(c, loaded)   // cheile vechi, necriptate, se criptează acum
    return loaded
  }

  fun save(c: Context, s: TvSettings) {
    sp(c).edit().apply {
      if (s.site == null) remove("site") else putString("site", s.site.base)
      if (s.site?.token == null) remove("token") else putString("token", box.seal(s.site.token))
      if (s.secret.isEmpty()) remove("secret") else putString("secret", box.seal(s.secret))
      putBoolean("mmol", s.look.mmol); putInt("lo", s.look.lo); putInt("hi", s.look.hi)
      putString("mode", s.look.mode.name); putString("style", s.look.style.name); putString("size", s.look.size.name)
      putBoolean("long", s.look.long); putInt("drop", s.look.dropPct); putInt("veryHigh", s.look.veryHigh); putBoolean("sound", s.sound)
      if (s.scene == null) remove("scene") else putString("scene", s.scene.name)
      putInt("nightFrom", s.nightFrom); putInt("nightTo", s.nightTo); putBoolean("keepOn", s.keepOn)
    }.apply()
  }

  private inline fun <reified E : Enum<E>> enumOr(name: String?, d: E): E = enumValues<E>().firstOrNull { it.name == name } ?: d
}
