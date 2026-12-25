// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import java.net.URLDecoder
import java.security.MessageDigest
import kotlin.math.roundToInt

/** Tot ce ține minte televizorul. Cheia (API secret) nu se arată niciodată înapoi. */
data class TvSettings(
  val site: Site? = null, val secret: String = "", val look: Look = Look(), val sound: Boolean = true,
  val scene: io.github.mihaianon00.glycoglass.tv.core.scene.Scene? = null,   // null = toate, pe rând
  val nightFrom: Int = 22 * 60, val nightTo: Int = 7 * 60,                   // screensaverul de noapte; egale = oprit
  val keepOn: Boolean = true,                                                // cât rulează screensaverul, televizorul nu se stinge singur
)

sealed class SetupResult {
  data class Saved(val s: TvSettings) : SetupResult()
  data class Wrong(val field: String) : SetupResult()
}

/** Adresa scrisă fără token păstrează tokenul vechi, dacă e același Nightscout. */
fun keepToken(old: Site?, new: Site): Site = if (new.token == null && old?.base == new.base) new.copy(token = old.token) else new

/** application/x-www-form-urlencoded, în UTF-8; la nume repetat rămâne ultimul. */
fun parseForm(body: String): Map<String, String> {
  val m = LinkedHashMap<String, String>()
  for (kv in body.split('&')) {
    if (kv.isEmpty()) continue
    val i = kv.indexOf('=')
    val k = if (i < 0) kv else kv.substring(0, i)
    val v = if (i < 0) "" else kv.substring(i + 1)
    try { m[URLDecoder.decode(k, "UTF-8")] = URLDecoder.decode(v, "UTF-8") } catch (_: IllegalArgumentException) { }
  }
  return m
}

private fun mgOf(text: String?, mmol: Boolean): Int? {
  val x = text?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: return null
  val mg = if (mmol) (x * kMgPerMmol).roundToInt() else x.roundToInt()
  return mg.takeIf { it in 40..400 }
}

/** Ce a scris omul pe pagina din QR. Verifică în ordine: adresa, ținta de jos, de sus, jos < sus, coborârea barei. */
fun applyForm(old: TvSettings, f: Map<String, String>): SetupResult {
  val site = keepToken(old.site, parseSite(f["site"] ?: "") ?: return SetupResult.Wrong("site"))
  val mmol = f["unit"] == "mmol"
  val lo = mgOf(f["lo"], mmol) ?: return SetupResult.Wrong("lo")
  val hi = mgOf(f["hi"], mmol) ?: return SetupResult.Wrong("hi")
  if (lo >= hi) return SetupResult.Wrong("hi")
  val veryHigh = if (f["veryhigh"].isNullOrBlank()) old.look.veryHigh else mgOf(f["veryhigh"], mmol) ?: return SetupResult.Wrong("veryhigh")
  if (veryHigh <= hi) return SetupResult.Wrong("veryhigh")
  val drop = (f["drop"] ?: "0").trim().toIntOrNull()?.takeIf { it in 0..5 } ?: return SetupResult.Wrong("drop")
  val look = old.look.copy(
    mmol = mmol, lo = lo, hi = hi,
    mode = when (f["mode"]) { "outside" -> PillMode.OutsideTarget; "hidden" -> PillMode.Hidden; else -> PillMode.Always },
    style = if (f["style"] == "glass") BarStyle.Glass else BarStyle.Island,
    size = when (f["size"]) { "m" -> BarSize.Medium; "l" -> BarSize.Large; else -> BarSize.Small },
    long = f["length"] == "long", dropPct = drop, veryHigh = veryHigh,
  )
  val secret = f["secret"]?.trim().orEmpty().ifEmpty { old.secret }
  return SetupResult.Saved(old.copy(site = site, secret = secret, look = look, sound = f["sound"] == "on"))
}

private fun esc(s: String) = buildString { for (c in s) append(when (c) { '<' -> "&lt;"; '>' -> "&gt;"; '&' -> "&amp;"; '"' -> "&quot;"; '\'' -> "&#39;"; else -> c }) }

/** Pagina simplă pe care o deschide telefonul din QR: fără scripturi și fără nimic de pe alte site-uri. */
fun setupPage(s: TvSettings, ro: Boolean, saved: Boolean): String {
  fun t(r: String, e: String) = if (ro) r else e
  val l = s.look
  val site = s.site?.base ?: ""   // tokenul nu se arată niciodată: rămâne criptat pe televizor
  fun opt(name: String, value: String, label: String, on: Boolean) = "<option value=\"$value\"${if (on) " selected" else ""}>${esc(label)}</option>"
  fun select(name: String, label: String, vararg o: String) = "<label>${esc(label)}<select name=\"$name\">${o.joinToString("")}</select></label>"
  val target = { mg: Int -> if (l.mmol) formatValue(mg, true, ro) else mg.toString() }
  return buildString {
    append("<!DOCTYPE html><html lang=\"${if (ro) "ro" else "en"}\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
    append("<title>GlycoGlass TV</title><style>body{font:18px system-ui,sans-serif;background:#0E1E30;color:#F4F8FB;margin:0;padding:20px;max-width:520px}")
    append("label{display:block;margin:14px 0 4px}input,select,button{display:block;width:100%;box-sizing:border-box;font-size:18px;padding:12px;margin-top:6px;border-radius:12px;border:1px solid #445;background:#0B0B0B;color:#F4F8FB}")
    append("button{background:#4CE36A;color:#0B0B0B;border:0;margin-top:22px}.ok{background:#173a22;padding:12px;border-radius:12px}.check{display:flex;gap:10px;align-items:center}.check input{width:auto}</style></head><body>")
    append("<h1>GlycoGlass TV</h1>")
    if (saved) append("<p class=\"ok\">${t("Salvat. Televizorul citește acum din Nightscout. Poți închide pagina.", "Saved. The TV now reads from Nightscout. You can close this page.")}</p>")
    append("<form method=\"post\">")
    append("<label>${t("Adresa Nightscout", "Nightscout address")}<input name=\"site\" value=\"${esc(site)}\" inputmode=\"url\" autocomplete=\"off\" placeholder=\"https://...\"></label>")
    val kept = if (s.secret.isNotEmpty() || s.site?.token != null) t(" (păstrate, criptate)", " (kept, encrypted)") else ""
    append("<label>${t("API secret, dacă nu ai token", "API secret, if you have no token")}${esc(kept)}<input name=\"secret\" type=\"password\" autocomplete=\"off\"></label>")
    append(select("unit", t("Unitatea", "Unit"), opt("unit", "mg", "mg/dL", !l.mmol), opt("unit", "mmol", "mmol/L", l.mmol)))
    append("<label>${t("Ținta de jos", "Target, low")}<input name=\"lo\" value=\"${esc(target(l.lo))}\" inputmode=\"decimal\"></label>")
    append("<label>${t("Ținta de sus", "Target, high")}<input name=\"hi\" value=\"${esc(target(l.hi))}\" inputmode=\"decimal\"></label>")
    append("<label>${t("Foarte mare de la", "Very high from")}<input name=\"veryhigh\" value=\"${esc(target(l.veryHigh))}\" inputmode=\"decimal\"></label>")
    append(select("mode", t("Bara", "The bar"), opt("mode", "always", t("Mereu", "Always"), l.mode == PillMode.Always),
      opt("mode", "outside", t("Doar în afara țintei", "Only outside the target"), l.mode == PillMode.OutsideTarget),
      opt("mode", "hidden", t("Ascunsă", "Hidden"), l.mode == PillMode.Hidden)))
    append(select("style", t("Aspectul", "Look"), opt("style", "island", t("Insulă neagră", "Black island"), l.style == BarStyle.Island),
      opt("style", "glass", t("Sticlă", "Glass"), l.style == BarStyle.Glass)))
    append(select("size", t("Mărimea", "Size"), opt("size", "s", t("Mică", "Small"), l.size == BarSize.Small),
      opt("size", "m", t("Medie", "Medium"), l.size == BarSize.Medium), opt("size", "l", t("Mare", "Large"), l.size == BarSize.Large)))
    append(select("length", t("Lungimea", "Length"), opt("length", "short", t("Scurtă: doar glicemia", "Short: glucose only"), !l.long),
      opt("length", "long", t("Lungă: cu vechimea, graficul pe o oră și ora", "Long: with age, one-hour graph and clock"), l.long)))
    append(select("drop", t("Coboară bara", "Lower the bar"), *(0..5).map { opt("drop", "$it", "$it%", l.dropPct == it) }.toTypedArray()))
    append("<label class=\"check\"><input type=\"checkbox\" name=\"sound\" value=\"on\"${if (s.sound) " checked" else ""}>${t("Sunet la hipo", "Sound at hypo")}</label>")
    append("<button type=\"submit\">${t("Salvează", "Save")}</button></form></body></html>")
  }
}

/** Compară cheia din adresă fără să spună, prin timp, cât din ea s-a potrivit. */
fun keyMatches(given: String, key: String): Boolean =
  given.isNotEmpty() && MessageDigest.isEqual(given.toByteArray(Charsets.UTF_8), key.toByteArray(Charsets.UTF_8))
