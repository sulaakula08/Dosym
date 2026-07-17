package kz.dosym.voice

import org.json.JSONObject

/**
 * Decides whether a Vosk result is really the wake word.
 *
 * Every rule here was measured against synthesized speech rather than guessed;
 * the naive version (substring "досым" on partial results) fired on ordinary
 * sentences like "надо купить хлеб и молоко".
 *
 * Kept free of Android types so it can be exercised directly.
 */
object WakeWordDetector {

    /** Phrases that should open Досым. */
    val targets = setOf("привет досым", "сәлем досым")

    /**
     * Decoys. A restricted grammar forces every utterance onto its closest entry,
     * so without somewhere else to land, "Привет, я дома" was recognised as
     * "привет досым" with full confidence — a threshold could not separate them.
     * Giving common lookalikes their own slot dropped false positives to zero.
     */
    private val decoys = listOf(
        "привет я дома",
        "привет как дела",
        "привет мама",
        "привет друг",
        "до свидания",
        "мой досым",
        "досым деген",
        "хлеб и молоко",
    )

    /** Vosk grammar JSON: targets, decoys, and the catch-all. */
    fun grammar(): String =
        (targets + decoys + "[unk]").joinToString(
            prefix = "[",
            postfix = "]",
            separator = ", ",
        ) { "\"$it\"" }

    /**
     * Minimum per-word confidence to accept.
     *
     * Measured: genuine wake phrases scored 1.00, while speech misheard as the
     * wake phrase scored 0.51. 0.7 sits in the gap.
     */
    const val MIN_CONFIDENCE = 0.7

    /**
     * @param json a Vosk **final** result (Result()/FinalResult()) with word info.
     *   Partial results are deliberately unsupported: they carry no confidence and
     *   surface transient garbage mid-utterance.
     * @return true when the utterance is the wake word.
     */
    fun isWakeWord(json: String?): Boolean {
        if (json.isNullOrBlank()) return false
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return false

        val text = obj.optString("text").trim().lowercase()
        // Exact phrase only — a substring test matched any sentence containing
        // a word that happened to decode as "досым".
        if (text !in targets) return false

        val words = obj.optJSONArray("result") ?: return false
        if (words.length() == 0) return false

        var minConf = 1.0
        for (i in 0 until words.length()) {
            val conf = words.optJSONObject(i)?.optDouble("conf", 0.0) ?: 0.0
            if (conf < minConf) minConf = conf
        }
        return minConf >= MIN_CONFIDENCE
    }
}
