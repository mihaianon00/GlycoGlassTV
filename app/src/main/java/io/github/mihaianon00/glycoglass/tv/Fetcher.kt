// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import io.github.mihaianon00.glycoglass.tv.core.Reading
import io.github.mihaianon00.glycoglass.tv.core.TvSettings
import io.github.mihaianon00.glycoglass.tv.core.apiSecretHeader
import io.github.mihaianon00.glycoglass.tv.core.entriesUrl
import io.github.mihaianon00.glycoglass.tv.core.parseSgv
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** O singură cerere spre Nightscout-ul omului; nicăieri altundeva. Se cheamă numai de pe un fir separat. */
object Fetcher {
  private const val kMaxBytes = 2 shl 20

  fun fetch(s: TvSettings, nowMs: Long): Pair<FetchStatus, List<Reading>?> {
    val site = s.site ?: return FetchStatus.NotSet to null
    val c = try { URL(entriesUrl(site, nowMs)).openConnection() as HttpURLConnection } catch (_: Exception) { return FetchStatus.Bad to null }
    return try {
      c.connectTimeout = 10_000
      c.readTimeout = 10_000
      c.setRequestProperty("Accept", "application/json")
      if (s.secret.isNotEmpty()) c.setRequestProperty("api-secret", apiSecretHeader(s.secret))
      when (c.responseCode) {
        401, 403 -> FetchStatus.Denied to null
        200 -> {
          val body = c.inputStream.use { it.readNBytesCompat(kMaxBytes) }.toString(Charsets.UTF_8)
          val r = parseSgv(body)
          if (r.isEmpty()) FetchStatus.Bad to null else FetchStatus.Ok to r
        }
        else -> FetchStatus.Bad to null
      }
    } catch (_: IOException) {
      FetchStatus.Offline to null
    } finally {
      c.disconnect()
    }
  }

  private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    while (out.size() < max) {
      val n = read(buf, 0, minOf(buf.size, max - out.size()))
      if (n < 0) break
      out.write(buf, 0, n)
    }
    return out.toByteArray()
  }
}
