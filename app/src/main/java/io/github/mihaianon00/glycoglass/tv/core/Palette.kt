// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

/** Culorile temei Sticlă de pe laptop (src/core/layout.cpp) și ale barei de sus. */
object Palette {
  val ok = 0xFF4CE36A.toInt()       // în țintă
  val high = 0xFFFFC65A.toInt()     // peste țintă
  val low = 0xFFFF6B78.toInt()      // sub țintă și fondul alarmei
  val panel = 0xFF0E1E30.toInt()
  val ink = 0xFFF4F8FB.toInt()      // scrisul
  val grey = 0xFF8A97A6.toInt()     // date vechi sau lipsă
  val island = 0xFF0B0B0B.toInt()   // insula neagră
  val glass = 0x8C1E242E.toInt()    // sticla, 55%
  val glassEdge = 0x40FFFFFF        // marginea fină a sticlei, 25%
  val alarmInk = 0xFF4A1016.toInt() // scrisul pe fondul roșu
}
