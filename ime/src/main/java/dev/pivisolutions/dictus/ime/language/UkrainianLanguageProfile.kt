package dev.pivisolutions.dictus.ime.language

/** Ukrainian profile, ЙЦУКЕН keyboard. */
val ukrainianLanguageProfile = LanguageProfile(
    code = "uk",
    displayName = "Українська",
    shortCode = "UA",
    defaultLayout = KeyboardLayout.JCUKEN,
    spaceLabel = "пробіл",
    returnLabel = "ввід",
    dictionaryAssetName = "dict_uk.txt",
    nativeDictionaryAssetName = "uk_spellcheck.dict",
    supportsAutocorrect = true,
    autocorrectEnabledByDefault = true,
    overrides = mapOf(
        "шо" to "що",
        "незнаю" to "не знаю",
        "назащо" to "навіщо",
    ),
    accentMap = emptyMap(),
    longPressAccents = LongPressAccents.ukrainian,
    contractionPrefixes = emptyList(),
)
