// SPDX-License-Identifier: GPL-3.0-only
package io.github.mihaianon00.glycoglass.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** După repornirea televizorului, bara revine singură. */
class BootReceiver : BroadcastReceiver() {
  override fun onReceive(c: Context, i: Intent) {
    // după repornire și după fiecare actualizare a aplicației
    if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) PillService.start(c)
  }
}
