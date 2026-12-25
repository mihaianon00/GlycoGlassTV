// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

private val kVolume = setOf(24, 25, 164)  // KeyEvent.KEYCODE_VOLUME_UP, VOLUME_DOWN, VOLUME_MUTE

/**
 * Cât sună alarma, bara ține telecomanda. Orice buton o liniștește și dă telecomanda înapoi pe loc, ca omul să nu rămână
 * blocat (în Setări televizorul ascunde bara, deci n-ar vedea de ce). Volumul merge mereu la televizor.
 */
fun stopsAlarm(keyCode: Int): Boolean = keyCode !in kVolume
