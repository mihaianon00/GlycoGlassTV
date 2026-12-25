// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class ScenesTest {
  private fun pixels(s: Scene, t: Float, w: Int = 192, h: Int = 108): IntArray {
    val d = AwtDraw(w, h)
    drawScene(s, d, t)
    return d.image.getRGB(0, 0, w, h, null, 0, w)
  }

  @Test fun every_scene_covers_the_whole_screen() {
    for (s in Scene.entries) {
      val p = pixels(s, 0f)
      assertEquals(s.name, 0, p.count { (it ushr 24) != 0xFF })   // niciun punct transparent
      assertTrue(s.name, p.toSet().size > 200)                     // nu e o singură culoare
    }
  }

  @Test fun every_scene_moves_over_time() {
    for (s in Scene.entries) {
      val a = pixels(s, 0f, 480, 270)
      val b = pixels(s, 40f, 480, 270)
      assertTrue(s.name, a.indices.count { a[it] != b[it] } > 100)
    }
  }

  @Test fun scenes_are_different_pictures() {
    val all = Scene.entries.map { pixels(it, 0f) }
    for (i in all.indices) for (j in i + 1 until all.size) assertTrue("$i-$j", all[i].indices.count { all[i][it] != all[j][it] } > all[i].size / 2)
  }

  /** Pozele fundalurilor, numai la cerere: GG_SHOTS=<dosar>. */
  @Test fun pictures_on_request() {
    val dir = System.getenv("GG_SHOTS") ?: return
    File(dir).mkdirs()
    for (s in Scene.entries) {
      val d = AwtDraw(1920, 1080)
      drawScene(s, d, 12f)
      ImageIO.write(d.image, "png", File(dir, "fundal-${s.name.lowercase()}.png"))
    }
  }
}
