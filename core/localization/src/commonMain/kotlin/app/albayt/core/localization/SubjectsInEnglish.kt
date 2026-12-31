package app.albayt.core.localization

/**
 * The words of the question subjects a house begins with (`firebase/functions/src/accounts/subjects.ts`), in English,
 * by their Arabic. The service keeps one set of words, the owners'; only the ones it came with are known here. A
 * subject an owner wrote is said as it was written, as all that a person writes is.
 */
internal val SubjectsInEnglish: Map<String, String> = mapOf(
    "شرح كلمات" to "Word meanings",
    "معنى كلمة في الآية" to "What a word in the ayah means",
    "آيات متصلة" to "Related ayahs",
    "آيات أخرى في معناها" to "Other ayahs close in meaning",
    "التلاوة" to "Recitation",
    "نطق أو وقف" to "Pronunciation or a stop",
)
