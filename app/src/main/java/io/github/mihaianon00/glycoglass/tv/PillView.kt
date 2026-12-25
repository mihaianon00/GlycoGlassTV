// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.KeyEvent
import android.view.View
import io.github.mihaianon00.glycoglass.tv.core.stopsAlarm

/** Fereastra mică de sus. Primește telecomanda numai cât sună alarma; orice buton (în afară de volum) o liniștește. */
@SuppressLint("ViewConstructor")
class PillView(c: Context, private val painter: GlassPainter, private val onOk: () -> Unit) : View(c) {
  var state: BarState? = null
    set(v) {
      val old = field?.let { painter.measure(it) }
      field = v
      if (v != null && painter.measure(v) != old) requestLayout()
      invalidate()
    }

  override fun onMeasure(widthSpec: Int, heightSpec: Int) {
    val s = state
    if (s == null) setMeasuredDimension(1, 1) else painter.measure(s).let { (w, h) -> setMeasuredDimension(w, h) }
  }

  override fun onDraw(c: Canvas) { state?.let { painter.drawBar(c, it) } }

  override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
    if (stopsAlarm(keyCode)) { onOk(); return true }  // orice buton, în afară de volum
    return super.onKeyDown(keyCode, event)
  }
}
