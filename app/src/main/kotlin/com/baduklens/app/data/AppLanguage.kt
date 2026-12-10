package com.baduklens.app.data

import java.util.Locale

/**
 * The languages the user can choose on the Settings screen.
 *
 * [tag] names the language the way Android does ("es", "ko"); its texts are in
 * `res/values-<tag>/` (English, the fallback for every other language, is in `res/values/`).
 * [ownName] is the language's name in that language, so that everybody finds their own in the list.
 *
 * To add a language see docs/ARCHITECTURE.md, "Adding a language".
 */
enum class AppLanguage(val tag: String?, val ownName: String?) {
    /** The phone's language; English if the app is not translated into it. */
    SYSTEM(null, null),
    ENGLISH("en-US", "English"),
    SPANISH("es", "Español"),
    KOREAN("ko", "한국어"),
    ;

    /** The locale to show the app in. `null` = the phone decides. */
    val locale: Locale?
        get() = tag?.let(Locale::forLanguageTag)
}
