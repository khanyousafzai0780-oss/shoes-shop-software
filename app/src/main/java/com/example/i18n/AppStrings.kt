package com.example.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import org.json.JSONObject

enum class AppLanguage(val code: String, val localeTag: String) {
    ENGLISH("en", "en-PK"),
    URDU("ur", "ur-PK");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

class AppStrings(
    val language: AppLanguage,
    private val map: Map<String, String>
) {
    operator fun get(key: String): String = map[key] ?: key

    companion object {
        fun load(context: Context, language: AppLanguage): AppStrings {
            val resId = if (language == AppLanguage.URDU) R.raw.ur else R.raw.en
            val parsed = runCatching {
                context.resources.openRawResource(resId).bufferedReader().use { reader ->
                    val json = JSONObject(reader.readText())
                    val result = HashMap<String, String>()
                    json.keys().forEach { k ->
                        result[k] = json.optString(k, k)
                    }
                    result
                }
            }.getOrElse { emptyMap() }
            return AppStrings(language, parsed)
        }
    }
}

val LocalAppStrings = staticCompositionLocalOf {
    AppStrings(AppLanguage.ENGLISH, emptyMap())
}

val LocalUseUrduDigits = staticCompositionLocalOf { false }
