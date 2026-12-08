package dev.pivisolutions.dictus.ime.language

/** Russian profile, ЙЦУКЕН keyboard. */
val russianLanguageProfile = LanguageProfile(
    code = "ru",
    displayName = "Русский",
    shortCode = "RU",
    defaultLayout = KeyboardLayout.JCUKEN,
    spaceLabel = "пробел",
    returnLabel = "ввод",
    dictionaryAssetName = "dict_ru.txt",
    nativeDictionaryAssetName = "ru_spellcheck.dict",
    supportsAutocorrect = true,
    autocorrectEnabledByDefault = true,
    overrides = mapOf(
        "щас" to "сейчас",
        "незнаю" to "не знаю",
        "вобщем" to "в общем",
        "также" to "так же",
    ),
    accentMap = emptyMap(),
    longPressAccents = LongPressAccents.russian,
    contractionPrefixes = emptyList(),
)
