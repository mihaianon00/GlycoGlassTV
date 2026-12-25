// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupTest {
  @Test fun saves_a_mmol_setup_with_commas() {
    val f = parseForm("site=ns.exemplu.ro%2F%3Ftoken%3Dtv-1&unit=mmol&lo=3%2C9&hi=10%2C0&mode=outside&sound=on&style=glass&size=l&length=long&drop=2")
    val s = (applyForm(TvSettings(), f) as SetupResult.Saved).s
    assertEquals(Site("https://ns.exemplu.ro", "tv-1"), s.site); assertEquals(70, s.look.lo); assertEquals(180, s.look.hi)
    assertTrue(s.look.mmol); assertEquals(PillMode.OutsideTarget, s.look.mode); assertTrue(s.sound)
    assertEquals(BarStyle.Glass, s.look.style); assertEquals(BarSize.Large, s.look.size); assertTrue(s.look.long); assertEquals(2, s.look.dropPct)
  }

  @Test fun bar_defaults_and_drop_limit() {
    val s = (applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mg&lo=70&hi=180&mode=always")) as SetupResult.Saved).s
    assertEquals(Look(), s.look.copy(ro = true))
    assertEquals(SetupResult.Wrong("drop"), applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mg&lo=70&hi=180&mode=always&drop=9")))
  }

  @Test fun refuses_reversed_target_and_bad_address() {
    assertEquals(SetupResult.Wrong("hi"), applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mg&lo=180&hi=70&mode=always")))
    assertEquals(SetupResult.Wrong("site"), applyForm(TvSettings(), parseForm("site=nu+e&unit=mg&lo=70&hi=180&mode=always")))
    assertEquals(SetupResult.Wrong("lo"), applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mg&lo=20&hi=180&mode=always")))
  }

  @Test fun empty_secret_keeps_the_old_one_and_sound_off_when_unticked() {
    val s = (applyForm(TvSettings(secret = "vechi"), parseForm("site=ns.exemplu.ro&secret=&unit=mg&lo=70&hi=180&mode=always")) as SetupResult.Saved).s
    assertEquals("vechi", s.secret); assertFalse(s.sound)
  }

  @Test fun page_escapes_what_it_shows() {
    assertFalse(setupPage(TvSettings(site = Site("https://a.ro", "<b>")), true, false).contains("<b>"))
  }

  @Test fun page_never_shows_the_secret_and_shows_the_target_in_the_chosen_unit() {
    val p = setupPage(TvSettings(site = Site("https://a.ro", null), secret = "taina-mea", look = Look(mmol = true)), true, false)
    assertFalse(p.contains("taina-mea"))
    assertTrue(p.contains("value=\"3,9\"")); assertTrue(p.contains("value=\"10,0\""))
  }

  @Test fun page_never_shows_the_token_and_saving_without_it_keeps_it() {
    val old = TvSettings(site = Site("https://ns.exemplu.ro", "tv-secret-1"))
    assertFalse(setupPage(old, true, false).contains("tv-secret-1"))
    val s = (applyForm(old, parseForm("site=https%3A%2F%2Fns.exemplu.ro&unit=mg&lo=70&hi=180&mode=always")) as SetupResult.Saved).s
    assertEquals(Site("https://ns.exemplu.ro", "tv-secret-1"), s.site)
    val other = (applyForm(old, parseForm("site=alt.exemplu.ro&unit=mg&lo=70&hi=180&mode=always")) as SetupResult.Saved).s
    assertEquals(Site("https://alt.exemplu.ro", null), other.site)
  }

    @Test fun own_very_high_threshold_from_the_phone() {
    val s = (applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mg&lo=80&hi=170&veryhigh=230&mode=always")) as SetupResult.Saved).s
    assertEquals(80, s.look.lo); assertEquals(170, s.look.hi); assertEquals(230, s.look.veryHigh)
    assertEquals(250, (applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mg&lo=70&hi=180&mode=always")) as SetupResult.Saved).s.look.veryHigh)
    assertEquals(SetupResult.Wrong("veryhigh"), applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mg&lo=70&hi=180&veryhigh=150&mode=always")))
    val m = (applyForm(TvSettings(), parseForm("site=ns.exemplu.ro&unit=mmol&lo=3%2C9&hi=10%2C0&veryhigh=13%2C9&mode=always")) as SetupResult.Saved).s
    assertEquals(250, m.look.veryHigh)
    assertTrue(setupPage(m, true, false).contains("value=\"13,9\""))
  }

    @Test fun key_check() {
    assertTrue(keyMatches("abc", "abc")); assertFalse(keyMatches("abd", "abc")); assertFalse(keyMatches("", "abc"))
  }
}
