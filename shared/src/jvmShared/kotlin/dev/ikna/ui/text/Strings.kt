package dev.ikna.ui.text

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

const val LANG_RU = "ru"
const val LANG_EN = "en"
const val LANG_PL = "pl"
const val LANG_ES = "es"
const val LANG_FR = "fr"
const val LANG_DE = "de"
const val LANG_PT = "pt"

/**
 * Interface text in seven languages.
 *
 * [lang] is snapshot state, so every composable that calls [t] redraws itself
 * when the language changes -- no activity restart, no configuration change.
 * A key that is missing from a translation falls back to English, and a key
 * that is missing everywhere returns itself, so a typo shows up as a visible
 * key instead of an empty screen.
 */
object S {
	var lang by mutableStateOf(LANG_RU)
		private set
	var pseudo by mutableStateOf(false)
		private set

	/** Accepts "system" or one of the supported ISO language codes. */
	fun apply(code: String, pseudoLocale: Boolean = false) {
		lang = resolve(code)
		pseudo = pseudoLocale
	}

	fun resolve(code: String): String {
		val raw = if (code == "system") {
			resolveSystemLanguage(
				display = Locale.getDefault(Locale.Category.DISPLAY),
				format = Locale.getDefault(Locale.Category.FORMAT),
				isWindows = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
			)
		} else {
			code
		}
		return uiLanguage(raw)?.code ?: LANG_EN
	}

	/**
	 * On Windows without an installed UI language pack for the user's chosen
	 * language, JVM's DISPLAY category stays stuck on the OS install language
	 * while FORMAT reflects the user's selected regional language.
	 */
	fun resolveSystemLanguage(
		display: Locale,
		format: Locale,
		isWindows: Boolean
	): String {
		if (isWindows && !format.language.equals(display.language, ignoreCase = true)) {
			uiLanguage(format.language)?.code?.let { return it }
		}
		return uiLanguage(display.language)?.code ?: LANG_EN
	}

	fun t(key: String): String {
		val table = uiLanguage(lang)?.strings ?: STRINGS_EN
		val text = table[key] ?: STRINGS_EN[key] ?: key
		return if (pseudo) pseudoLocalize(text) else text
	}
}

/**
 * Makes layout problems visible without changing card or deck content.
 * Leading and trailing whitespace stays outside the markers because a few
 * catalogue entries are sentence fragments joined to a number at the call site.
 */
fun pseudoLocalize(text: String): String {
	if (text.isBlank()) return text
	val leading = text.takeWhile { it.isWhitespace() }
	val trailing = text.takeLastWhile { it.isWhitespace() }
	val end = text.length - trailing.length
	val core = text.substring(leading.length, end)
	if (core.isEmpty()) return text
	val extra = ((core.length * 35 + 99) / 100).coerceAtLeast(2)
	return leading + "⟦ " + core + "·".repeat(extra) + " ⟧" + trailing
}
