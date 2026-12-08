package dev.ikna

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import dev.ikna.data.prefs.DEFAULT_PALETTE_ID

/**
 * Switches Android's active launcher <activity-alias> to match the chosen app-icon palette.
 *
 * Called from [MainActivity.onStop] (when the app leaves the foreground) rather than inline on
 * settings taps so OEM launchers do not dismiss the activity while the user is browsing Look.
 */
object AndroidAppIconManager {

    internal val ALIAS_BY_PALETTE_ID: Map<String, String> = linkedMapOf(
        "neutral" to "dev.ikna.LauncherNeutral",
        "ink" to "dev.ikna.LauncherInk",
        "library" to "dev.ikna.LauncherLibrary",
        "ember" to "dev.ikna.LauncherEmber",
        "plum" to "dev.ikna.LauncherPlum",
        "rose" to "dev.ikna.LauncherRose",
        "frost" to "dev.ikna.LauncherFrost",
        "phosphor" to "dev.ikna.LauncherPhosphor",
        "zero" to "dev.ikna.LauncherZero",
        "ultraviolet" to "dev.ikna.LauncherUltraviolet",
        "lagoon" to "dev.ikna.LauncherLagoon",
        "cobalt" to "dev.ikna.LauncherCobalt"
    )

    fun aliasClassName(paletteId: String): String =
        ALIAS_BY_PALETTE_ID[paletteId] ?: ALIAS_BY_PALETTE_ID.getValue(DEFAULT_PALETTE_ID)

    fun applyIfNeeded(context: Context, paletteId: String) {
        val targetClass = aliasClassName(paletteId)
        val pm = context.packageManager
        val pkg = context.packageName

        val targetComponent = ComponentName(pkg, targetClass)
        val alreadyMatches = ALIAS_BY_PALETTE_ID.values.all { cls ->
            val state = pm.getComponentEnabledSetting(ComponentName(pkg, cls))
            val isEnabled = when (state) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                else -> cls == aliasClassName(DEFAULT_PALETTE_ID)
            }
            if (cls == targetClass) isEnabled else !isEnabled
        }
        if (alreadyMatches) return

        // Always enable the destination alias BEFORE disabling others so the launcher
        // never observes zero enabled launcher entries.
        runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            ALIAS_BY_PALETTE_ID.values.forEach { cls ->
                if (cls != targetClass) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, cls),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
