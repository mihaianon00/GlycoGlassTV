// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.os.Handler
import android.os.Looper
import io.github.mihaianon00.glycoglass.tv.core.Reading

enum class FetchStatus { Ok, Denied, Offline, Bad, NotSet }

/** Ce s-a citit ultima dată, ținut în memorie pentru bară, screensaver și ecranul aplicației. */
object Store {
  @Volatile var readings: List<Reading> = emptyList(); private set
  @Volatile var status: FetchStatus = FetchStatus.NotSet; private set
  @Volatile var lastOkMs: Long = 0; private set
  /** Până când arată bara „Probă alarmă” (62, roșu). 0 = nu e probă. */
  @Volatile var trialUntilMs: Long = 0
    set(v) { field = v; changed() }

  /** Screensaverul pornit din meniu: bara de sus se ascunde, ca în screensaverul adevărat. */
  /** Numai în varianta de prezentare: valoarea inventată de la final. */
  @Volatile var demoMg: Int = 104

  @Volatile var screensaverShown: Boolean = false
    set(v) { field = v; changed() }

  private val main = Handler(Looper.getMainLooper())
  private val listeners = LinkedHashSet<() -> Unit>()

  /** O citire nouă. La eroare valorile vechi rămân, iar vechimea lor crește singură. */
  fun update(status: FetchStatus, fresh: List<Reading>?, nowMs: Long) {
    this.status = status
    if (status == FetchStatus.Ok && fresh != null) { readings = fresh; lastOkMs = nowMs }
    if (status == FetchStatus.NotSet) readings = emptyList()
    changed()
  }

  /** Ascultătorii se cheamă pe firul principal; întoarce funcția care îl scoate. */
  fun listen(l: () -> Unit): () -> Unit {
    main.post { listeners += l }
    return { main.post { listeners -= l } }
  }

  private fun changed() { main.post { for (l in listeners.toList()) l() } }
}
