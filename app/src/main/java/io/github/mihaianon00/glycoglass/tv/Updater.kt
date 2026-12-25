// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import io.github.mihaianon00.glycoglass.tv.core.Release
import io.github.mihaianon00.glycoglass.tv.core.kReleasesApi
import io.github.mihaianon00.glycoglass.tv.core.newerVersion
import io.github.mihaianon00.glycoglass.tv.core.parseRelease
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Actualizările: caută pe GitHub ultima versiune publicată și, dacă omul apasă „instalează”, o descarcă și o dă
 * instalatorului Android, care cere confirmarea. Android acceptă numai o versiune semnată cu aceeași cheie.
 */
object Updater {
  enum class State { Idle, Checking, Latest, Available, Downloading, NeedPermission, Failed }
  @Volatile var state = State.Idle; private set
  @Volatile var available: Release? = null; private set
  @Volatile private var lastCheck = 0L
  private val main = Handler(Looper.getMainLooper())

  fun localVersion(c: Context): String = try { c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0" } catch (_: Exception) { "0" }

  /** Caută cel mult o dată la 6 ore, afară de cazul în care omul cere. done() se cheamă pe firul principal. */
  fun check(c: Context, force: Boolean, done: () -> Unit) {
    val now = System.currentTimeMillis()
    if (!force && now - lastCheck < 6 * 3_600_000L && state != State.Idle) { main.post(done); return }
    lastCheck = now; state = State.Checking; main.post(done)
    val app = c.applicationContext
    thread(name = "glycoglass-update", isDaemon = true) {
      val r = try {
        val conn = URL(kReleasesApi).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000; conn.readTimeout = 10_000
        conn.setRequestProperty("Accept", "application/vnd.github+json"); conn.setRequestProperty("User-Agent", "GlycoGlassTV")
        try { if (conn.responseCode == 200) parseRelease(conn.inputStream.use { it.readBytes() }.toString(Charsets.UTF_8)) else null } finally { conn.disconnect() }
      } catch (e: Exception) { Log.w("GlycoGlassTV", "actualizare: nu pot verifica", e); null }
      if (r == null) { state = State.Failed; available = null }
      else if (newerVersion(r.version, localVersion(app))) { available = r; state = State.Available }
      else { available = null; state = State.Latest }
      main.post(done)
    }
  }

  /** Verificarea zilnică din PillService: dacă e o versiune nouă, o notificare discretă. */
  fun checkInBackground(c: Context) {
    check(c, false) {
      val r = available ?: return@check
      if (state != State.Available) return@check
      val nm = c.getSystemService(NotificationManager::class.java)
      nm.createNotificationChannel(NotificationChannel("update", c.getString(R.string.row_update), NotificationManager.IMPORTANCE_DEFAULT))
      val open = PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
      nm.notify(2, Notification.Builder(c, "update").setSmallIcon(R.drawable.ic_bar).setContentTitle(c.getString(R.string.app_name))
        .setContentText(c.getString(R.string.upd_notify, r.version)).setContentIntent(open).setAutoCancel(true).build())
    }
  }

  /** Descarcă și pornește instalarea; Android arată confirmarea. */
  fun install(c: Context, done: () -> Unit) {
    val r = available ?: return
    if (!c.packageManager.canRequestPackageInstalls()) {
      state = State.NeedPermission; main.post(done)
      try { c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
      return
    }
    state = State.Downloading; main.post(done)
    val app = c.applicationContext
    thread(name = "glycoglass-install", isDaemon = true) {
      try {
        val pi = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(app.packageName) }
        val id = pi.createSession(params)
        pi.openSession(id).use { session ->
          val conn = URL(r.apkUrl).openConnection() as HttpURLConnection
          conn.connectTimeout = 15_000; conn.readTimeout = 30_000; conn.instanceFollowRedirects = true
          conn.setRequestProperty("User-Agent", "GlycoGlassTV")
          if (conn.responseCode != 200) throw IllegalStateException("http ${conn.responseCode}")
          conn.inputStream.use { input ->
            session.openWrite("GlycoGlass-TV.apk", 0, -1).use { out ->
              val buf = ByteArray(64 * 1024); var total = 0L
              while (true) { val n = input.read(buf); if (n < 0) break; total += n; if (total > 50L shl 20) throw IllegalStateException("prea mare"); out.write(buf, 0, n) }
              session.fsync(out)
            }
          }
          conn.disconnect()
          val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
          val pending = PendingIntent.getBroadcast(app, id, Intent(app, UpdateReceiver::class.java), flags or PendingIntent.FLAG_UPDATE_CURRENT)
          session.commit(pending.intentSender)
        }
      } catch (e: Exception) {
        Log.w("GlycoGlassTV", "actualizare: instalarea n-a mers", e); state = State.Failed; main.post(done)
      }
    }
  }
}

/** Răspunsul instalatorului: dacă cere confirmarea omului, îi arătăm fereastra de confirmare. */
class UpdateReceiver : BroadcastReceiver() {
  override fun onReceive(c: Context, i: Intent) {
    when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
      PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        @Suppress("DEPRECATION") val confirm = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
        c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }
      PackageInstaller.STATUS_SUCCESS -> Unit   // MY_PACKAGE_REPLACED repornește bara
      else -> Log.w("GlycoGlassTV", "actualizare: ${i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
    }
  }
}
