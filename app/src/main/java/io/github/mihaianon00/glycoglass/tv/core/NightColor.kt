// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

/** Culorile vii ale screensaverului de noapte, roșu jos, verde în țintă, galben sus, portocaliu închis foarte sus. */
object NightColor {
  val red = 0xFFFF3B3B.toInt()
  val green = 0xFF2EE65A.toInt()
  val yellow = 0xFFFFD21F.toInt()
  val darkOrange = 0xFFE0621A.toInt()
  val grey = 0xFF4A5058.toInt()
}

/** Foarte mare înseamnă peste 250 mg/dL (pragul alarmei „mare” de pe laptop), dar niciodată sub ținta de sus. */
fun nightColor(mgdl: Int?, lo: Int, hi: Int, veryHigh: Int = 250): Int = when {
  mgdl == null -> NightColor.grey
  mgdl < lo -> NightColor.red
  mgdl <= hi -> NightColor.green
  mgdl <= maxOf(veryHigh, hi) -> NightColor.yellow
  else -> NightColor.darkOrange
}
