// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import io.github.mihaianon00.glycoglass.tv.core.beepSamples

/** Semnalul de hipo, pe canalul de alarmă, ca să se audă și peste film. */
class Beeper {
  private val rate = 48_000
  private val samples = beepSamples(rate)
  private val main = Handler(Looper.getMainLooper())

  fun play() {
    val t = try {
      AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(samples.size * 2)
        .build()
    } catch (_: Exception) { return }
    try {
      t.write(samples, 0, samples.size)
      t.play()
    } catch (_: Exception) { t.release(); return }
    main.postDelayed({ t.release() }, samples.size * 1000L / rate + 300)
  }
}
