// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core.scene

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Fundalurile screensaverului, desenate de noi pentru televizor. t: secunde, pentru mișcarea lină. */
enum class Scene { Christmas, Desert, Jungle, Mountain, Beach }

fun drawScene(s: Scene, d: Draw, t: Float) = when (s) {
  Scene.Christmas -> christmas(d, t)
  Scene.Desert -> desert(d, t)
  Scene.Jungle -> jungle(d, t)
  Scene.Mountain -> mountain(d, t)
  Scene.Beach -> beach(d, t)
}

private fun cs(vararg c: Long) = IntArray(c.size) { c[it].toInt() }
private fun st(vararg s: Float) = s

/** O creastă netedă prin puncte, umplută până jos. */
private fun ridge(d: Draw, pts: List<Pair<Float, Float>>, f: Fill) {
  val s = Shape().move(0f, d.h).line(pts.first().first, pts.first().second)
  for (i in 0 until pts.size - 1) {
    val (x0, y0) = pts[i]; val (x1, y1) = pts[i + 1]
    s.quad(x0, y0, (x0 + x1) / 2, (y0 + y1) / 2)
  }
  s.line(pts.last().first, pts.last().second).line(d.w, d.h).close()
  d.fill(s, f)
}

/** Înălțimea crestei la x, pe aceeași curbă ca ridge() (prin mijloacele punctelor). */
private fun ridgeY(pts: List<Pair<Float, Float>>, x: Float): Float {
  val mids = pts.zipWithNext { a, b -> ((a.first + b.first) / 2) to ((a.second + b.second) / 2) }
  val all = listOf(pts.first()) + mids + listOf(pts.last())
  for (i in 0 until all.size - 1) {
    val (x0, y0) = all[i]; val (x1, y1) = all[i + 1]
    if (x in x0..x1) return y0 + (y1 - y0) * ((x - x0) / (x1 - x0).coerceAtLeast(0.001f))
  }
  return all.last().second
}

private fun vignette(d: Draw, strength: Int) {
  d.rect(0f, 0f, d.w, d.h, Fill.Radial(d.w / 2, d.h * 0.5f, d.w * 0.72f, intArrayOf(argb(0, 0), argb(0, 0), argb(strength, 0)), st(0f, 0.55f, 1f)))
}

/** O cămilă cu călăreț, în silueta de la apus; x,y = locul picioarelor, s = mărimea, pas = cât a mers. */
private fun camel(d: Draw, x: Float, y: Float, s: Float, pas: Float, c: Int) {
  val bob = sin(pas) * s * 0.03f
  val body = Shape().move(x - s * 0.55f, y - s * 0.55f + bob)
    .cubic(x - s * 0.5f, y - s * 0.95f + bob, x - s * 0.05f, y - s * 1.05f + bob, x + s * 0.05f, y - s * 0.75f + bob)
    .cubic(x + s * 0.2f, y - s * 0.85f + bob, x + s * 0.45f, y - s * 0.75f + bob, x + s * 0.5f, y - s * 0.55f + bob)
    .line(x + s * 0.62f, y - s * 0.95f + bob).line(x + s * 0.8f, y - s * 1.0f + bob).line(x + s * 0.86f, y - s * 0.9f + bob)
    .line(x + s * 0.7f, y - s * 0.85f + bob).line(x + s * 0.58f, y - s * 0.45f + bob)
    .cubic(x + s * 0.3f, y - s * 0.35f + bob, x - s * 0.4f, y - s * 0.35f + bob, x - s * 0.55f, y - s * 0.55f + bob).close()
  d.fill(body, Fill.Solid(c))
  val leg = s * 0.07f
  val swing = sin(pas) * s * 0.08f
  d.line(x - s * 0.38f, y - s * 0.4f, x - s * 0.38f + swing, y, leg, c)
  d.line(x - s * 0.22f, y - s * 0.4f, x - s * 0.22f - swing, y, leg, c)
  d.line(x + s * 0.32f, y - s * 0.4f, x + s * 0.32f - swing, y, leg, c)
  d.line(x + s * 0.46f, y - s * 0.4f, x + s * 0.46f + swing, y, leg, c)
  d.line(x - s * 0.02f, y - s * 0.95f + bob, x - s * 0.06f, y - s * 1.3f + bob, s * 0.13f, c)   // călărețul
  d.circle(x - s * 0.06f, y - s * 1.38f + bob, s * 0.09f, Fill.Solid(c))
}

private fun desert(d: Draw, t: Float) {
  val w = d.w; val h = d.h; val u = h / 1080f
  // cerul de după apus: indigo sus, mov, apoi portocaliu la orizont
  d.rect(0f, 0f, w, h, Fill.Linear(0f, 0f, 0f, h * 0.7f, cs(0xFF0E0F2E, 0xFF2A1B52, 0xFF6E2E66, 0xFFC95A48, 0xFFF4A25E), st(0f, 0.3f, 0.55f, 0.8f, 1f)))
  // stelele, care clipesc încet; mai puține spre orizont
  val r = Seeded(7)
  repeat(170) {
    val x = r.next() * w; val y = r.next() * h * 0.45f; val size = (0.7f + r.next() * 1.8f) * u; val ph = r.next() * 2 * PI.toFloat()
    val fade = 1f - y / (h * 0.45f)
    d.circle(x, y, size, Fill.Solid(argb(((110 + 90 * sin(t * 0.7f + ph)) * fade).toInt(), 0xFFF2E6)))
  }
  // soarele jos, cu lumina lui caldă
  val sx = w * 0.68f; val sy = h * 0.62f
  d.circle(sx, sy, h * 0.6f, Fill.Radial(sx, sy, h * 0.6f, intArrayOf(argb(170, 0xFFC27A), argb(70, 0xFF8A5A), argb(0, 0xFF6A4A)), st(0f, 0.32f, 1f)))
  d.circle(sx, sy, h * 0.078f, Fill.Radial(sx - h * 0.02f, sy - h * 0.025f, h * 0.09f, cs(0xFFFFF7DF, 0xFFFFD98A, 0xFFFFB45A), st(0f, 0.6f, 1f)))
  // dunele din depărtare
  val far = listOf(0f to h * 0.66f, w * 0.12f to h * 0.63f, w * 0.3f to h * 0.67f, w * 0.5f to h * 0.62f, w * 0.7f to h * 0.66f, w * 0.88f to h * 0.61f, w to h * 0.64f)
  ridge(d, far, Fill.Linear(0f, h * 0.6f, 0f, h * 0.8f, cs(0xFF9C4B5C, 0xFF5C2A48), st(0f, 1f)))
  // caravana: patru cămile care trec încet pe creastă (un drum întreg cam la 10 minute)
  val walk = ((t + 200f) * w / 600f) % (w * 1.4f) - w * 0.2f
  for (i in 0 until 4) {
    val x = walk - i * h * 0.085f
    if (x < -h * 0.1f || x > w + h * 0.1f) continue
    val crest = ridgeY(far, x) + h * 0.004f
    camel(d, x, crest, h * 0.05f, t * 2.2f + i, 0xFF2A1220.toInt())
  }
  // dunele din mijloc, luminate dinspre soare
  ridge(d, listOf(0f to h * 0.78f, w * 0.2f to h * 0.72f, w * 0.38f to h * 0.69f, w * 0.55f to h * 0.73f, w * 0.75f to h * 0.7f, w to h * 0.76f),
    Fill.Linear(w * 0.75f, h * 0.68f, w * 0.3f, h * 0.95f, cs(0xFFE08A4E, 0xFFA04C3A, 0xFF5A2630), st(0f, 0.45f, 1f)))
  // dunele din față, în umbră, cu dâre fine de vânt
  ridge(d, listOf(0f to h * 0.88f, w * 0.25f to h * 0.83f, w * 0.5f to h * 0.87f, w * 0.78f to h * 0.82f, w to h * 0.86f),
    Fill.Linear(0f, h * 0.8f, 0f, h, cs(0xFF4E2130, 0xFF1C0C16), st(0f, 1f)))
  for (k in 0 until 6) {   // dâre de vânt: semilune subțiri, curbate ca nisipul
    val x0 = w * (0.04f + 0.13f * k); val x1 = x0 + w * (0.22f + 0.03f * (k % 3)); val y = h * (0.905f + (k % 3) * 0.026f)
    d.fill(Shape().move(x0, y).quad((x0 + x1) / 2, y - h * 0.022f, x1, y).quad((x0 + x1) / 2, y - h * 0.014f, x0, y).close(), Fill.Solid(argb(46, 0xFFC08A)))
  }
  // nisipul purtat de vânt, de la stânga la dreapta
  val g = Seeded(11)
  repeat(90) {
    val x0 = g.next() * w; val y = h * (0.78f + g.next() * 0.2f); val speed = (25 + g.next() * 45) * u
    val x = (x0 + t * speed) % w
    d.circle(x, y, (0.8f + g.next() * 1.4f) * u, Fill.Solid(argb(90, 0xFFD2A0)))
  }
  vignette(d, 150)
}

private fun stars(d: Draw, t: Float, n: Int, top: Float, seed: Long, rgb: Int = 0xF2F4FF) {
  val r = Seeded(seed); val u = d.h / 1080f
  repeat(n) {
    val x = r.next() * d.w; val y = r.next() * d.h * top; val size = (0.7f + r.next() * 1.7f) * u; val ph = r.next() * 2 * PI.toFloat()
    d.circle(x, y, size, Fill.Solid(argb(((110 + 90 * sin(t * 0.7f + ph)) * (1f - y / (d.h * top))).toInt(), rgb)))
  }
}

/** Un brad: trei etaje de ramuri, cu zăpadă pe margini; lights: luminițe care clipesc. */
private fun pine(d: Draw, x: Float, base: Float, hgt: Float, c: Int, snow: Int, t: Float, lights: Boolean, seed: Long) {
  val wd = hgt * 0.42f
  for (k in 0 until 3) {
    val top = base - hgt * (0.38f + 0.31f * k); val bot = base - hgt * (0.08f + 0.3f * k); val half = wd * (1f - 0.27f * k)
    d.fill(Shape().move(x, top).line(x + half, bot).quad(x, bot - hgt * 0.05f, x - half, bot).close(), Fill.Solid(c))
    d.fill(Shape().move(x - half, bot).quad(x, bot - hgt * 0.05f, x + half, bot).quad(x, bot - hgt * 0.085f, x - half, bot).close(), Fill.Solid(snow))
  }
  d.rect(x - wd * 0.06f, base - hgt * 0.09f, wd * 0.12f, hgt * 0.09f, Fill.Solid(c))
  if (!lights) return
  val r = Seeded(seed)
  val colors = intArrayOf(0xFFD36A, 0xFF6B78, 0x6AE0FF, 0x9CFF8A)
  repeat(16) {
    val f = r.next(); val y = base - hgt * (0.12f + 0.78f * f); val half = wd * (1f - f) * 0.85f
    val x0 = x + (r.next() * 2 - 1) * half; val ph = r.next() * 6.3f; val c0 = colors[it % 4]
    val a = (150 + 105 * sin(t * 1.6f + ph)).toInt()
    d.circle(x0, y, hgt * 0.05f, Fill.Radial(x0, y, hgt * 0.05f, intArrayOf(argb(a / 2, c0), argb(0, c0)), floatArrayOf(0f, 1f)))
    d.circle(x0, y, hgt * 0.012f, Fill.Solid(argb(a, c0)))
  }
}

private fun christmas(d: Draw, t: Float) {
  val w = d.w; val h = d.h; val u = h / 1080f
  d.rect(0f, 0f, w, h, Fill.Linear(0f, 0f, 0f, h * 0.72f, cs(0xFF050B22, 0xFF0C1E46, 0xFF1A3F6E, 0xFF3C6C8E), st(0f, 0.4f, 0.75f, 1f)))
  // aurora: o perdea verde-albastră care se leagănă încet
  for (k in 0 until 3) {
    val y0 = h * (0.16f + 0.06f * k); val sway = sin(t * 0.12f + k) * h * 0.03f
    d.fill(Shape().move(0f, y0 + sway).cubic(w * 0.3f, y0 - h * 0.12f, w * 0.6f, y0 + h * 0.1f + sway, w, y0 - h * 0.04f)
      .line(w, y0 + h * 0.12f).cubic(w * 0.6f, y0 + h * 0.22f - sway, w * 0.3f, y0 + h * 0.02f, 0f, y0 + h * 0.14f + sway).close(),
      Fill.Linear(0f, y0 - h * 0.1f, 0f, y0 + h * 0.2f, intArrayOf(argb(0, 0x4CE3A8), argb(46 - 10 * k, 0x4CE3C8), argb(0, 0x3A8CFF)), st(0f, 0.5f, 1f)))
  }
  stars(d, t, 160, 0.5f, 3)
  d.circle(w * 0.82f, h * 0.17f, h * 0.2f, Fill.Radial(w * 0.82f, h * 0.17f, h * 0.2f, intArrayOf(argb(70, 0xDDE8FF), argb(0, 0xDDE8FF)), st(0f, 1f)))
  d.circle(w * 0.82f, h * 0.17f, h * 0.048f, Fill.Solid(0xFFF2F5FF.toInt()))
  d.circle(w * 0.836f, h * 0.16f, h * 0.043f, Fill.Solid(argb(255, 0x081634)))   // luna, ca o seceră
  // dealurile cu zăpadă
  val far = listOf(0f to h * 0.66f, w * 0.25f to h * 0.6f, w * 0.5f to h * 0.65f, w * 0.75f to h * 0.58f, w to h * 0.63f)
  ridge(d, far, Fill.Linear(0f, h * 0.58f, 0f, h * 0.8f, cs(0xFF8FB0D0, 0xFF4C6E96), st(0f, 1f)))
  for (i in 0 until 14) pine(d, w * (0.03f + i * 0.075f), ridgeY(far, w * (0.03f + i * 0.075f)) + h * 0.02f, h * (0.08f + 0.03f * (i % 3)), 0xFF1E3A52.toInt(), argb(150, 0xCFE2F2), t, false, 0)
  val mid = listOf(0f to h * 0.78f, w * 0.3f to h * 0.72f, w * 0.6f to h * 0.79f, w to h * 0.73f)
  ridge(d, mid, Fill.Linear(0f, h * 0.7f, 0f, h, cs(0xFFE6F0FA, 0xFFA6BED8), st(0f, 1f)))
  // căsuța cu geamul cald și fumul din horn
  val cx = w * 0.62f; val cy = ridgeY(mid, cx) + h * 0.01f; val cw = h * 0.16f; val ch = h * 0.1f
  d.circle(cx, cy - ch * 0.4f, h * 0.22f, Fill.Radial(cx, cy - ch * 0.4f, h * 0.22f, intArrayOf(argb(70, 0xFFB45A), argb(0, 0xFFB45A)), st(0f, 1f)))
  d.rect(cx - cw / 2, cy - ch, cw, ch, Fill.Solid(0xFF3A2430.toInt()))
  d.fill(Shape().move(cx - cw * 0.62f, cy - ch).line(cx, cy - ch * 1.75f).line(cx + cw * 0.62f, cy - ch).close(), Fill.Solid(0xFF2A1A24.toInt()))
  d.fill(Shape().move(cx - cw * 0.66f, cy - ch * 0.98f).line(cx, cy - ch * 1.8f).line(cx + cw * 0.66f, cy - ch * 0.98f).line(cx + cw * 0.5f, cy - ch * 1.06f).line(cx, cy - ch * 1.62f).line(cx - cw * 0.5f, cy - ch * 1.06f).close(), Fill.Solid(0xFFF2F7FF.toInt()))
  for (k in 0 until 2) {
    val wx = cx - cw * 0.3f + k * cw * 0.4f
    d.rect(wx, cy - ch * 0.7f, cw * 0.2f, ch * 0.32f, Fill.Linear(0f, cy - ch * 0.7f, 0f, cy - ch * 0.38f, cs(0xFFFFE3A0, 0xFFFFA54A), st(0f, 1f)))
  }
  d.rect(cx + cw * 0.22f, cy - ch * 1.65f, cw * 0.1f, ch * 0.4f, Fill.Solid(0xFF2A1A24.toInt()))
  for (k in 0 until 6) {
    val p = ((t * 0.08f + k / 6f) % 1f)
    d.circle(cx + cw * 0.27f + sin(p * 6f + k) * h * 0.02f + p * h * 0.06f, cy - ch * 1.7f - p * h * 0.16f, h * (0.012f + 0.02f * p), Fill.Solid(argb((90 * (1 - p)).toInt(), 0xD8E2EE)))
  }
  // brazii din față, cu luminițe
  val near = listOf(0f to h * 0.9f, w * 0.35f to h * 0.86f, w * 0.7f to h * 0.92f, w to h * 0.87f)
  pine(d, w * 0.14f, ridgeY(near, w * 0.14f) + h * 0.03f, h * 0.36f, 0xFF173126.toInt(), argb(220, 0xEAF3FF), t, true, 5)
  pine(d, w * 0.86f, ridgeY(near, w * 0.86f) + h * 0.03f, h * 0.3f, 0xFF173126.toInt(), argb(220, 0xEAF3FF), t, true, 9)
  ridge(d, near, Fill.Linear(0f, h * 0.85f, 0f, h, cs(0xFFF4F8FF, 0xFFBFD2E6), st(0f, 1f)))
  // ninsoarea
  val r = Seeded(21)
  repeat(220) {
    val x0 = r.next() * w; val y0 = r.next() * h; val sp = (20 + r.next() * 40) * u; val sz = (1f + r.next() * 2.6f) * u
    val y = (y0 + t * sp) % h; val x = (x0 + sin(t * 0.5f + y0) * 12 * u + w) % w
    d.circle(x, y, sz, Fill.Solid(argb((120 + 120 * (sz / (3.6f * u))).toInt().coerceAtMost(235), 0xFFFFFF)))
  }
  vignette(d, 120)
}

/** O frunză mare de junglă, din vârf spre tulpină. */
private fun leaf(d: Draw, x: Float, y: Float, len: Float, ang: Float, c: Int) {
  val dx = cos(ang) * len; val dy = sin(ang) * len; val nx = -dy * 0.32f; val ny = dx * 0.32f
  d.fill(Shape().move(x, y).quad(x + dx * 0.5f + nx, y + dy * 0.5f + ny, x + dx, y + dy).quad(x + dx * 0.5f - nx, y + dy * 0.5f - ny, x, y).close(), Fill.Solid(c))
  d.line(x, y, x + dx * 0.95f, y + dy * 0.95f, len * 0.012f, argb(60, 0x9CE0A0))
}

private fun jungle(d: Draw, t: Float) {
  val w = d.w; val h = d.h; val u = h / 1080f
  d.rect(0f, 0f, w, h, Fill.Linear(0f, 0f, 0f, h, cs(0xFF1E5A48, 0xFF124436, 0xFF0A2C22, 0xFF041612), st(0f, 0.35f, 0.7f, 1f)))
  // lumina de sus, printre frunze, care se mișcă încet
  d.circle(w * 0.55f, -h * 0.1f, h * 0.9f, Fill.Radial(w * 0.55f, -h * 0.1f, h * 0.9f, intArrayOf(argb(90, 0xD8F7B0), argb(0, 0xD8F7B0)), st(0f, 1f)))
  for (k in 0 until 4) {
    val x = w * (0.3f + 0.13f * k) + sin(t * 0.05f + k) * w * 0.015f
    d.fill(Shape().move(x, 0f).line(x + w * 0.025f, 0f).line(x + w * 0.12f, h * 0.85f).line(x + w * 0.02f, h * 0.85f).close(),
      Fill.Linear(0f, 0f, 0f, h * 0.85f, intArrayOf(argb(34, 0xF0FFC8), argb(0, 0xF0FFC8)), st(0f, 1f)))
  }
  // stânca și cascada care cade în lac
  val fx = w * 0.53f; val fw = w * 0.06f; val top = h * 0.3f; val pool = h * 0.74f
  d.fill(Shape().move(w * 0.36f, h).line(w * 0.38f, h * 0.5f).cubic(w * 0.4f, h * 0.32f, w * 0.47f, h * 0.27f, fx, top)
    .line(fx + fw, top).cubic(fx + fw + w * 0.06f, h * 0.26f, w * 0.7f, h * 0.36f, w * 0.71f, h * 0.55f).line(w * 0.74f, h).close(),
    Fill.Linear(0f, h * 0.25f, 0f, h, cs(0xFF2C4A40, 0xFF12241E), st(0f, 1f)))
  d.fill(Shape().move(fx - fw * 0.1f, top).quad(fx + fw * 0.5f, top - h * 0.02f, fx + fw * 1.1f, top).line(fx + fw * 1.25f, pool).line(fx - fw * 0.25f, pool).close(),
    Fill.Linear(0f, top, 0f, pool, intArrayOf(argb(230, 0xDDF8F2), argb(170, 0xA8E8E0)), st(0f, 1f)))
  val r = Seeded(4)
  repeat(34) {
    val f = r.next(); val x = fx + (f * 1.3f - 0.15f) * fw; val len = h * (0.03f + r.next() * 0.07f)
    val y = top + ((r.next() * (pool - top) + t * 160 * u) % (pool - top))
    d.line(x, y, x + (f - 0.5f) * fw * 0.1f, (y + len).coerceAtMost(pool), 2.4f * u, argb(170, 0xFFFFFF))
  }
  d.fill(Shape().move(w * 0.38f, pool).quad(w * 0.55f, pool - h * 0.03f, w * 0.72f, pool).quad(w * 0.55f, pool + h * 0.07f, w * 0.38f, pool).close(),
    Fill.Linear(0f, pool - h * 0.02f, 0f, pool + h * 0.05f, cs(0xFF7ACFC0, 0xFF1E5A50), st(0f, 1f)))
  d.circle(fx + fw / 2, pool, h * 0.12f, Fill.Radial(fx + fw / 2, pool, h * 0.12f, intArrayOf(argb(150, 0xF0FFFA), argb(0, 0xF0FFFA)), st(0f, 1f)))
  // trunchiuri înalte, cu liane
  for (k in 0 until 6) {
    val x = if (k < 3) w * (0.05f + 0.1f * k) else w * (0.78f + 0.08f * (k - 3)); val tw = w * (0.022f + 0.008f * (k % 2))
    d.fill(Shape().move(x - tw, h).quad(x - tw * 0.6f, h * 0.5f, x - tw * 0.5f, 0f).line(x + tw * 0.5f, 0f).quad(x + tw * 0.6f, h * 0.5f, x + tw, h).close(), Fill.Solid(argb(255, 0x0B2A20)))
    val vx = x + tw * 0.4f; val sway = sin(t * 0.3f + k) * h * 0.01f
    d.fill(Shape().move(vx, 0f).quad(vx + h * 0.08f + sway, h * 0.25f, vx + h * 0.02f, h * 0.45f).line(vx + h * 0.026f, h * 0.45f).quad(vx + h * 0.086f + sway, h * 0.25f, vx + h * 0.006f, 0f).close(), Fill.Solid(argb(255, 0x123A2A)))
  }
  d.rect(0f, h * 0.6f, w, h * 0.2f, Fill.Linear(0f, h * 0.6f, 0f, h * 0.8f, intArrayOf(argb(0, 0xA8E0C8), argb(45, 0xA8E0C8), argb(0, 0xA8E0C8)), st(0f, 0.5f, 1f)))
  ridge(d, listOf(0f to h * 0.84f, w * 0.3f to h * 0.8f, w * 0.6f to h * 0.86f, w to h * 0.81f), Fill.Linear(0f, h * 0.8f, 0f, h, cs(0xFF0C3A2A, 0xFF03140E), st(0f, 1f)))
  // frunzele mari din față, care se leagănă puțin
  val sw = sin(t * 0.4f) * 0.03f
  leaf(d, 0f, h * 0.12f, h * 0.5f, 0.35f + sw, 0xFF06261C.toInt()); leaf(d, 0f, h * 0.58f, h * 0.45f, -0.2f + sw, 0xFF072E21.toInt())
  leaf(d, 0f, h * 0.98f, h * 0.55f, -0.65f + sw, 0xFF05201A.toInt()); leaf(d, w, h * 0.16f, h * 0.5f, PI.toFloat() - 0.4f - sw, 0xFF06261C.toInt())
  leaf(d, w, h * 0.66f, h * 0.48f, PI.toFloat() + 0.2f - sw, 0xFF072E21.toInt()); leaf(d, w, h, h * 0.55f, PI.toFloat() + 0.7f - sw, 0xFF05201A.toInt())
  // licuricii
  val g = Seeded(17)
  repeat(42) {
    val x0 = g.next() * w; val y0 = h * (0.35f + g.next() * 0.6f); val ph = g.next() * 6.3f
    val x = x0 + sin(t * 0.3f + ph) * 60 * u; val y = y0 + cos(t * 0.23f + ph * 1.3f) * 40 * u
    val a = (0.5f + 0.5f * sin(t * 1.3f + ph)).coerceAtLeast(0f)
    d.circle(x, y, 14 * u, Fill.Radial(x, y, 14 * u, intArrayOf(argb((140 * a).toInt(), 0xE8FF6A), argb(0, 0xE8FF6A)), st(0f, 1f)))
    d.circle(x, y, 2.2f * u, Fill.Solid(argb((240 * a).toInt(), 0xFAFFC8)))
  }
  vignette(d, 140)
}

private fun mountainRange(d: Draw, pts: List<Pair<Float, Float>>, f: Fill, snow: Int?) {
  val s = Shape().move(0f, d.h)
  for ((x, y) in pts) s.line(x, y)
  s.line(d.w, d.h).close()
  d.fill(s, f)
  if (snow == null) return
  for (i in 1 until pts.size - 1) {
    val (x, y) = pts[i]; val (xl, yl) = pts[i - 1]; val (xr, yr) = pts[i + 1]
    if (y > yl || y > yr) continue   // numai vârfurile
    val k = 0.22f
    d.fill(Shape().move(x, y).line(x + (xr - x) * k, y + (yr - y) * k).line(x + (xr - x) * k * 0.55f, y + (yr - y) * k * 1.25f)
      .line(x, y + (yr - y) * k * 0.8f).line(x + (xl - x) * k * 0.6f, y + (yl - y) * k * 1.2f).line(x + (xl - x) * k, y + (yl - y) * k).close(), Fill.Solid(snow))
  }
}

private fun mountain(d: Draw, t: Float) {
  val w = d.w; val h = d.h; val u = h / 1080f
  d.rect(0f, 0f, w, h * 0.62f, Fill.Linear(0f, 0f, 0f, h * 0.62f, cs(0xFF16264E, 0xFF3A4C86, 0xFFB57A9A, 0xFFF2B98A), st(0f, 0.4f, 0.78f, 1f)))
  stars(d, t, 70, 0.3f, 8)
  val sx = w * 0.42f; val sy = h * 0.5f
  d.circle(sx, sy, h * 0.5f, Fill.Radial(sx, sy, h * 0.5f, intArrayOf(argb(140, 0xFFD8A0), argb(0, 0xFFB88A)), st(0f, 1f)))
  d.circle(sx, sy, h * 0.05f, Fill.Solid(0xFFFFF0D0.toInt()))
  // norii care trec
  for (k in 0 until 4) {
    val cx = ((w * (0.1f + 0.3f * k) + t * (8 + 3 * k) * u) % (w * 1.3f)) - w * 0.15f; val cy = h * (0.18f + 0.07f * k)
    val cw = h * (0.22f + 0.04f * k); val chh = h * 0.035f
    d.fill(Shape().move(cx, cy + chh).cubic(cx - cw * 0.1f, cy, cx + cw * 0.15f, cy - chh * 1.2f, cx + cw * 0.35f, cy - chh * 0.4f)
      .cubic(cx + cw * 0.45f, cy - chh * 1.9f, cx + cw * 0.75f, cy - chh * 1.4f, cx + cw * 0.78f, cy - chh * 0.3f)
      .cubic(cx + cw * 0.95f, cy - chh * 0.6f, cx + cw * 1.05f, cy + chh * 0.6f, cx + cw, cy + chh).close(),
      Fill.Linear(0f, cy - chh * 2, 0f, cy + chh, intArrayOf(argb(110, 0xFFE8E0), argb(55, 0xE0B8C8)), st(0f, 1f)))
  }
  val far = listOf(0f to h * 0.5f, w * 0.12f to h * 0.32f, w * 0.24f to h * 0.45f, w * 0.38f to h * 0.27f, w * 0.52f to h * 0.44f, w * 0.66f to h * 0.3f, w * 0.8f to h * 0.42f, w * 0.92f to h * 0.33f, w to h * 0.42f)
  mountainRange(d, far, Fill.Linear(0f, h * 0.27f, 0f, h * 0.62f, cs(0xFF6E6A9C, 0xFF3C3C6C), st(0f, 1f)), argb(230, 0xF4ECF4))
  val near = listOf(0f to h * 0.56f, w * 0.18f to h * 0.42f, w * 0.34f to h * 0.55f, w * 0.58f to h * 0.4f, w * 0.78f to h * 0.54f, w to h * 0.45f)
  mountainRange(d, near, Fill.Linear(0f, h * 0.4f, 0f, h * 0.62f, cs(0xFF3A3E66, 0xFF202442), st(0f, 1f)), argb(240, 0xFFF4F0))
  // lacul, care oglindește cerul și sclipește
  d.rect(0f, h * 0.62f, w, h * 0.38f, Fill.Linear(0f, h * 0.62f, 0f, h, cs(0xFFCF9A8E, 0xFF5A5C8A, 0xFF1A2244), st(0f, 0.4f, 1f)))
  val r = Seeded(13)
  repeat(60) {
    val y = h * (0.63f + r.next() * 0.3f); val x = r.next() * w; val ln = (30 + r.next() * 120) * u * (1f - abs(x - sx) / w)
    val a = (60 + 50 * sin(t * 1.1f + it)).toInt()
    d.line(x - ln / 2, y, x + ln / 2, y, 2f * u, argb(a, 0xFFE8C8))
  }
  // pădurea de pe mal
  for (i in 0 until 40) {
    val x = w * i / 39f; val th = h * (0.06f + 0.035f * ((i * 7) % 5) / 4f)
    d.fill(Shape().move(x, h * 0.64f - th).line(x + th * 0.3f, h * 0.645f).line(x - th * 0.3f, h * 0.645f).close(), Fill.Solid(0xFF101830.toInt()))
  }
  d.rect(0f, h * 0.636f, w, h * 0.012f, Fill.Solid(0xFF101830.toInt()))
  // păsările
  for (k in 0 until 3) {
    val bx = ((t * 18 * u + w * 0.2f + k * h * 0.05f) % (w * 1.2f)) - w * 0.1f; val by = h * (0.24f + 0.02f * k); val fl = sin(t * 4f + k) * h * 0.006f
    d.line(bx - h * 0.012f, by - fl, bx, by, 2f * u, argb(200, 0x1A1A30)); d.line(bx, by, bx + h * 0.012f, by - fl, 2f * u, argb(200, 0x1A1A30))
  }
  vignette(d, 130)
}

/** Un palmier: trunchi curbat și frunze, în contra-luminã. */
private fun palm(d: Draw, x: Float, base: Float, hgt: Float, lean: Float, t: Float, c: Int) {
  val tx = x + lean * hgt; val ty = base - hgt
  d.fill(Shape().move(x - hgt * 0.025f, base).quad(x + lean * hgt * 0.2f, base - hgt * 0.5f, tx - hgt * 0.012f, ty).line(tx + hgt * 0.012f, ty)
    .quad(x + lean * hgt * 0.2f + hgt * 0.03f, base - hgt * 0.5f, x + hgt * 0.025f, base).close(), Fill.Solid(c))
  val sw = sin(t * 0.6f) * 0.05f
  for (k in 0 until 7) {
    val ang = -PI.toFloat() * (0.05f + k * 0.15f) + sw; val len = hgt * 0.42f
    val ex = tx + cos(ang) * len; val ey = ty + sin(ang) * len * 0.5f + len * 0.35f * abs(cos(ang))
    d.fill(Shape().move(tx, ty).quad((tx + ex) / 2, ty + sin(ang) * len * 0.45f - hgt * 0.06f, ex, ey).quad((tx + ex) / 2, ty + sin(ang) * len * 0.45f, tx, ty + hgt * 0.02f).close(), Fill.Solid(c))
  }
}

private fun beach(d: Draw, t: Float) {
  val w = d.w; val h = d.h; val u = h / 1080f; val hz = h * 0.58f
  d.rect(0f, 0f, w, hz, Fill.Linear(0f, 0f, 0f, hz, cs(0xFF2A1F5A, 0xFF7A3A7E, 0xFFE0607A, 0xFFFFA46A, 0xFFFFD08A), st(0f, 0.35f, 0.65f, 0.88f, 1f)))
  stars(d, t, 50, 0.25f, 5)
  val sx = w * 0.5f
  d.circle(sx, hz, h * 0.55f, Fill.Radial(sx, hz, h * 0.55f, intArrayOf(argb(150, 0xFFD890), argb(0, 0xFFA060)), st(0f, 1f)))
  d.circle(sx, hz, h * 0.085f, Fill.Radial(sx, hz - h * 0.02f, h * 0.09f, cs(0xFFFFF6DA, 0xFFFFC46A), st(0f, 1f)))
  // marea, cu drumul de lumină al soarelui
  d.rect(0f, hz - h * 0.01f, w, h * 0.33f, Fill.Linear(0f, hz, 0f, h * 0.84f, cs(0xFFB0587A, 0xFF4A3A78, 0xFF1E2450), st(0f, 0.4f, 1f)))
  val r = Seeded(9)
  repeat(90) {
    val y = hz + r.next() * h * 0.25f; val spread = (y - hz) / (h * 0.25f); val x = sx + (r.next() * 2 - 1) * (h * 0.06f + spread * w * 0.16f)
    val ln = (20 + r.next() * 70) * u; val a = (90 + 90 * sin(t * 1.4f + it * 1.7f)).toInt().coerceAtLeast(0)
    d.line(x - ln / 2, y, x + ln / 2, y, 2.4f * u, argb(a, 0xFFE2A0))
  }
  // nisipul și valurile care vin și se retrag
  d.fill(Shape().move(0f, h * 0.84f).quad(w * 0.5f, h * 0.8f, w, h * 0.85f).line(w, h).line(0f, h).close(), Fill.Linear(0f, h * 0.8f, 0f, h, cs(0xFF7A4A5A, 0xFF3A2030), st(0f, 1f)))
  for (k in 0 until 3) {
    val p = (t * 0.07f + k / 3f) % 1f; val y = h * 0.82f + p * h * 0.06f; val a = (170 * sin(p * PI.toFloat())).toInt()
    d.fill(Shape().move(0f, y).quad(w * 0.3f, y - h * 0.012f, w * 0.55f, y + h * 0.004f).quad(w * 0.8f, y + h * 0.016f, w, y - h * 0.006f)
      .line(w, y + h * 0.006f).quad(w * 0.8f, y + h * 0.024f, w * 0.55f, y + h * 0.012f).quad(w * 0.3f, y - h * 0.004f, 0f, y + h * 0.008f).close(), Fill.Solid(argb(a, 0xFFE8E0)))
  }
  palm(d, w * 0.08f, h * 1.02f, h * 0.78f, 0.22f, t, 0xFF1A0E1C.toInt())
  palm(d, w * 0.2f, h * 1.02f, h * 0.55f, 0.32f, t + 1f, 0xFF1A0E1C.toInt())
  palm(d, w * 0.93f, h * 1.02f, h * 0.68f, -0.25f, t + 2f, 0xFF1A0E1C.toInt())
  for (k in 0 until 4) {   // pescărușii
    val bx = ((t * 22 * u + w * 0.3f + k * h * 0.06f) % (w * 1.2f)) - w * 0.1f; val by = h * (0.3f + 0.025f * (k % 2)); val fl = sin(t * 4.5f + k) * h * 0.007f
    d.line(bx - h * 0.013f, by - fl, bx, by, 2.2f * u, argb(210, 0x2A1430)); d.line(bx, by, bx + h * 0.013f, by - fl, 2.2f * u, argb(210, 0x2A1430))
  }
  vignette(d, 120)
}
