// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest

/** Nightscout-ul omului: adresa de bază, fără „/” la coadă, și tokenul, dacă are unul. */
data class Site(val base: String, val token: String?)

private const val kThreeHours = 3 * 3_600_000L

/** Adresa lipită de om, curățată; null dacă nu e o adresă http sau https. */
fun parseSite(input: String): Site? {
  var s = input.trim()
  if (s.isEmpty() || s.any { it.isWhitespace() }) return null
  if (!Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(s)) s = "https://$s"
  val u = try { URI(s) } catch (_: Exception) { return null }
  val scheme = u.scheme?.lowercase() ?: return null
  if (scheme != "http" && scheme != "https") return null
  val host = u.host ?: return null
  if (host.isEmpty()) return null
  var path = (u.rawPath ?: "").trimEnd('/')
  if (path.endsWith("/api/v1")) path = path.removeSuffix("/api/v1").trimEnd('/')
  val port = if (u.port > 0) ":${u.port}" else ""
  val token = u.rawQuery?.split('&')?.firstNotNullOfOrNull { kv ->
    val (k, v) = kv.split('=', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    if (k == "token" && v.isNotEmpty()) URLDecoder.decode(v, "UTF-8") else null
  }
  return Site("$scheme://$host$port$path", token)
}

/** Valorile din ultimele 3 ore, cel mult 400 (senzorii Libre dau una pe minut). */
fun entriesUrl(site: Site, nowMs: Long): String {
  val b = StringBuilder(site.base).append("/api/v1/entries/sgv.json?count=400&find%5Bdate%5D%5B%24gte%5D=").append(nowMs - kThreeHours)
  site.token?.let { b.append("&token=").append(URLEncoder.encode(it, "UTF-8")) }
  return b.toString()
}

/** Antetul „api-secret”: SHA-1 al cheii, în hex mic, ca pe laptop. */
fun apiSecretHeader(secret: String): String =
  MessageDigest.getInstance("SHA-1").digest(secret.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
