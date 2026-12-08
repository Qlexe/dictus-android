package dev.pivisolutions.dictus.ime.language

/** Canonical set of keyboard languages. ASR language selection remains independent. */
enum class SupportedLanguage(
    val code: String,
    val profile: LanguageProfile,
) {
    ENGLISH("en", englishLanguageProfile),
    UKRAINIAN("uk", ukrainianLanguageProfile),
    RUSSIAN("ru", russianLanguageProfile),
    ;

    /** Toolbar order is the canonical registry order and wraps at the end. */
    fun next(): SupportedLanguage = entries[(ordinal + 1) % entries.size]

    /** The registry order walked backwards, wrapping at the start. */
    fun previous(): SupportedLanguage = entries[(ordinal - 1 + entries.size) % entries.size]

    companion object {
        fun fromCodeOrDefault(code: String?): SupportedLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}
