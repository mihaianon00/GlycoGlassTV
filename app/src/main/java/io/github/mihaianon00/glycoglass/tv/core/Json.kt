// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

// Un cititor JSON mic, al nostru: org.json din Android nu merge în probele de pe laptop.
sealed class Js {
  data class Obj(val m: Map<String, Js>) : Js()
  data class Arr(val v: List<Js>) : Js()
  data class Str(val s: String) : Js()
  data class Num(val d: Double) : Js()
  data class Bool(val b: Boolean) : Js()
  object Null : Js()
}

/** null dacă textul nu e JSON întreg și corect. */
fun parseJson(text: String): Js? {
  val p = JsonReader(text)
  return try {
    val v = p.value()
    p.space()
    if (p.i == text.length) v else null
  } catch (_: IllegalArgumentException) {
    null
  }
}

private class JsonReader(val t: String) {
  var i = 0
  private var depth = 0

  fun space() { while (i < t.length && t[i].isWhitespace()) i++ }

  private fun fail(): Nothing = throw IllegalArgumentException("json")

  private fun peek(): Char { space(); if (i >= t.length) fail(); return t[i] }

  fun value(): Js = when (peek()) {
    '{' -> obj()
    '[' -> arr()
    '"' -> Js.Str(str())
    't' -> word("true", Js.Bool(true))
    'f' -> word("false", Js.Bool(false))
    'n' -> word("null", Js.Null)
    else -> num()
  }

  private fun word(w: String, v: Js): Js { if (!t.startsWith(w, i)) fail(); i += w.length; return v }

  private fun obj(): Js {
    if (++depth > 64) fail()
    i++
    val m = LinkedHashMap<String, Js>()
    if (peek() == '}') { i++; depth--; return Js.Obj(m) }
    while (true) {
      if (peek() != '"') fail()
      val k = str()
      if (peek() != ':') fail()
      i++
      m[k] = value()
      when (peek()) { ',' -> i++; '}' -> { i++; depth--; return Js.Obj(m) } else -> fail() }
    }
  }

  private fun arr(): Js {
    if (++depth > 64) fail()
    i++
    val v = ArrayList<Js>()
    if (peek() == ']') { i++; depth--; return Js.Arr(v) }
    while (true) {
      v.add(value())
      when (peek()) { ',' -> i++; ']' -> { i++; depth--; return Js.Arr(v) } else -> fail() }
    }
  }

  private fun str(): String {
    i++
    val b = StringBuilder()
    while (true) {
      if (i >= t.length) fail()
      val c = t[i++]
      when (c) {
        '"' -> return b.toString()
        '\\' -> {
          if (i >= t.length) fail()
          when (val e = t[i++]) {
            '"', '\\', '/' -> b.append(e)
            'b' -> b.append('\b'); 'f' -> b.append('\u000C'); 'n' -> b.append('\n'); 'r' -> b.append('\r'); 't' -> b.append('\t')
            'u' -> { if (i + 4 > t.length) fail(); b.append(t.substring(i, i + 4).toIntOrNull(16)?.toChar() ?: fail()); i += 4 }
            else -> fail()
          }
        }
        else -> b.append(c)
      }
    }
  }

  private fun num(): Js {
    val s = i
    while (i < t.length && (t[i].isDigit() || t[i] in "+-.eE")) i++
    return Js.Num(t.substring(s, i).toDoubleOrNull() ?: fail())
  }
}
