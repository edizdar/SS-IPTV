package tr.dizdar.ssiptv.ui

import android.content.Context
import java.util.Locale

enum class AppLanguage(val code: String) {
    TR("TR"),
    EN("EN");

    companion object {
        private const val PREFS_NAME = "ssiptv_ui_prefs"
        private const val KEY_LANG = "ui_language"

        fun current(context: Context): AppLanguage {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_LANG, null)
            if (saved != null) {
                return entries.firstOrNull { it.code == saved } ?: EN
            }
            return if (Locale.getDefault().language.equals("tr", ignoreCase = true)) TR else EN
        }

        fun save(context: Context, lang: AppLanguage) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANG, lang.code)
                .apply()
        }
    }
}
