// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Același cod QR ca pe laptop (src/core/qr.cpp), adus în Kotlin linie cu linie:
// versiunea 5, corecție L, 108 octeți de date și 26 de corecție, într-un singur bloc, masca 0.
const val QR_SIDE = 37
private const val kData = 108
private const val kEcc = 26

private fun mul(a: Int, b: Int): Int {
  var r = 0
  for (i in 7 downTo 0) {
    r = (r shl 1) xor ((r shr 7) * 0x11D)
    r = r xor (((b shr i) and 1) * a)
  }
  return r and 0xFF
}

private fun correction(d: IntArray): IntArray {
  val g = IntArray(kEcc)
  val r = IntArray(kEcc)
  g[kEcc - 1] = 1
  var root = 1
  for (i in 0 until kEcc) {
    for (j in 0 until kEcc) {
      g[j] = mul(g[j], root)
      if (j + 1 < kEcc) g[j] = g[j] xor g[j + 1]
    }
    root = mul(root, 2)
  }
  for (b in d) {
    val f = b xor r[0]
    for (i in 0 until kEcc - 1) r[i] = r[i + 1]
    r[kEcc - 1] = 0
    for (i in 0 until kEcc) r[i] = r[i] xor mul(g[i], f)
  }
  return r
}

private class Grid {
  val on = BooleanArray(QR_SIDE * QR_SIDE)
  val fixed = BooleanArray(QR_SIDE * QR_SIDE)
  fun set(x: Int, y: Int, v: Boolean) { on[y * QR_SIDE + x] = v; fixed[y * QR_SIDE + x] = true }
}

private fun frame(): Grid {
  val g = Grid()
  for (i in 0 until QR_SIDE) { g.set(6, i, i % 2 == 0); g.set(i, 6, i % 2 == 0) }
  fun finder(cx: Int, cy: Int) {
    for (y in -4..4) for (x in -4..4) {
      val d = max(abs(x), abs(y)); val px = cx + x; val py = cy + y
      if (px >= 0 && py >= 0 && px < QR_SIDE && py < QR_SIDE) g.set(px, py, d != 2 && d != 4)
    }
  }
  finder(3, 3); finder(QR_SIDE - 4, 3); finder(3, QR_SIDE - 4)
  for (y in -2..2) for (x in -2..2) g.set(30 + x, 30 + y, max(abs(x), abs(y)) != 1)
  val data = (1 shl 3) or 0  // corecție L, masca 0
  var rem = data
  for (i in 0 until 10) rem = (rem shl 1) xor ((rem shr 9) * 0x537)
  val bits = ((data shl 10) or rem) xor 0x5412
  fun bit(i: Int) = ((bits shr i) and 1) != 0
  for (i in 0..5) g.set(8, i, bit(i))
  g.set(8, 7, bit(6)); g.set(8, 8, bit(7)); g.set(7, 8, bit(8))
  for (i in 9 until 15) g.set(14 - i, 8, bit(i))
  for (i in 0 until 8) g.set(QR_SIDE - 1 - i, 8, bit(i))
  for (i in 8 until 15) g.set(8, QR_SIDE - 15 + i, bit(i))
  g.set(8, QR_SIDE - 8, true)
  return g
}

private inline fun walk(g: Grid, f: (x: Int, y: Int, i: Int) -> Unit) {
  var i = 0
  var right = QR_SIDE - 1
  while (right >= 1) {
    if (right == 6) right = 5
    for (v in 0 until QR_SIDE) for (j in 0 until 2) {
      val x = right - j
      val up = ((right + 1) and 2) == 0
      val y = if (up) QR_SIDE - 1 - v else v
      if (!g.fixed[y * QR_SIDE + x]) f(x, y, i++)
    }
    right -= 2
  }
}

/** Pătratele codului, rând cu rând (true = negru); gol dacă textul e gol sau are peste 106 octeți. */
fun qrCode(text: String): BooleanArray {
  val t = text.toByteArray(Charsets.UTF_8)
  if (t.isEmpty() || t.size > 106) return BooleanArray(0)
  val d = ArrayList<Int>()
  var fill = 0
  fun put(v: Int, n: Int) {
    for (i in n - 1 downTo 0) {
      if (fill % 8 == 0) d.add(0)
      d[d.size - 1] = d[d.size - 1] or (((v shr i) and 1) shl (7 - fill % 8))
      fill++
    }
  }
  put(4, 4); put(t.size, 8)
  for (c in t) put(c.toInt() and 0xFF, 8)
  put(0, min(4, kData * 8 - fill))
  while (fill % 8 != 0) put(0, 1)
  var p = 0xEC
  while (d.size < kData) { d.add(p); fill += 8; p = p xor 0xEC xor 0x11 }
  for (x in correction(d.toIntArray())) d.add(x)
  val g = frame()
  walk(g) { x, y, i ->
    val b = i < d.size * 8 && ((d[i shr 3] shr (7 - (i and 7))) and 1) != 0
    g.on[y * QR_SIDE + x] = b != ((x + y) % 2 == 0)
  }
  return g.on
}

/** Citește înapoi un cod făcut de qrCode, pentru probe; gol dacă nu se potrivește corecția. */
fun qrRead(q: BooleanArray): String {
  if (q.size != QR_SIDE * QR_SIDE) return ""
  val g = frame()
  val d = IntArray(kData + kEcc)
  walk(g) { x, y, i ->
    if (i < d.size * 8 && q[y * QR_SIDE + x] != ((x + y) % 2 == 0)) d[i shr 3] = d[i shr 3] or (1 shl (7 - (i and 7)))
  }
  val e = correction(d.copyOfRange(0, kData))
  for (i in 0 until kEcc) if (e[i] != d[kData + i]) return ""
  if (d[0] shr 4 != 4) return ""
  val n = ((d[0] and 15) shl 4) or (d[1] shr 4)
  val r = ByteArray(n) { ((((d[1 + it] and 15) shl 4) or (d[2 + it] shr 4)) and 0xFF).toByte() }
  return String(r, Charsets.UTF_8)
}
