// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.mihaianon00.glycoglass.tv.core.BarSize
import io.github.mihaianon00.glycoglass.tv.core.BarStyle
import io.github.mihaianon00.glycoglass.tv.core.Freshness
import io.github.mihaianon00.glycoglass.tv.core.Palette
import io.github.mihaianon00.glycoglass.tv.core.PillMode
import io.github.mihaianon00.glycoglass.tv.core.QR_SIDE
import io.github.mihaianon00.glycoglass.tv.core.TvSettings
import io.github.mihaianon00.glycoglass.tv.core.colorOf
import io.github.mihaianon00.glycoglass.tv.core.formatValue
import io.github.mihaianon00.glycoglass.tv.core.glance
import io.github.mihaianon00.glycoglass.tv.core.keepToken
import io.github.mihaianon00.glycoglass.tv.core.parseSite
import io.github.mihaianon00.glycoglass.tv.core.qrCode
import io.github.mihaianon00.glycoglass.tv.core.scene.Scene

/**
 * Ecranul aplicației, pentru telecomandă (sus, jos, OK, înapoi), în stilul barei: rânduri închise, rotunjite;
 * rândul pe care stai se face alb, ca să se vadă de pe canapea. Stânga: glicemia de acum și Nightscout;
 * dreapta: setările barei, glicemiei, alarmei și permisiunile. Bara adevărată stă sus, deci aici nu o mai desenăm o dată.
 */
class MainActivity : Activity() {
  private lateinit var s: TvSettings
  private lateinit var value: TextView
  private lateinit var valueSub: TextView
  private lateinit var status: TextView
  private lateinit var perms: TextView
  private lateinit var setupBox: LinearLayout
  private lateinit var qr: QrView
  private lateinit var qrText: TextView
  private lateinit var site: EditText
  private lateinit var secret: EditText
  private lateinit var note: TextView
  private lateinit var first: View
  private val rows = ArrayList<Pair<TextView, () -> String>>()
  private val main = Handler(Looper.getMainLooper())
  private var server: SetupServer? = null
  private var unlisten: (() -> Unit)? = null
  private val dim = 0xFFAEB8C2.toInt()
  private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
  private val tick = object : Runnable { override fun run() { refreshTop(); main.postDelayed(this, 30_000) } }

  override fun onCreate(saved: Bundle?) {
    super.onCreate(saved)
    s = Prefs.load(this)
    setContentView(build())
    first.requestFocus()
    PillService.start(this)
    unlisten = Store.listen { refreshTop() }
  }

  override fun onResume() { super.onResume(); refreshTop(); refreshPerms(); main.post(tick); Updater.check(this, false) { refreshRows() } }
  override fun onPause() { main.removeCallbacks(tick); super.onPause() }
  override fun onDestroy() { server?.stop(); unlisten?.invoke(); super.onDestroy() }

  private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

  private fun text(size: Float, color: Int = Palette.ink, bold: Boolean = false) = TextView(this).apply {
    setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, size); if (bold) typeface = medium
  }

  private fun rounded(color: Int, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
    cornerRadius = dp(14f).toFloat(); setColor(color); if (stroke > 0) setStroke(stroke, strokeColor)
  }

  /** Un rând în stilul Apple TV: iconița colorată, eticheta, valoarea și „›”; când stai pe el iese în față, alb, cu umbră. */
  private fun row(label: String, current: (() -> String)?, icon: String = "", iconColor: Int = 0xFF5E5CE6.toInt(), onClick: () -> Unit): View {
    val ic = TextView(this).apply {
      text = icon; gravity = Gravity.CENTER; setTextColor(0xFFFFFFFF.toInt()); setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f); typeface = medium
      background = GradientDrawable().apply { cornerRadius = dp(8f).toFloat(); setColor(iconColor) }
    }
    val l = text(17f).apply { this.text = label }
    val v = text(16f, 0xFF8E939C.toInt()).apply { gravity = Gravity.END }
    val r = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
      setPadding(dp(14f), dp(10f), dp(18f), dp(10f)); minimumHeight = dp(50f)
      isFocusable = true; isClickable = true
      background = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), rounded(0xFFF2F4F7.toInt()))
        addState(intArrayOf(), rounded(0xFF1C1F26.toInt()))
      }
      if (icon.isNotEmpty()) addView(ic, LinearLayout.LayoutParams(dp(30f), dp(30f)).apply { rightMargin = dp(14f) })
      addView(l, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
      addView(v, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
      setOnClickListener { onClick() }
      setOnFocusChangeListener { view, on ->
        l.setTextColor(if (on) 0xFF0F1218.toInt() else Palette.ink); v.setTextColor(if (on) 0xFF4A4F58.toInt() else 0xFF8E939C.toInt())
        view.animate().scaleX(if (on) 1.035f else 1f).scaleY(if (on) 1.035f else 1f).translationZ(if (on) dp(12f).toFloat() else 0f).setDuration(140).start()
      }
    }
    if (current != null) { v.text = "${current()}  ›"; rows += v to current }
    return r
  }

  private fun caption(t: String) = text(13f, 0xFF8E939C.toInt()).apply { text = t.uppercase(); letterSpacing = 0.08f; setPadding(dp(14f), dp(20f), 0, dp(2f)) }

  private fun field(hint: String, password: Boolean) = EditText(this).apply {
    this.hint = hint; setSingleLine(); setTextColor(Palette.ink); setHintTextColor(0xFF6F7C8A.toInt()); setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
    inputType = if (password) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD else InputType.TYPE_TEXT_VARIATION_URI
    setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
    background = StateListDrawable().apply {
      addState(intArrayOf(android.R.attr.state_focused), rounded(0xFF0B1422.toInt(), dp(2f), Palette.ok))
      addState(intArrayOf(), rounded(0xFF0B1422.toInt(), dp(1f), 0x40FFFFFF))
    }
  }

  private fun gap(v: View, top: Float = 8f) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }.also { v.layoutParams = it }

  private fun build(): View {
    // stânga: glicemia de acum și Nightscout
    val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12f), 0, dp(12f), dp(24f)) }  // loc pentru rândul mărit când stai pe el
    left.addView(LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
      addView(android.widget.ImageView(this@MainActivity).apply { setImageResource(R.drawable.icon) }, LinearLayout.LayoutParams(dp(56f), dp(56f)).apply { rightMargin = dp(14f) })
      addView(text(24f, Palette.ink, true).apply { text = getString(R.string.title) })
    })
    value = text(96f, Palette.ink, true).apply { includeFontPadding = false; setPadding(0, dp(28f), 0, 0) }
    left.addView(value)
    valueSub = text(22f, dim); left.addView(valueSub)
    status = text(17f, dim).apply { setPadding(0, dp(10f), 0, 0) }; left.addView(status)
    left.addView(caption(getString(R.string.sec_nightscout)))
    first = row(getString(R.string.setup), null, "▦", 0xFF30B0C7.toInt()) { toggleSetup() }
    left.addView(first)
    note = text(16f, Palette.ok).apply { setPadding(dp(6f), dp(8f), 0, 0) }; left.addView(note)
    setupBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
    setupBox.addView(text(16f, dim).apply { text = getString(R.string.setup_help); setPadding(0, dp(8f), 0, dp(8f)) })
    qr = QrView(this)
    setupBox.addView(qr, LinearLayout.LayoutParams(dp(200f), dp(200f)).apply { gravity = Gravity.CENTER_HORIZONTAL })
    qrText = text(13f, dim).apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, dp(6f), 0, dp(6f)) }
    setupBox.addView(qrText)
    site = field(getString(R.string.site_hint), false).apply {
      setText(s.site?.base ?: "")   // tokenul nu se arată: e criptat
    }
    secret = field(getString(R.string.secret_hint), true)
    setupBox.addView(site.also { gap(it) }); setupBox.addView(secret.also { gap(it) })
    setupBox.addView(row(getString(R.string.save), null, "✓", 0xFF34C759.toInt()) { saveTyped() }.also { gap(it, 10f) })
    left.addView(setupBox)
    left.addView(text(13f, 0xFF7F8B98.toInt()).apply { text = getString(R.string.warn); setPadding(0, dp(24f), 0, 0) })

    // dreapta: setările
    val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24f), dp(8f), dp(30f), dp(32f)); clipChildren = false; clipToPadding = false }  // loc pentru rândul care iese în față
    fun add(v: View) { list.addView(v.also { gap(it) }) }
    fun setting(label: Int, icon: String, color: Long, current: () -> String, change: () -> Unit) = add(row(getString(label), current, icon, color.toInt()) { change(); save() })
    list.addView(caption(getString(R.string.row_update)))
    add(row(getString(R.string.row_update), { updateText() }, "↻", 0xFF34C759.toInt()) {
      if (Updater.state == Updater.State.Available || Updater.state == Updater.State.NeedPermission) Updater.install(this) { refreshRows() }
      else Updater.check(this, true) { refreshRows() }
    })
    list.addView(caption(getString(R.string.sec_bar)))
    setting(R.string.row_mode, "▭", 0xFF0A84FF, { getString(when (s.look.mode) { PillMode.Always -> R.string.mode_always; PillMode.OutsideTarget -> R.string.mode_outside; PillMode.Hidden -> R.string.mode_hidden }) }) {
      s = s.copy(look = s.look.copy(mode = PillMode.entries[(s.look.mode.ordinal + 1) % PillMode.entries.size]))
    }
    setting(R.string.row_style, "◐", 0xFF5E5CE6, { getString(if (s.look.style == BarStyle.Island) R.string.style_island else R.string.style_glass) }) {
      s = s.copy(look = s.look.copy(style = if (s.look.style == BarStyle.Island) BarStyle.Glass else BarStyle.Island))
    }
    setting(R.string.row_size, "⤢", 0xFFFF9F0A, { getString(when (s.look.size) { BarSize.Small -> R.string.size_s; BarSize.Medium -> R.string.size_m; BarSize.Large -> R.string.size_l }) }) {
      s = s.copy(look = s.look.copy(size = BarSize.entries[(s.look.size.ordinal + 1) % BarSize.entries.size]))
    }
    setting(R.string.row_length, "↔", 0xFF64D2FF, { getString(if (s.look.long) R.string.length_long else R.string.length_short) }) { s = s.copy(look = s.look.copy(long = !s.look.long)) }
    setting(R.string.row_drop, "↓", 0xFF8E8E93, { "${s.look.dropPct}%" }) { s = s.copy(look = s.look.copy(dropPct = (s.look.dropPct + 1) % 6)) }
    list.addView(caption(getString(R.string.sec_glucose)))
    setting(R.string.row_unit, "μ", 0xFF30B0C7, { if (s.look.mmol) "mmol/L" else "mg/dL" }) { s = s.copy(look = s.look.copy(mmol = !s.look.mmol)) }
    setting(R.string.target_lo, "▼", 0xFFFF453A, { target(s.look.lo) }) {
      val v = (55..110 step 5).toList().let { l -> l[(l.indexOf(s.look.lo) + 1).mod(l.size)] }
      if (v < s.look.hi) s = s.copy(look = s.look.copy(lo = v))
    }
    setting(R.string.target_hi, "▲", 0xFFFFD60A, { target(s.look.hi) }) {
      val v = (130..260 step 10).toList().let { l -> l[(l.indexOf(s.look.hi) + 1).mod(l.size)] }
      if (v > s.look.lo && v < s.look.veryHigh) s = s.copy(look = s.look.copy(hi = v))
    }
    setting(R.string.target_very_high, "▲", 0xFFFF6A00, { target(s.look.veryHigh) }) {
      val v = (200..400 step 25).toList().let { l -> l[(l.indexOf(s.look.veryHigh) + 1).mod(l.size)] }
      s = s.copy(look = s.look.copy(veryHigh = if (v > s.look.hi) v else (s.look.hi + 25).coerceAtMost(400)))
    }
    list.addView(caption(getString(R.string.sec_alarm)))
    setting(R.string.row_sound, "♪", 0xFFFF375F, { getString(if (s.sound) R.string.on else R.string.off) }) { s = s.copy(sound = !s.sound) }
    add(row(getString(R.string.trial), null, "!", 0xFFFF453A.toInt()) { Store.trialUntilMs = System.currentTimeMillis() + 60_000; PillService.start(this) })
    list.addView(caption(getString(R.string.sec_dream)))
    add(row(getString(R.string.start_dream), null, "▶", 0xFF0A84FF.toInt()) { startActivity(Intent(this, DreamPreviewActivity::class.java)) })
    setting(R.string.row_scene, "▣", 0xFFBF5AF2, { getString(when (s.scene) { null -> R.string.scene_all; Scene.Christmas -> R.string.scene_christmas; Scene.Desert -> R.string.scene_desert; Scene.Jungle -> R.string.scene_jungle; Scene.Mountain -> R.string.scene_mountain; Scene.Beach -> R.string.scene_beach }) }) {
      val all = listOf<Scene?>(null) + Scene.entries
      s = s.copy(scene = all[(all.indexOf(s.scene) + 1) % all.size])
    }
    setting(R.string.row_keep_on, "◉", 0xFF34C759, { getString(if (s.keepOn) R.string.keep_on_yes else R.string.keep_on_no) }) { s = s.copy(keepOn = !s.keepOn) }
    val nights = listOf(22 * 60 to 7 * 60, 23 * 60 to 7 * 60, 21 * 60 to 6 * 60, 22 * 60 to 8 * 60, 0 to 0)
    setting(R.string.row_night, "☾", 0xFF5E5CE6, { if (s.nightFrom == s.nightTo) getString(R.string.night_off) else "%02d:00 – %02d:00".format(s.nightFrom / 60, s.nightTo / 60) }) {
      val i = nights.indexOf(s.nightFrom to s.nightTo); val n = nights[(i + 1).mod(nights.size)]
      s = s.copy(nightFrom = n.first, nightTo = n.second)
    }
    add(row(getString(R.string.see_night), null, "☾", 0xFF3A3A5C.toInt()) { startActivity(Intent(this, DreamPreviewActivity::class.java).putExtra("night", true)) })
    perms = text(15f, dim).apply { setPadding(dp(6f), dp(10f), 0, dp(4f)) }
    list.addView(perms)
    add(row(getString(R.string.open_setting), null, "⚙", 0xFF8E8E93.toInt()) {
      try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) } catch (_: Exception) { refreshPerms() }
    })

    val right = ScrollView(this).apply { isVerticalScrollBarEnabled = false; clipChildren = false; clipToPadding = false; addView(list) }
    return LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setBackgroundColor(0xFF0F1218.toInt())
      setPadding(dp(56f), dp(56f), dp(40f), 0)  // sus rămâne loc pentru bara adevărată
      addView(ScrollView(this@MainActivity).apply { isVerticalScrollBarEnabled = false; addView(left) },
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { rightMargin = dp(40f) })
      addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.25f))
    }
  }

  private fun updateText(): String = when (Updater.state) {
    Updater.State.Idle -> getString(R.string.upd_check)
    Updater.State.Checking -> getString(R.string.upd_checking)
    Updater.State.Latest -> getString(R.string.upd_latest, Updater.localVersion(this))
    Updater.State.Available -> getString(R.string.upd_available, Updater.available?.version ?: "")
    Updater.State.Downloading -> getString(R.string.upd_downloading)
    Updater.State.NeedPermission -> getString(R.string.upd_allow)
    Updater.State.Failed -> getString(R.string.upd_failed)
  }

  private fun refreshRows() { for ((v, t) in rows) v.text = "${t()}  ›" }

  private fun target(mg: Int) = if (s.look.mmol) formatValue(mg, true, Prefs.romanian()) else mg.toString()

  private fun save() {
    Prefs.save(this, s)
    PillService.start(this)
    for ((v, t) in rows) v.text = "${t()}  ›"
    refreshTop()
  }

  private fun saveTyped() {
    val parsed = parseSite(site.text.toString())?.let { keepToken(s.site, it) }
    if (parsed == null) { note.setTextColor(Palette.low); note.text = getString(R.string.bad_site); return }
    val sec = secret.text.toString().trim()
    s = s.copy(site = parsed, secret = sec.ifEmpty { s.secret })
    secret.setText("")
    save()
    closeSetup()
  }

  private fun closeSetup() {
    server?.stop(); server = null
    setupBox.visibility = View.GONE
    note.setTextColor(Palette.ok); note.text = getString(R.string.saved)
    first.requestFocus()
  }

  private fun toggleSetup() {
    if (setupBox.visibility == View.VISIBLE) { server?.stop(); server = null; setupBox.visibility = View.GONE; return }
    note.text = ""
    setupBox.visibility = View.VISIBLE
    val srv = SetupServer(this) { saved ->
      s = saved
      site.setText(saved.site?.base ?: "")
      save()
      closeSetup()
    }
    server = srv
    val url = srv.start()
    if (url == null) { qr.code = null; qrText.text = getString(R.string.no_network) } else { qr.code = qrCode(url); qrText.text = url }
    main.postDelayed({ if (server === srv && !srv.running) qrText.text = getString(R.string.server_off) }, 10 * 60_000L + 2_000)
  }

  private fun refreshTop() {
    s = s.copy(look = s.look.copy(ro = Prefs.romanian()))
    val now = System.currentTimeMillis()
    val g = glance(Store.readings, now, s.look.copy(mode = PillMode.Always))
    val stale = g.freshness == null || g.freshness == Freshness.Stale
    value.text = if (stale) "—" else g.value
    value.setTextColor(colorOf(g))
    valueSub.text = if (stale) (if (g.freshness == null) "" else getString(R.string.bar_stale, g.ageMin)) else listOf(g.unit, g.arrow, g.delta).filter { it.isNotEmpty() }.joinToString("   ")
    status.text = when (Store.status) {
      FetchStatus.Ok -> getString(R.string.status_ok, ((now - Store.lastOkMs) / 60_000L).coerceAtLeast(0).toInt())
      FetchStatus.Denied -> getString(R.string.status_denied)
      FetchStatus.Offline -> getString(R.string.status_offline)
      FetchStatus.Bad -> getString(R.string.status_bad)
      FetchStatus.NotSet -> getString(if (s.site == null) R.string.status_notset else R.string.status_offline)
    }
  }

  private fun refreshPerms() {
    val overlay = Settings.canDrawOverlays(this)
    val dream = Settings.Secure.getString(contentResolver, "screensaver_components")?.contains("$packageName/") == true
    val dreamOn = Settings.Secure.getInt(contentResolver, "screensaver_enabled", 1) != 0
    val lines = StringBuilder()
    lines.append(getString(R.string.perm_overlay, getString(if (overlay) R.string.yes else R.string.no))).append('\n')
    lines.append(getString(R.string.perm_dream, if (dream) "GlycoGlass" else getString(R.string.other)))
    if (dream && !dreamOn) lines.append('\n').append(getString(R.string.dream_off))
    if (!overlay || !dream) lines.append("\n\n").append(getString(R.string.perm_steps, SetupServer.localIpv4() ?: "…"))
    perms.text = lines
  }

  /** Codul QR, negru pe alb, cu marginea albă de 4 pătrate cerută de cititoare. */
  @SuppressLint("ViewConstructor")
  private class QrView(c: Context) : View(c) {
    var code: BooleanArray? = null
      set(v) { field = v; invalidate() }
    private val p = Paint()

    override fun onDraw(c: Canvas) {
      val q = code ?: return
      if (q.size != QR_SIDE * QR_SIDE) return
      val cells = QR_SIDE + 8
      val unit = minOf(width, height) / cells.toFloat()
      p.color = 0xFFFFFFFF.toInt(); c.drawRect(0f, 0f, unit * cells, unit * cells, p)
      p.color = 0xFF000000.toInt()
      for (y in 0 until QR_SIDE) for (x in 0 until QR_SIDE) if (q[y * QR_SIDE + x]) {
        c.drawRect((x + 4) * unit, (y + 4) * unit, (x + 5) * unit + 0.5f, (y + 5) * unit + 0.5f, p)
      }
    }
  }
}
