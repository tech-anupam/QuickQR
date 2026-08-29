package dev.quickqr.anupam.feature.settings

import android.content.Context
import android.content.SharedPreferences

class SettingsPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("quickqr_prefs", Context.MODE_PRIVATE)

    var themeMode: String
        get() = prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
        set(value) = prefs.edit().putString("theme_mode", value).apply()

    var defaultExportFormat: String
        get() = prefs.getString("default_export_format", "PNG") ?: "PNG"
        set(value) = prefs.edit().putString("default_export_format", value).apply()

    var highErrorCorrectionDefault: Boolean
        get() = prefs.getBoolean("high_ec_default", true)
        set(value) = prefs.edit().putBoolean("high_ec_default", value).apply()
}
