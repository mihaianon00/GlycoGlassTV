// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

/** Ultima versiune publicată pe GitHub. */
data class Release(val version: String, val apkUrl: String)

const val kReleasesApi = "https://api.github.com/repos/mihaianon00/GlycoGlassTV/releases/latest"
private const val kApkPrefix = "https://github.com/mihaianon00/GlycoGlassTV/releases/download/"

/** Din răspunsul GitHub: versiunea și fișierul GlycoGlass-TV.apk; numai de pe pagina proiectului, prin https. */
fun parseRelease(json: String): Release? {
  val o = (parseJson(json) as? Js.Obj)?.m ?: return null
  val tag = (o["tag_name"] as? Js.Str)?.s?.removePrefix("v")?.trim() ?: return null
  val assets = (o["assets"] as? Js.Arr)?.v ?: return null
  val url = assets.mapNotNull { it as? Js.Obj }.firstOrNull { (it.m["name"] as? Js.Str)?.s == "GlycoGlass-TV.apk" }
    ?.let { (it.m["browser_download_url"] as? Js.Str)?.s } ?: return null
  if (!url.startsWith(kApkPrefix)) return null
  return Release(tag, url)
}

/** remote > local, comparând numerele pe rând (0.10.0 > 0.9.3). Ce nu e număr nu e mai nou. */
fun newerVersion(remote: String, local: String): Boolean {
  val r = remote.split('.').map { it.toIntOrNull() ?: return false }
  val l = local.split('.').map { it.toIntOrNull() ?: 0 }
  for (i in 0 until maxOf(r.size, l.size)) {
    val a = r.getOrElse(i) { 0 }; val b = l.getOrElse(i) { 0 }
    if (a != b) return a > b
  }
  return false
}
