// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import io.github.mihaianon00.glycoglass.tv.core.Freshness
import io.github.mihaianon00.glycoglass.tv.core.Glance
import io.github.mihaianon00.glycoglass.tv.core.Palette
import io.github.mihaianon00.glycoglass.tv.core.PillMode
import io.github.mihaianon00.glycoglass.tv.core.Reading
import io.github.mihaianon00.glycoglass.tv.core.TvSettings
import io.github.mihaianon00.glycoglass.tv.core.Zone
import io.github.mihaianon00.glycoglass.tv.core.chartPoints
import io.github.mihaianon00.glycoglass.tv.core.colorOf
import io.github.mihaianon00.glycoglass.tv.core.dreamOffset
import io.github.mihaianon00.glycoglass.tv.core.fadeIn
import io.github.mihaianon00.glycoglass.tv.core.glance
import io.github.mihaianon00.glycoglass.tv.core.nightColor
import io.github.mihaianon00.glycoglass.tv.core.nightNow
import io.github.mihaianon00.glycoglass.tv.core.previousScene
import io.github.mihaianon00.glycoglass.tv.core.scene.drawScene
import io.github.mihaianon00.glycoglass.tv.core.sceneAt
import io.github.mihaianon00.glycoglass.tv.core.trendWord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Screensaverul. Ziua: un fundal desenat de noi, care se mișcă lin și se schimbă la 5 minute, cu discul HUD de pe Windows
 * în mijloc, graficul pe 3 ore în stânga jos și ora în dreapta jos. Noaptea (22–7, din setări): ecran negru, glicemia din
 * linii subțiri și slabe, ca să nu lumineze camera; la hipo cifra se face roșie, bine vizibilă.
 */
@SuppressLint("ViewConstructor")
class DreamView(c: Context) : View(c) {
  /** Pentru „Vezi screensaverul de noapte”: true = noapte acum, null = după oră. */
  var forceNight: Boolean? = null
  /** Pentru poze și probe: un anume fundal, fără schimbare. */
  var forceScene: io.github.mihaianon00.glycoglass.tv.core.scene.Scene? = null
  private var s = TvSettings()
  private var readings: List<Reading> = emptyList()
  private val p = Paint(Paint.ANTI_ALIAS_FLAG)
  private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
  private val regular = Typeface.create("sans-serif", Typeface.NORMAL)
  private val light = Typeface.create("sans-serif-light", Typeface.NORMAL)
  private val dim = 0xFFC9D2DB.toInt()
  private var drawMs = 0L
  private var frames = 0

  /** Citește din nou setările și valorile ținute de PillService, apoi redesenează. */
  fun refresh() {
    s = Prefs.load(context)
    readings = Store.readings
    invalidate()
  }

  fun isNight(now: Long = System.currentTimeMillis()): Boolean {
    forceNight?.let { return it }
    val c = Calendar.getInstance().apply { timeInMillis = now }
    return nightNow(c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE), s.nightFrom, s.nightTo)
  }

  override fun onDraw(c: Canvas) {
    val started = System.nanoTime()
    val now = System.currentTimeMillis()
    val g = glance(readings, now, s.look.copy(mode = PillMode.Always))
    if (isNight(now)) { night(c, g, now); postInvalidateDelayed(60_000); return }
    val w = width.toFloat(); val h = height.toFloat()
    val t = ((now / 1000.0) % 86_400.0).toFloat()
    val d = CanvasDraw(c, w, h)
    val only = forceScene ?: s.scene
    val prev = previousScene(now, only)
    if (prev != null) drawScene(prev, d, t)
    val a = if (prev != null) (fadeIn(now) * 255).toInt() else 255
    if (a < 255) c.saveLayerAlpha(0f, 0f, w, h, a)
    drawScene(sceneAt(now, only), d, t)
    if (a < 255) c.restore()
    hud(c, g, now, w, h)
    val ms = (System.nanoTime() - started) / 1_000_000; drawMs += ms; frames++
    if (frames % 50 == 0) { android.util.Log.i("GlycoGlassTV", "screensaver: ${drawMs / frames} ms pe cadru"); drawMs = 0; frames = 0 }
    postInvalidateDelayed((100 - ms).coerceAtLeast(16))   // cam 10 imagini pe secundă: destul pentru zăpadă, valuri și licurici
  }

  private fun text(c: Canvas, str: String, x: Float, y: Float, size: Float, color: Int, face: Typeface, align: Paint.Align = Paint.Align.CENTER, spacing: Float = 0f) {
    p.style = Paint.Style.FILL; p.shader = null; p.textSize = size; p.typeface = face; p.color = color; p.textAlign = align; p.letterSpacing = spacing
    c.drawText(str, x, y, p); p.letterSpacing = 0f; p.textAlign = Paint.Align.LEFT
  }

  private fun glass(c: Canvas, r: RectF, radius: Float) {
    p.shader = null; p.style = Paint.Style.FILL; p.color = 0xA6081424.toInt(); c.drawRoundRect(r, radius, radius, p)
    p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = 0x3DFFFFFF; c.drawRoundRect(r, radius, radius, p)
  }

  private fun hud(c: Canvas, g: Glance, now: Long, w: Float, h: Float) {
    val (ox, oy) = dreamOffset(now, (w * 0.06f).toInt(), (h * 0.06f).toInt())
    val dx = ox - w * 0.03f; val dy = oy - h * 0.03f
    val cx = w / 2 + dx; val cy = h * 0.46f + dy; val r = h * 0.25f
    val stale = g.freshness == null || g.freshness == Freshness.Stale
    val col = colorOf(g)
    // discul de sticlă, cu cercul punctat și gradațiile, ca pe Windows
    p.shader = null; p.style = Paint.Style.FILL; p.color = 0xBA081424.toInt(); c.drawCircle(cx, cy, r, p)
    p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = 0x47FFFFFF; c.drawCircle(cx, cy, r, p)
    p.pathEffect = DashPathEffect(floatArrayOf(2f, 9f), 0f); p.color = 0x33FFFFFF; c.drawCircle(cx, cy, r * 1.14f, p); p.pathEffect = null
    p.strokeWidth = 1.5f; p.color = 0x2EFFFFFF
    for (k in 0 until 72) {
      val a = Math.toRadians(k * 5.0); val r0 = r * 1.03f; val r1 = r * (if (k % 6 == 0) 1.08f else 1.055f)
      c.drawLine(cx + (r0 * Math.cos(a)).toFloat(), cy + (r0 * Math.sin(a)).toFloat(), cx + (r1 * Math.cos(a)).toFloat(), cy + (r1 * Math.sin(a)).toFloat(), p)
    }
    // inelul: arată unde e glicemia, de la 40 la 300 mg/dL
    val ring = RectF(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f)
    p.strokeWidth = r * 0.045f; p.strokeCap = Paint.Cap.ROUND; p.color = 0x33FFFFFF
    c.drawArc(ring, 135f, 270f, false, p)
    val last = readings.lastOrNull()
    if (!stale && last != null) {
      val f = ((last.mgdl.coerceIn(40, 300) - 40) / 260f)
      p.color = col; c.drawArc(ring, 135f, 270f * f, false, p)
      val a = Math.toRadians(135.0 + 270.0 * f)
      p.style = Paint.Style.FILL; p.color = Palette.ink
      c.drawCircle(cx + (r * 0.88f * Math.cos(a)).toFloat(), cy + (r * 0.88f * Math.sin(a)).toFloat(), r * 0.04f, p)
    }
    p.strokeCap = Paint.Cap.BUTT
    // textele din disc
    val ro = Prefs.romanian()
    text(c, if (ro) "GLICEMIE" else "GLUCOSE", cx, cy - r * 0.42f, r * 0.085f, dim, medium, spacing = 0.25f)
    if (stale) {
      text(c, "—", cx, cy + r * 0.14f, r * 0.5f, Palette.grey, medium)
      text(c, if (g.freshness == null) resources.getString(R.string.bar_none) else resources.getString(R.string.bar_stale, g.ageMin), cx, cy + r * 0.4f, r * 0.095f, Palette.grey, regular)
    } else {
      p.typeface = medium; p.textSize = r * 0.52f; val vw = p.measureText(g.value)
      p.typeface = regular; p.textSize = r * 0.3f; val aw = if (g.arrow.isEmpty()) 0f else p.measureText(" " + g.arrow)
      val left = cx - (vw + aw) / 2
      text(c, g.value, left, cy + r * 0.15f, r * 0.52f, col, medium, Paint.Align.LEFT)
      if (aw > 0) text(c, " " + g.arrow, left + vw, cy + r * 0.1f, r * 0.3f, col, regular, Paint.Align.LEFT)
      val word = last?.let { trendWord(it.trend, ro) } ?: ""
      text(c, listOf(listOf(g.delta, g.unit).filter { it.isNotEmpty() }.joinToString(" "), word).filter { it.isNotEmpty() }.joinToString(" · "), cx, cy + r * 0.36f, r * 0.1f, Palette.ink, regular)
      text(c, resources.getString(if (g.freshness == Freshness.Aging) R.string.bar_stale_soft else R.string.bar_age, g.ageMin), cx, cy + r * 0.53f, r * 0.085f, dim, regular)
    }
    // graficul pe 3 ore, în stânga jos
    val card = RectF(w * 0.05f + dx, h * 0.73f + dy, w * 0.27f + dx, h * 0.93f + dy)
    glass(c, card, h * 0.022f)
    text(c, if (ro) "ULTIMELE 3 ORE" else "LAST 3 HOURS", card.left + h * 0.02f, card.top + h * 0.04f, h * 0.019f, Palette.ink, medium, Paint.Align.LEFT, 0.12f)
    val cxl = card.left + h * 0.02f; val cyt = card.top + h * 0.06f; val cw = card.width() - h * 0.04f; val ch = card.height() - h * 0.08f
    fun yOf(mg: Int) = cyt + ch * (1f - (mg.coerceIn(40, 300) - 40) / 260f)
    p.style = Paint.Style.FILL; p.color = 0x264CE36A; c.drawRect(cxl, yOf(s.look.hi), cxl + cw, yOf(s.look.lo), p)
    val pts = chartPoints(readings, now, cw, ch)
    if (pts.size >= 2) {
      val path = Path(); pts.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(cxl + x, cyt + y) else path.lineTo(cxl + x, cyt + y) }
      p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.0028f; p.color = Palette.ink; c.drawPath(path, p)
      val (lx, ly) = pts.last(); p.style = Paint.Style.FILL; p.color = col; c.drawCircle(cxl + lx, cyt + ly, h * 0.006f, p)
    }
    // ora, în dreapta jos
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
    p.typeface = light; p.textSize = h * 0.075f; val tw = p.measureText(clock)
    val cr = RectF(w * 0.95f + dx - tw - h * 0.06f, h * 0.8f + dy, w * 0.95f + dx, h * 0.93f + dy)
    glass(c, cr, h * 0.022f)
    text(c, clock, cr.centerX(), cr.bottom - h * 0.035f, h * 0.075f, Palette.ink, light)
  }

  /**
   * Noaptea: fond negru și două casete cu margini gri închis, cu cifre mari și groase care se citesc din pat.
   * Stânga: glicemia, săgeata și schimbarea, colorate după zonă. Dreapta: ora mare și de când e valoarea,
   * roșu când datele sunt vechi. Culorile sunt puțin stinse, ca să nu lumineze camera; la hipo, roșu aprins.
   */
  private fun night(c: Canvas, g: Glance, now: Long) {
    val w = width.toFloat(); val h = height.toFloat()
    c.drawColor(0xFF000000.toInt())
    val (ox, oy) = dreamOffset(now, (w * 0.04f).toInt(), (h * 0.05f).toInt())   // se mișcă puțin, ca să nu lase urme
    val dx = ox - w * 0.02f; val dy = oy - h * 0.025f
    val stale = g.freshness == null || g.freshness == Freshness.Stale
    val zone = if (stale) null else g.zone
    val col = nightColor(if (stale) null else readings.lastOrNull()?.mgdl, s.look.lo, s.look.hi, s.look.veryHigh)   // culori vii: roșu, verde, galben, portocaliu închis
    val grey = 0xFF8A9099.toInt(); val dimGrey = 0xFF5E646C.toInt()
    val bold = Typeface.create("sans-serif", Typeface.BOLD)
    val top = h * 0.2f + dy; val bot = h * 0.8f + dy; val r = h * 0.035f
    val a = RectF(w * 0.06f + dx, top, w * 0.6f + dx, bot)
    val b = RectF(w * 0.63f + dx, top, w * 0.94f + dx, bot)
    for ((box, alarm) in listOf(a to (zone == Zone.Low), b to false)) {
      p.shader = null; p.style = Paint.Style.FILL; p.color = 0xFF07090C.toInt(); c.drawRoundRect(box, r, r, p)
      p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.005f
      p.color = if (box === a && !stale) (col and 0x00FFFFFF) or (if (alarm) 0xE6000000.toInt() else 0x59000000) else 0xFF262B32.toInt()   // marginea casetei în culoarea glicemiei
      c.drawRoundRect(box, r, r, p)
    }
    // glicemia, mare, cu săgeata alături
    val value = if (stale) "—" else g.value
    p.typeface = bold; p.textSize = h * 0.3f; val vw = p.measureText(value)
    p.textSize = h * 0.17f; val aw = if (stale || g.arrow.isEmpty()) 0f else p.measureText("  " + g.arrow)
    val left = a.centerX() - (vw + aw) / 2
    text(c, value, left, a.top + a.height() * 0.58f, h * 0.3f, col, bold, Paint.Align.LEFT)
    if (aw > 0) text(c, "  " + g.arrow, left + vw, a.top + a.height() * 0.53f, h * 0.17f, col, bold, Paint.Align.LEFT)
    val sub = if (stale) (if (g.freshness == null) resources.getString(R.string.bar_none) else resources.getString(R.string.bar_stale, g.ageMin))
              else listOf(g.delta, g.unit).filter { it.isNotEmpty() }.joinToString(" ")
    text(c, sub, a.centerX(), a.top + a.height() * 0.84f, h * 0.065f, if (stale) 0xFFB8323E.toInt() else grey, bold)
    // ora și vechimea
    text(c, SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), b.centerX(), b.top + b.height() * 0.5f, h * 0.15f, grey, bold)
    val age = if (g.freshness == null) "" else resources.getString(if (stale) R.string.bar_stale_soft else R.string.bar_age, g.ageMin)
    text(c, age, b.centerX(), b.top + b.height() * 0.78f, h * 0.06f, if (stale || g.freshness == Freshness.Aging) 0xFFB8323E.toInt() else dimGrey, bold)
  }
}
