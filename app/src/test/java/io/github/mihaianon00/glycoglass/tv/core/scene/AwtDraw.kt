// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core.scene

import java.awt.BasicStroke
import java.awt.Color
import java.awt.LinearGradientPaint
import java.awt.MultipleGradientPaint
import java.awt.Paint
import java.awt.RadialGradientPaint
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.geom.Point2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage

/** Pânza de pe laptop (Java2D): aceleași fundaluri ca pe televizor, pentru probe și pentru pozele de aprobat. */
class AwtDraw(width: Int, height: Int) : Draw {
  val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
  private val g = image.createGraphics().apply {
    setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
    setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY)
  }
  override val w = width.toFloat()
  override val h = height.toFloat()

  private fun paint(f: Fill): Paint = when (f) {
    is Fill.Solid -> Color(f.c, true)
    is Fill.Linear -> if (f.x0 == f.x1 && f.y0 == f.y1) Color(f.colors.last(), true) else
      LinearGradientPaint(Point2D.Float(f.x0, f.y0), Point2D.Float(f.x1, f.y1), f.stops, f.colors.map { Color(it, true) }.toTypedArray(), MultipleGradientPaint.CycleMethod.NO_CYCLE)
    is Fill.Radial -> RadialGradientPaint(Point2D.Float(f.cx, f.cy), f.r.coerceAtLeast(0.01f), f.stops, f.colors.map { Color(it, true) }.toTypedArray())
  }

  override fun fill(s: Shape, f: Fill) {
    val p = Path2D.Float()
    s.walk({ x, y -> p.moveTo(x, y) }, { x, y -> p.lineTo(x, y) }, { cx, cy, x, y -> p.quadTo(cx, cy, x, y) },
      { a, b, c, d, x, y -> p.curveTo(a, b, c, d, x, y) }, { p.closePath() })
    g.paint = paint(f); g.fill(p)
  }

  override fun rect(x: Float, y: Float, w: Float, h: Float, f: Fill) { g.paint = paint(f); g.fill(Rectangle2D.Float(x, y, w, h)) }
  override fun circle(cx: Float, cy: Float, r: Float, f: Fill) { g.paint = paint(f); g.fill(Ellipse2D.Float(cx - r, cy - r, 2 * r, 2 * r)) }
  override fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int) {
    g.paint = Color(color, true); g.stroke = BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(Line2D.Float(x0, y0, x1, y1))
  }
}
