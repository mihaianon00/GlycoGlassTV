// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import io.github.mihaianon00.glycoglass.tv.core.AlarmOut
import io.github.mihaianon00.glycoglass.tv.core.Freshness
import io.github.mihaianon00.glycoglass.tv.core.Glance
import io.github.mihaianon00.glycoglass.tv.core.LowAlarm
import io.github.mihaianon00.glycoglass.tv.core.TvSettings
import io.github.mihaianon00.glycoglass.tv.core.Zone
import io.github.mihaianon00.glycoglass.tv.core.barShiftPx
import io.github.mihaianon00.glycoglass.tv.core.barTopPx
import io.github.mihaianon00.glycoglass.tv.core.demoReadings
import io.github.mihaianon00.glycoglass.tv.core.formatValue
import io.github.mihaianon00.glycoglass.tv.core.glance
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Citește din Nightscout la un minut și ține bara de sus peste orice program. Cât ecranul e stins, nu citește.
 * La hipo bara se face mare și roșie, sună, și primește OK de la telecomandă; după OK dă telecomanda înapoi filmului.
 */
class PillService : Service() {
  companion object {
    private const val TAG = "GlycoGlassTV"
    fun start(c: Context) {
      try { c.startForegroundService(Intent(c, PillService::class.java)) } catch (e: Exception) { Log.w(TAG, "nu pot porni bara", e) }
    }
  }

  private val main = Handler(Looper.getMainLooper())
  private val net = Executors.newSingleThreadScheduledExecutor()
  private var poll: ScheduledFuture<*>? = null
  private lateinit var wm: WindowManager
  private lateinit var painter: GlassPainter
  private val beeper = Beeper()
  private val alarm = LowAlarm()
  @Volatile private var settings = TvSettings()
  private var view: PillView? = null
  private var params: WindowManager.LayoutParams? = null
  private var trialBeeped = false
  private var dreaming = false    // cât rulează screensaverul, bara stă ascunsă (noaptea nu luminează), afară de alarmă
  private var unlisten: (() -> Unit)? = null
  private val tick = object : Runnable { override fun run() { refresh(); main.postDelayed(this, 15_000) } }
  private val updates = object : Runnable { override fun run() { Updater.checkInBackground(this@PillService); main.postDelayed(this, 24 * 3_600_000L) } }

  private val screen = object : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
      when (i.action) {
        Intent.ACTION_SCREEN_OFF -> stopPolling(); Intent.ACTION_SCREEN_ON -> startPolling()
        Intent.ACTION_DREAMING_STARTED -> { dreaming = true; refresh() }; Intent.ACTION_DREAMING_STOPPED -> { dreaming = false; refresh() }
      }
    }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    goForeground()
    wm = getSystemService(WINDOW_SERVICE) as WindowManager
    painter = GlassPainter(resources)
    settings = Prefs.load(this)
    val f = IntentFilter().apply { addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_DREAMING_STARTED); addAction(Intent.ACTION_DREAMING_STOPPED) }
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, f, RECEIVER_NOT_EXPORTED) else registerReceiver(screen, f)
    unlisten = Store.listen { refresh() }
    startPolling()
    main.post(tick)
    main.postDelayed(updates, 60_000)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    settings = Prefs.load(this)  // setările s-au putut schimba din aplicație sau din pagina din QR
    net.execute { read() }
    refresh()
    return START_STICKY
  }

  override fun onDestroy() {
    main.removeCallbacks(tick); main.removeCallbacks(updates)
    unlisten?.invoke()
    try { unregisterReceiver(screen) } catch (_: Exception) { }
    stopPolling(); net.shutdownNow()
    view?.let { try { wm.removeView(it) } catch (_: Exception) { } }
    view = null
    super.onDestroy()
  }

  private fun goForeground() {
    val nm = getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel("bar", getString(R.string.notif_channel), NotificationManager.IMPORTANCE_MIN))
    val n = Notification.Builder(this, "bar").setSmallIcon(R.drawable.ic_bar).setContentTitle(getString(R.string.app_name))
      .setContentText(getString(R.string.notif_text)).setOngoing(true).build()
    if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
  }

  private fun startPolling() {
    if (poll != null) return
    poll = net.scheduleWithFixedDelay({ read() }, 0, 60, TimeUnit.SECONDS)
  }

  private fun stopPolling() { poll?.cancel(false); poll = null }

  private fun read() {
    val now = System.currentTimeMillis()
    val (status, r) = if (resources.getBoolean(R.bool.demo)) FetchStatus.Ok to demoReadings(now, Store.demoMg)
      else try { Fetcher.fetch(settings, now) } catch (e: Exception) { FetchStatus.Bad to null }
    Store.update(status, r, now)
  }

  private fun refresh() {
    val now = System.currentTimeMillis()
    val s = settings
    val look = s.look.copy(ro = Prefs.romanian())
    val trial = now < Store.trialUntilMs
    val r = Store.readings
    val g: Glance
    val out: AlarmOut
    if (trial) {
      g = Glance(formatValue(62, look.mmol, look.ro), if (look.mmol) "mmol/L" else "mg/dL", "↓", "", 0, Freshness.Fresh, Zone.Low, true)  // „Probă alarmă”: 62, fără să atingă Nightscout
      out = AlarmOut(1, !trialBeeped)
      trialBeeped = true
    } else {
      trialBeeped = false
      g = glance(r, now, look)
      out = alarm.tick(r.lastOrNull(), now, s.sound)
    }
    if (out.beep && (s.sound || trial)) beeper.play()
    show(BarState(g, look, out.level, screenHeight(), r, now, trial), (g.visible && !dreaming && !Store.screensaverShown) || out.level > 0, trial || (out.level > 0 && !alarm.snoozed(now)))  // după OK telecomanda rămâne la film
  }

  private fun screenHeight(): Int = resources.displayMetrics.heightPixels.coerceAtLeast(480)

  private fun show(state: BarState, visible: Boolean, wantKeys: Boolean) {
    if (!visible || !Settings.canDrawOverlays(this)) {
      view?.let { try { wm.removeView(it) } catch (_: Exception) { } }
      view = null
      return
    }
    // Fără FLAG_NOT_TOUCHABLE: Android face 80% opacă orice fereastră peste alte aplicații care lasă atingerile să treacă
    // (alpha=0.8 văzut pe Chromecast). Televizorul n-are ecran tactil, iar insula trebuie să fie opacă, ca pe laptop.
    var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    if (!wantKeys) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    val v = view ?: PillView(this, painter) { ok() }.also { view = it }
    v.state = state
    val p = params ?: WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; title = "GlycoGlass" }.also { params = it }
    p.flags = flags
    p.x = barShiftPx(state.nowMs)
    p.y = barTopPx(state.look.dropPct, state.screenH)
    try {
      if (v.parent == null) wm.addView(v, p) else wm.updateViewLayout(v, p)
      if (wantKeys) { v.isFocusable = true; v.isFocusableInTouchMode = true; v.requestFocus() } else v.isFocusable = false
    } catch (e: Exception) {
      Log.w(TAG, "nu pot arăta bara", e)
    }
  }

  private fun ok() {
    val now = System.currentTimeMillis()
    alarm.snooze(now)
    if (now < Store.trialUntilMs) Store.trialUntilMs = 0
    refresh()
  }
}
