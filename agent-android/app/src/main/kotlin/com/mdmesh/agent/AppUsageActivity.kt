package com.mdmesh.agent

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.lifecycle.lifecycleScope
import com.mdmesh.agent.ui.KioskApp
import com.mdmesh.agent.ui.KioskAppLoader
import com.mdmesh.agent.ui.KioskPalette
import com.mdmesh.agent.ui.KioskViews
import com.mdmesh.agent.ui.SystemBars
import com.mdmesh.agent.ui.outlinedButton
import com.mdmesh.core.usage.AppUsageLine
import com.mdmesh.core.usage.AppUsageSource
import com.mdmesh.core.usage.AppUsageSummary
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

/**
 * The kiosk's App usage list, opened from the grid's clock button: each app's time on screen today and over the last
 * seven days, the most used today first, in the kiosk's colours. Lock task allows it: the agent's own package is
 * always on the kiosk's list.
 */
@AndroidEntryPoint
class AppUsageActivity : ComponentActivity() {

    @Inject lateinit var appUsage: AppUsageSource

    private val apps by lazy { KioskAppLoader(this) }
    private lateinit var views: KioskViews
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val palette = KioskPalette.of(intent.colorOrNull(EXTRA_BACKGROUND), intent.colorOrNull(EXTRA_TEXT))
        views = KioskViews(this, palette)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(views.gutter, views.dp(SPACE_24), views.gutter, views.dp(SPACE_24))
            addView(views.text(getString(R.string.app_usage_title), TITLE_SP, palette.text, medium = true))
            addView(views.text(getString(R.string.app_usage_subtitle), SMALL_SP, palette.secondary).spaced(SPACE_4))
            addView(list.spaced(SPACE_16))
            addView(
                views.outlinedButton(getString(R.string.app_usage_close)).apply { setOnClickListener { finish() } }
                    .spaced(SPACE_24),
            )
        }
        val root = ScrollView(this).apply {
            setBackgroundColor(palette.background)
            addView(column)
        }
        setContentView(root)
        SystemBars.fit(this, root, palette.background)
    }

    /** Read again on every visit: the times grow while the phone is used. */
    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { showLines() }
    }

    private suspend fun showLines() {
        val lines = withContext(Dispatchers.IO) {
            AppUsageSummary.perApp(appUsage.foregroundTimeLastWeek(), LocalDate.now().toString())
        }
        val installed = apps.loadInstalled(lines.map { it.packageName }).associateBy { it.packageName }
        list.removeAllViews()
        if (lines.isEmpty()) {
            val why = if (appUsage.usageAccessGranted()) R.string.app_usage_empty else R.string.app_usage_no_access
            list.addView(views.emptyNotice(getString(why)))
            return
        }
        lines.forEach { list.addView(line(it, installed[it.packageName])) }
    }

    /** One app: its icon, name, and today's and the week's time; one TalkBack stop. */
    private fun line(line: AppUsageLine, app: KioskApp?): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = views.dp(ROW_MIN_DP)
        setPadding(0, views.dp(SPACE_8), 0, views.dp(SPACE_8))
        app?.let {
            addView(
                ImageView(context).apply {
                    // A copy: the loader's cached Drawable is never attached to a view.
                    setImageDrawable(it.icon.constantState?.newDrawable(resources)?.mutate() ?: it.icon)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    layoutParams = LinearLayout.LayoutParams(views.dp(ICON_DP), views.dp(ICON_DP)).apply {
                        marginEnd = views.dp(SPACE_16)
                    }
                },
            )
        }
        val name = app?.label ?: line.packageName
        val times = getString(R.string.app_usage_times, duration(line.todaySeconds), duration(line.weekSeconds))
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                addView(views.text(name, BODY_SP, views.palette.text, medium = true))
                addView(views.text(times, SMALL_SP, views.palette.secondary))
            },
        )
        contentDescription = "$name, $times"
        ViewCompat.setScreenReaderFocusable(this, true)
    }

    private fun duration(seconds: Long): String {
        val minutes = seconds / SECONDS_PER_MINUTE
        val hours = minutes / MINUTES_PER_HOUR
        return if (hours > 0) {
            getString(R.string.app_usage_hours_minutes, hours, minutes % MINUTES_PER_HOUR)
        } else {
            getString(R.string.app_usage_minutes, minutes)
        }
    }

    private fun <T : View> T.spaced(topDp: Int): T = apply {
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = views.dp(topDp) }
    }

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        private const val EXTRA_BACKGROUND = "background"
        private const val EXTRA_TEXT = "text"
        private const val TITLE_SP = 22f
        private const val BODY_SP = 16f
        private const val SMALL_SP = 14f
        private const val ICON_DP = 40
        private const val ROW_MIN_DP = 56
        private const val SPACE_4 = 4
        private const val SPACE_8 = 8
        private const val SPACE_16 = 16
        private const val SPACE_24 = 24
        private const val SECONDS_PER_MINUTE = 60L
        private const val MINUTES_PER_HOUR = 60L

        /** Opens the list in the kiosk's colours ([KioskPalette.background] and [KioskPalette.text]). */
        fun intent(context: Context, palette: KioskPalette?): Intent =
            Intent(context, AppUsageActivity::class.java).apply {
                palette?.let {
                    putExtra(EXTRA_BACKGROUND, it.background)
                    putExtra(EXTRA_TEXT, it.text)
                }
            }

        private fun Intent.colorOrNull(key: String): Int? = if (hasExtra(key)) getIntExtra(key, 0) else null
    }
}
