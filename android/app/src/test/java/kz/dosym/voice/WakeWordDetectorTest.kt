package kz.dosym.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fixtures are verbatim Vosk output, captured by running the real Kazakh model
 * over synthesized speech — not hand-written JSON. Each case corresponds to a
 * way the detector actually failed before.
 */
class WakeWordDetectorTest {

    /** "Привет Досым", ru-RU female voice. Both words at full confidence. */
    private val realWake = """
        {"result": [
          {"conf": 1.0, "end": 0.63, "start": 0.21, "word": "привет"},
          {"conf": 1.0, "end": 1.2, "start": 0.66, "word": "досым"}],
         "text": "привет досым"}
    """.trimIndent()

    /**
     * "Сегодня хорошая погода, надо купить хлеб и молоко" — the decoys absorb it,
     * so it no longer collapses onto the wake phrase.
     */
    private val ordinarySpeech = """
        {"result": [
          {"conf": 1.0, "end": 0.72, "start": 0.24, "word": "свидания"},
          {"conf": 0.906822, "end": 1.5, "start": 1.17, "word": "привет"},
          {"conf": 0.620737, "end": 2.22, "start": 2.01, "word": "друг"},
          {"conf": 1.0, "end": 2.85, "start": 2.52, "word": "хлеб"},
          {"conf": 1.0, "end": 2.97, "start": 2.88, "word": "и"},
          {"conf": 1.0, "end": 3.45, "start": 2.97, "word": "молоко"}],
         "text": "свидания привет друг хлеб и молоко"}
    """.trimIndent()

    /** Shape seen before decoys existed: right text, but low confidence. */
    private val lowConfidenceMishearing = """
        {"result": [
          {"conf": 0.51, "end": 0.7, "start": 0.2, "word": "привет"},
          {"conf": 0.75, "end": 1.3, "start": 0.7, "word": "досым"}],
         "text": "привет досым"}
    """.trimIndent()

    private val kazakhWake = """
        {"result": [
          {"conf": 1.0, "end": 0.6, "start": 0.2, "word": "сәлем"},
          {"conf": 1.0, "end": 1.1, "start": 0.6, "word": "досым"}],
         "text": "сәлем досым"}
    """.trimIndent()

    @Test
    fun `accepts a genuine russian wake phrase`() {
        assertTrue(WakeWordDetector.isWakeWord(realWake))
    }

    @Test
    fun `accepts the kazakh wake phrase`() {
        assertTrue(WakeWordDetector.isWakeWord(kazakhWake))
    }

    @Test
    fun `ignores ordinary speech that merely contains dosym-like words`() {
        assertFalse(WakeWordDetector.isWakeWord(ordinarySpeech))
    }

    @Test
    fun `rejects the right words at low confidence`() {
        // This is the "Привет, я дома" failure: correct text, poor scores.
        assertFalse(WakeWordDetector.isWakeWord(lowConfidenceMishearing))
    }

    @Test
    fun `rejects results without word-level confidence`() {
        // A recognizer built without setWords(true) returns no "result" array;
        // accepting it would silently disable the confidence gate.
        assertFalse(WakeWordDetector.isWakeWord("""{"text": "привет досым"}"""))
    }

    @Test
    fun `rejects partial results`() {
        // Partials carry no confidence and flicker mid-utterance.
        assertFalse(WakeWordDetector.isWakeWord("""{"partial": "привет досым"}"""))
    }

    @Test
    fun `survives junk input`() {
        assertFalse(WakeWordDetector.isWakeWord(null))
        assertFalse(WakeWordDetector.isWakeWord(""))
        assertFalse(WakeWordDetector.isWakeWord("not json at all"))
        assertFalse(WakeWordDetector.isWakeWord("""{"text": ""}"""))
    }

    @Test
    fun `grammar contains targets, decoys and the catch-all`() {
        val g = WakeWordDetector.grammar()
        assertTrue(g.contains("привет досым"))
        assertTrue(g.contains("сәлем досым"))
        // Without a decoy for it, "Привет, я дома" was accepted at conf 1.00.
        assertTrue(g.contains("привет я дома"))
        assertTrue(g.contains("[unk]"))
    }
}
