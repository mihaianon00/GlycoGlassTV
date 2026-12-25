// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService

/**
 * GlycoGlass ca screensaver. Citirile și sunetul de hipo rămân la PillService, pe care îl pornește dacă nu merge,
 * ca să nu sune de două ori. Orice buton de pe telecomandă îl închide, ca la orice screensaver.
 */
class GlassDream : DreamService() {
  private val main = Handler(Looper.getMainLooper())
  private var view: DreamView? = null
  private var unlisten: (() -> Unit)? = null
  private val tick = object : Runnable { override fun run() { redraw(); main.postDelayed(this, 60_000) } }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    isInteractive = false
    isFullscreen = true
    isScreenBright = true
    view = DreamView(this).also { setContentView(it) }
    // televizorul rămâne pornit cu screensaverul până îl stinge omul din telecomandă
    if (Prefs.load(this).keepOn) window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  override fun onDreamingStarted() {
    super.onDreamingStarted()
    PillService.start(this)
    view?.refresh()
    isScreenBright = view?.isNight() != true   // noaptea, ecranul mai stins
    unlisten = Store.listen { redraw() }
    main.post(tick)
  }

  override fun onDreamingStopped() {
    main.removeCallbacks(tick)
    unlisten?.invoke(); unlisten = null
    super.onDreamingStopped()
  }

  private fun redraw() { view?.refresh() }
}
