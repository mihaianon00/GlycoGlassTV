// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent

/** „Vezi screensaverul”: același desen ca screensaverul, pe tot ecranul; orice buton îl închide. */
class DreamPreviewActivity : Activity() {
  private val main = Handler(Looper.getMainLooper())
  private lateinit var view: DreamView
  private var unlisten: (() -> Unit)? = null
  private val tick = object : Runnable { override fun run() { view.refresh(); main.postDelayed(this, 60_000) } }

  override fun onCreate(saved: Bundle?) {
    super.onCreate(saved)
    view = DreamView(this).also {
      if (intent.getBooleanExtra("night", false)) it.forceNight = true
      it.forceScene = io.github.mihaianon00.glycoglass.tv.core.scene.Scene.entries.firstOrNull { s -> s.name == intent.getStringExtra("scene") }
    }
    if (resources.getBoolean(R.bool.demo) && intent.hasExtra("mg")) { Store.demoMg = intent.getIntExtra("mg", 104); PillService.start(this) }
    setContentView(view)
    PillService.start(this)
    // pornit de om: televizorul rămâne în screensaver doar dacă așa a ales; altfel se stinge după timpul lui obișnuit
    if (Prefs.load(this).keepOn) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  override fun onResume() { super.onResume(); Store.screensaverShown = true; unlisten = Store.listen { view.refresh() }; main.post(tick) }
  override fun onPause() { Store.screensaverShown = false; main.removeCallbacks(tick); unlisten?.invoke(); unlisten = null; super.onPause() }

  override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean { finish(); return true }
}
