// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import io.github.mihaianon00.glycoglass.tv.core.scene.Draw
import io.github.mihaianon00.glycoglass.tv.core.scene.Fill
import io.github.mihaianon00.glycoglass.tv.core.scene.Shape

/** Pânza de pe televizor: fundalurile din core/scene desenate pe Canvas-ul Android. */
class CanvasDraw(private val c: Canvas, override val w: Float, override val h: Float) : Draw {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG)
  private val path = Path()

  private fun use(f: Fill): Paint {
    p.style = Paint.Style.FILL
    when (f) {
      is Fill.Solid -> { p.shader = null; p.color = f.c }
      is Fill.Linear -> { p.shader = LinearGradient(f.x0, f.y0, f.x1, f.y1, f.colors, f.stops, Shader.TileMode.CLAMP); p.color = -1 }
      is Fill.Radial -> { p.shader = RadialGradient(f.cx, f.cy, f.r.coerceAtLeast(0.01f), f.colors, f.stops, Shader.TileMode.CLAMP); p.color = -1 }
    }
    return p
  }

  override fun fill(s: Shape, f: Fill) {
    path.reset()
    s.walk({ x, y -> path.moveTo(x, y) }, { x, y -> path.lineTo(x, y) }, { cx, cy, x, y -> path.quadTo(cx, cy, x, y) },
      { a, b, cc, d, x, y -> path.cubicTo(a, b, cc, d, x, y) }, { path.close() })
    c.drawPath(path, use(f))
  }

  override fun rect(x: Float, y: Float, w: Float, h: Float, f: Fill) { c.drawRect(x, y, x + w, y + h, use(f)) }
  override fun circle(cx: Float, cy: Float, r: Float, f: Fill) { c.drawCircle(cx, cy, r, use(f)) }
  override fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int) {
    p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = width; p.strokeCap = Paint.Cap.ROUND; p.color = color
    c.drawLine(x0, y0, x1, y1, p)
  }
}
