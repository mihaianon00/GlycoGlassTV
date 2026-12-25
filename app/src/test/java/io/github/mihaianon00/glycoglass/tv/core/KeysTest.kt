// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeysTest {
  // Codurile Android ale butoanelor (android.view.KeyEvent): DPAD_CENTER 23, ENTER 66, BACK 4, DPAD_UP 19, MEDIA_PLAY_PAUSE 85,
  // VOLUME_UP 24, VOLUME_DOWN 25, VOLUME_MUTE 164.
  @Test fun any_button_stops_the_alarm_and_gives_the_remote_back() {
    for (k in listOf(23, 66, 4, 19, 85)) assertTrue("$k", stopsAlarm(k))
  }

  @Test fun volume_buttons_always_go_to_the_tv() {
    for (k in listOf(24, 25, 164)) assertFalse("$k", stopsAlarm(k))
  }
}
