// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.content.Context
import android.os.Handler
import android.os.Looper
import io.github.mihaianon00.glycoglass.tv.core.SetupResult
import io.github.mihaianon00.glycoglass.tv.core.TvSettings
import io.github.mihaianon00.glycoglass.tv.core.applyForm
import io.github.mihaianon00.glycoglass.tv.core.keyMatches
import io.github.mihaianon00.glycoglass.tv.core.parseForm
import io.github.mihaianon00.glycoglass.tv.core.setupPage
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.SecureRandom
import kotlin.concurrent.thread

/**
 * Pagina din codul QR, servită de televizor numai în rețeaua de acasă. Adresa are o cheie aleatoare de 128 de biți;
 * pagina ține 10 minute și se închide după salvare. Cererile mai mari de 8 KB sunt refuzate.
 */
class SetupServer(private val ctx: Context, private val onSaved: (TvSettings) -> Unit) {
  companion object {
    private const val kMax = 8 * 1024

    /** Adresa IPv4 a televizorului în rețeaua de acasă, sau null dacă nu e în rețea. */
    fun localIpv4(): String? = try {
      NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback && !it.isVirtual }
        .flatMap { it.inetAddresses.toList() }.filterIsInstance<Inet4Address>().filter { !it.isLoopbackAddress }
        .sortedByDescending { it.isSiteLocalAddress }.firstOrNull()?.hostAddress
    } catch (_: Exception) { null }
  }

  private val key = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
  private val main = Handler(Looper.getMainLooper())
  @Volatile private var sock: ServerSocket? = null
  @Volatile private var deadline = 0L

  /** Pornește pagina și întoarce adresa pentru QR, sau null dacă televizorul nu e în rețea. */
  fun start(): String? {
    val ip = localIpv4() ?: return null
    val s = try { ServerSocket(0) } catch (_: Exception) { return null }
    s.soTimeout = 1000
    sock = s
    deadline = System.currentTimeMillis() + 10 * 60_000L
    thread(name = "glycoglass-setup", isDaemon = true) { loop(s) }
    return "http://$ip:${s.localPort}/k/$key"
  }

  fun stop() { try { sock?.close() } catch (_: Exception) { }; sock = null }

  val running: Boolean get() = sock?.isClosed == false && System.currentTimeMillis() < deadline

  private fun loop(s: ServerSocket) {
    while (!s.isClosed && System.currentTimeMillis() < deadline) {
      val c = try { s.accept() } catch (_: SocketTimeoutException) { continue } catch (_: Exception) { break }
      try { handle(c) } catch (_: Exception) { } finally { try { c.close() } catch (_: Exception) { } }
    }
    try { s.close() } catch (_: Exception) { }
  }

  private fun handle(c: Socket) {
    c.soTimeout = 10_000
    val input = c.getInputStream()
    val head = readHead(input) ?: return send(c, 400, "Bad request")
    val lines = head.split("\r\n")
    val parts = lines.first().split(' ')
    if (parts.size < 2) return send(c, 400, "Bad request")
    val method = parts[0]
    val path = parts[1].substringBefore('?')
    if (!path.startsWith("/k/") || !keyMatches(path.removePrefix("/k/"), key)) return send(c, 404, "Not found")
    val ro = Prefs.romanian()
    when (method) {
      "GET" -> send(c, 200, setupPage(Prefs.load(ctx), ro, false), html = true)
      "POST" -> {
        val len = lines.firstOrNull { it.lowercase().startsWith("content-length:") }?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
        if (len < 0 || len > kMax) return send(c, 413, "Too large")
        val body = ByteArray(len)
        var got = 0
        while (got < len) { val n = input.read(body, got, len - got); if (n < 0) break; got += n }
        when (val r = applyForm(Prefs.load(ctx), parseForm(String(body, 0, got, Charsets.UTF_8)))) {
          is SetupResult.Saved -> {
            Prefs.save(ctx, r.s)
            main.post { onSaved(r.s) }
            send(c, 200, setupPage(r.s, ro, true), html = true)
            deadline = 0  // gata: pagina se închide
          }
          is SetupResult.Wrong -> {
            val msg = ctx.getString(when (r.field) { "site" -> R.string.err_site; "drop" -> R.string.err_drop; "veryhigh" -> R.string.err_very_high; else -> R.string.err_target })
            val page = setupPage(Prefs.load(ctx), ro, false).replace("<form", "<p class=\"ok\" style=\"background:#5a1a22\">${msg.replace("<", "&lt;")}</p><form")
            send(c, 200, page, html = true)
          }
        }
      }
      else -> send(c, 405, "Method not allowed")
    }
  }

  /** Antetul cererii, până la rândul gol; null dacă trece de 8 KB. */
  private fun readHead(input: InputStream): String? {
    val b = StringBuilder()
    while (b.length < kMax) {
      val x = input.read()
      if (x < 0) return null
      b.append(x.toChar())
      if (b.endsWith("\r\n\r\n")) return b.toString().trimEnd()
    }
    return null
  }

  private fun send(c: Socket, code: Int, body: String, html: Boolean = false) {
    val bytes = body.toByteArray(Charsets.UTF_8)
    val reason = when (code) { 200 -> "OK"; 400 -> "Bad Request"; 404 -> "Not Found"; 405 -> "Method Not Allowed"; else -> "Payload Too Large" }
    val head = "HTTP/1.1 $code $reason\r\nContent-Type: ${if (html) "text/html" else "text/plain"}; charset=utf-8\r\nContent-Length: ${bytes.size}\r\n" +
      "Cache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nX-Frame-Options: DENY\r\nConnection: close\r\n\r\n"
    val out = c.getOutputStream()
    out.write(head.toByteArray(Charsets.US_ASCII)); out.write(bytes); out.flush()
  }
}
