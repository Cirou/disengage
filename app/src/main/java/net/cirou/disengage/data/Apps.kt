package net.cirou.disengage.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class AppInfo(val pkg: String, val label: String, val icon: ImageBitmap, val suggested: Boolean)

object Apps {
    private const val ICON_PX = 144

    private val knownSocial = setOf(
        "com.instagram.android", "com.instagram.barcelona", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
        "com.facebook.katana", "com.facebook.lite", "com.twitter.android", "com.snapchat.android",
        "com.reddit.frontpage", "com.google.android.youtube", "com.pinterest", "com.linkedin.android",
        "com.bereal.ft", "tv.twitch.android.app", "com.tumblr", "xyz.blueskyweb.app", "org.joinmastodon.android",
    )

    /** App avviabili, escluse quelle che non devono mai restare bloccate. */
    suspend fun installed(context: Context): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val essential = essential(context)
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName !in essential }
            .map { info(pm, it) }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun find(context: Context, pkgs: Set<String>): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        pkgs.mapNotNull { pkg -> runCatching { info(pm, pm.getApplicationInfo(pkg, 0)) }.getOrNull() }
            .sortedBy { it.label.lowercase() }
    }

    fun isFromPlayStore(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.getInstallSourceInfo(context.packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(context.packageName)
        }
        installer == "com.android.vending"
    }.getOrDefault(false)

    private fun info(pm: PackageManager, app: ApplicationInfo) = AppInfo(
        pkg = app.packageName,
        label = pm.getApplicationLabel(app).toString(),
        icon = pm.getApplicationIcon(app).toBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).asImageBitmap(),
        suggested = app.packageName in knownSocial || app.category == ApplicationInfo.CATEGORY_SOCIAL,
    )

    /** Launcher, telefono e impostazioni. */
    private fun essential(context: Context): Set<String> {
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            Intent(Intent.ACTION_DIAL),
            Intent(Settings.ACTION_SETTINGS),
        )
        return intents.flatMap { context.packageManager.queryIntentActivities(it, 0) }
            .map { it.activityInfo.packageName }
            .toSet() + context.packageName
    }
}
