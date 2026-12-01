package com.mdmesh.agent.ui

import android.content.Intent
import android.content.pm.PackageManager

/** How the kiosk opens an app. The grid shows only apps this opens, so a cell never does nothing. */
object KioskLaunch {

    /**
     * How [pkg] is opened: its launcher entry, else its Leanback (TV) entry. The kiosk configuration names no
     * explicit activity, so these are all there is to try.
     */
    fun launchIntentFor(pm: PackageManager, pkg: String): Intent? =
        pm.getLaunchIntentForPackage(pkg) ?: pm.getLeanbackLaunchIntentForPackage(pkg)

    /** [pkg] is installed, enabled and has an entry the kiosk can open. */
    fun opensFromKiosk(pm: PackageManager, pkg: String): Boolean = launchIntentFor(pm, pkg) != null
}
