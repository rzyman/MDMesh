package com.mdmesh.agent

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import org.robolectric.Shadows.shadowOf

/** Installs [pkg] on Robolectric's PackageManager with an icon and, when [launchable], a launcher entry. */
fun installTestPackage(context: Context, pkg: String, launchable: Boolean = true) {
    val pm = shadowOf(context.packageManager)
    val ai = ApplicationInfo().apply {
        packageName = pkg
        nonLocalizedLabel = pkg.substringAfterLast('.')
        flags = 0
    }
    pm.installPackage(PackageInfo().apply { packageName = pkg; applicationInfo = ai })
    pm.setApplicationIcon(pkg, BitmapDrawable(context.resources, Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)))
    if (launchable) addTestEntry(context, pkg, Intent.CATEGORY_LAUNCHER)
}

/** Gives installed [pkg] a Leanback (TV) launcher entry. */
fun addLeanbackEntry(context: Context, pkg: String) = addTestEntry(context, pkg, Intent.CATEGORY_LEANBACK_LAUNCHER)

private fun addTestEntry(context: Context, pkg: String, category: String) {
    val ai = ApplicationInfo().apply { packageName = pkg }
    val ri = ResolveInfo().apply {
        activityInfo = ActivityInfo().apply {
            packageName = pkg; name = "$pkg.Main"; applicationInfo = ai; exported = true
        }
    }
    val main = Intent(Intent.ACTION_MAIN).addCategory(category).setPackage(pkg)
    shadowOf(context.packageManager).addResolveInfoForIntent(main, ri)
}
