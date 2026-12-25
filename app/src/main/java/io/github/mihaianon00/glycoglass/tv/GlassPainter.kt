// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import io.github.mihaianon00.glycoglass.tv.core.BarStyle
import io.github.mihaianon00.glycoglass.tv.core.Freshness
import io.github.mihaianon00.glycoglass.tv.core.Glance
import io.github.mihaianon00.glycoglass.tv.core.Look
import io.github.mihaianon00.glycoglass.tv.core.Palette
import io.github.mihaianon00.glycoglass.tv.core.Reading
import io.github.mihaianon00.glycoglass.tv.core.barHeightPx
import io.github.mihaianon00.glycoglass.tv.core.chartPoints
import io.github.mihaianon00.glycoglass.tv.core.colorOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** Tot ce trebuie ca să desenezi bara o dată. alarm: 0 nimic, 1 scăzută, 2 foarte scăzută. */
data class BarState(
  val g: Glance, val look: Look, val alarm: Int, val screenH: Int,
  val r: List<Reading>, val nowMs: Long, val trial: Boolean = false,
)

/**
 * Bara de sus: lipită de marginea de sus, dreaptă sus, rotunjită jos cu raza cât jumătate din înălțime,
 * pe un singur rând. Insulă neagră sau sticlă; la hipo e de două ori mai înaltă și roșie, cu al doilea rând.
 */
class GlassPainter(private val res: Resources) {
  private val text = Paint(Paint.ANTI_ALIAS_FLAG)
  private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
  private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
  private val regular = Typeface.create("sans-serif", Typeface.NORMAL)
  private val dimInk = 0xFFAEB8C2.toInt()

  private sealed class Bit {
    class T(val s: String, val size: Float, val color: Int, val bold: Boolean = false) : Bit()
    object Line : Bit()
    class Chart(val w: Float) : Bit()
  }

  private fun lineH(s: BarState) = barHeightPx(s.look.size, s.screenH, false).toFloat()

  private fun bits(s: BarState): List<Bit> {
    val h = lineH(s)
    val alarm = s.alarm > 0
    val ink = if (alarm) Palette.alarmInk else Palette.ink
    val dim = if (alarm) Palette.alarmInk else dimInk
    val g = s.g
    val out = ArrayList<Bit>()
    when {
      g.freshness == null -> out += Bit.T(res.getString(R.string.bar_none), 0.5f * h, Palette.grey)
      g.freshness == Freshness.Stale && !s.trial -> out += Bit.T(res.getString(R.string.bar_stale, g.ageMin), 0.46f * h, Palette.grey)
      else -> {
        out += Bit.T(g.value, 0.66f * h, if (alarm) Palette.alarmInk else colorOf(g), true)
        out += Bit.T(g.unit, 0.34f * h, dim)
        if (g.arrow.isNotEmpty()) out += Bit.T(g.arrow, 0.56f * h, ink)
        if (g.delta.isNotEmpty()) out += Bit.T(g.delta, 0.48f * h, dim)
        if (s.trial) out += Bit.T(res.getString(R.string.bar_trial), 0.4f * h, ink)
        else if (g.freshness == Freshness.Aging) out += Bit.T(res.getString(R.string.bar_aging, g.ageMin), 0.4f * h, dim)
      }
    }
    if (s.look.long && !alarm) {
      out += Bit.Line
      if (g.freshness == Freshness.Fresh) out += Bit.T(res.getString(R.string.bar_age, g.ageMin), 0.4f * h, dim)
      if (s.r.any { s.nowMs - it.tMs in 0..3_600_000L }) out += Bit.Chart(2.2f * h)
      out += Bit.Line
      out += Bit.T(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(s.nowMs)), 0.48f * h, dim)
    }
    return out
  }

  private fun width(b: Bit, h: Float): Float = when (b) {
    is Bit.T -> { prep(b); text.measureText(b.s) }
    is Bit.Line -> max(1f, h / 30f)
    is Bit.Chart -> b.w
  }

  private fun prep(b: Bit.T) { text.textSize = b.size; text.typeface = if (b.bold) medium else regular; text.color = b.color }

  private fun alarmLine(s: BarState): Bit.T =
    Bit.T(res.getString(if (s.alarm >= 2) R.string.bar_very_low else R.string.bar_low), 0.4f * lineH(s), Palette.alarmInk)

  private fun rowWidth(s: BarState, bits: List<Bit>): Float {
    val h = lineH(s)
    return h + bits.sumOf { width(it, h).toDouble() }.toFloat() + 0.28f * h * (bits.size - 1).coerceAtLeast(0)
  }

  /** Lățimea și înălțimea, în puncte de ecran. */
  fun measure(s: BarState): Pair<Int, Int> {
    val h = lineH(s)
    var w = rowWidth(s, bits(s))
    if (s.alarm > 0) w = max(w, h + width(alarmLine(s), h))
    return w.toInt() + 1 to (if (s.alarm > 0) 2 * h else h).toInt()
  }

  /** Desenează bara în colțul (0,0) al pânzei și întoarce lățimea ei. */
  fun drawBar(c: Canvas, s: BarState): Int {
    val (wi, hi) = measure(s)
    val w = wi.toFloat(); val total = hi.toFloat(); val h = lineH(s)
    val r = min(total / 2f, w / 2f)
    val shape = Path().apply { addRoundRect(RectF(0f, 0f, w, total), floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r), Path.Direction.CW) }
    fill.style = Paint.Style.FILL
    fill.color = when { s.alarm > 0 -> Palette.low; s.look.style == BarStyle.Glass -> Palette.glass; else -> Palette.island }
    c.drawPath(shape, fill)
    if (s.alarm == 0 && s.look.style == BarStyle.Glass) {
      // marginea fină numai pe laterale și jos: sus bara e lipită de marginea ecranului
      val e = 0.5f
      val edge = Path().apply {
        moveTo(e, 0f); lineTo(e, total - r)
        arcTo(RectF(e, total - 2 * r, e + 2 * r, total - e), 180f, -90f, false)
        lineTo(w - e - r, total - e)
        arcTo(RectF(w - e - 2 * r, total - 2 * r, w - e, total - e), 90f, -90f, false)
        lineTo(w - e, 0f)
      }
      fill.style = Paint.Style.STROKE; fill.strokeWidth = 1f; fill.color = Palette.glassEdge
      c.drawPath(edge, fill)
    }
    val row = bits(s)
    var x = (w - rowWidth(s, row)) / 2f + h / 2f
    for (b in row) {
      val bw = width(b, h)
      when (b) {
        is Bit.T -> { prep(b); c.drawText(b.s, x, centre(h / 2f), text) }
        is Bit.Line -> { fill.style = Paint.Style.FILL; fill.color = 0x4DFFFFFF; c.drawRect(x, 0.28f * h, x + bw, 0.72f * h, fill) }
        is Bit.Chart -> chart(c, s, x, 0.25f * h, bw, 0.5f * h)
      }
      x += bw + 0.28f * h
    }
    if (s.alarm > 0) {
      val t = alarmLine(s); prep(t)
      c.drawText(t.s, (w - text.measureText(t.s)) / 2f, centre(1.45f * h), text)
    }
    return wi
  }

  private fun centre(y: Float): Float { val fm = text.fontMetrics; return y - (fm.ascent + fm.descent) / 2f }

  private fun chart(c: Canvas, s: BarState, x: Float, y: Float, w: Float, h: Float) {
    fun yOf(mg: Int) = y + h * (1f - (mg.coerceIn(40, 300) - 40) / 260f)
    fill.style = Paint.Style.FILL
    fill.color = (Palette.ok and 0x00FFFFFF) or 0x24000000
    c.drawRect(x, yOf(s.look.hi), x + w, yOf(s.look.lo), fill)
    val pts = chartPoints(s.r, s.nowMs, w, h, 3_600_000L)
    if (pts.size < 2) return
    val p = Path()
    pts.forEachIndexed { i, (px, py) -> if (i == 0) p.moveTo(x + px, y + py) else p.lineTo(x + px, y + py) }
    fill.style = Paint.Style.STROKE; fill.strokeWidth = max(1.2f, h / 12f); fill.color = Palette.ink
    c.drawPath(p, fill)
  }
}
