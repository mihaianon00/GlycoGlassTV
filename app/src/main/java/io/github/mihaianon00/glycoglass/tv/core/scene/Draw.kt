// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core.scene

// Fundalurile screensaverului se desenează o singură dată, în cod Kotlin simplu, peste o „pânză” mică:
// pe televizor pânza e Canvas-ul Android, pe laptop e Java2D (pentru probe și poze). Nimic luat de altundeva.

/** Un contur: mutări, linii, curbe; închis sau nu. */
class Shape {
  // numere simple, fără obiecte: pe televizor fundalul se desenează de multe ori pe secundă
  private var ops = FloatArray(64)
  private var n = 0
  private fun add(vararg v: Float) { if (n + v.size > ops.size) ops = ops.copyOf(maxOf(ops.size * 2, n + v.size)); for (x in v) ops[n++] = x }
  fun move(x: Float, y: Float) = apply { add(0f, x, y) }
  fun line(x: Float, y: Float) = apply { add(1f, x, y) }
  fun quad(cx: Float, cy: Float, x: Float, y: Float) = apply { add(2f, cx, cy, x, y) }
  fun cubic(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) = apply { add(3f, c1x, c1y, c2x, c2y, x, y) }
  fun close() = apply { add(4f) }

  /** Trece prin toate comenzile; pentru pânzele concrete. */
  fun walk(move: (Float, Float) -> Unit, line: (Float, Float) -> Unit, quad: (Float, Float, Float, Float) -> Unit,
           cubic: (Float, Float, Float, Float, Float, Float) -> Unit, close: () -> Unit) {
    var i = 0
    while (i < n) {
      when (ops[i].toInt()) {
        0 -> { move(ops[i + 1], ops[i + 2]); i += 3 }
        1 -> { line(ops[i + 1], ops[i + 2]); i += 3 }
        2 -> { quad(ops[i + 1], ops[i + 2], ops[i + 3], ops[i + 4]); i += 5 }
        3 -> { cubic(ops[i + 1], ops[i + 2], ops[i + 3], ops[i + 4], ops[i + 5], ops[i + 6]); i += 7 }
        else -> { close(); i += 1 }
      }
    }
  }
}

/** Culoarea unei forme: plină sau în degrade. Culorile sunt ARGB. */
sealed class Fill {
  data class Solid(val c: Int) : Fill()
  class Linear(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val colors: IntArray, val stops: FloatArray) : Fill()
  class Radial(val cx: Float, val cy: Float, val r: Float, val colors: IntArray, val stops: FloatArray) : Fill()
}

/** Pânza: ce știu să facă și Canvas-ul Android, și Java2D. */
interface Draw {
  val w: Float
  val h: Float
  fun fill(s: Shape, f: Fill)
  fun rect(x: Float, y: Float, w: Float, h: Float, f: Fill)
  fun circle(cx: Float, cy: Float, r: Float, f: Fill)
  fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int)
}

fun argb(a: Int, rgb: Int): Int = (a.coerceIn(0, 255) shl 24) or (rgb and 0xFFFFFF)
fun solid(rgb: Int, a: Int = 255) = Fill.Solid(argb(a, rgb))

/** Numere „la întâmplare”, dar mereu aceleași: stelele și firele de nisip stau pe loc de la o pornire la alta. */
class Seeded(seed: Long) {
  private var s = seed
  fun next(): Float { s = (s * 6364136223846793005L + 1442695040888963407L); return ((s ushr 33) and 0xFFFFFF).toFloat() / 0xFFFFFF }
}
