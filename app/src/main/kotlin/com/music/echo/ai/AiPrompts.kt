package echo.music.iad1tya.ai

/** Structured prompt payload passed to [AiClient]. */
data class AiPromptPayload(
  val system: String,
  val user: String,
  val maxTokens: Int = 360,
  val temperature: Double = 0.4,
)

/** Clean, deterministic JSON prompt builders for optional Music AI features. */
object AiPrompts {
  fun connectionTest(): AiPromptPayload =
    AiPromptPayload(
      system = "You are a connectivity check endpoint. Respond concisely.",
      user = "Reply with OK.",
      maxTokens = 8,
      temperature = 0.0,
    )

  fun songMeaning(
    title: String,
    artist: String,
    album: String? = null,
    targetLanguage: String = "en",
  ): AiPromptPayload {
    val albumPart = album?.takeIf { it.isNotBlank() }?.let { " from album \"$it\"" }.orEmpty()
    return AiPromptPayload(
      system =
        "You are a concise music historian. Return ONLY valid JSON with no markdown fences: " +
          "{\"summary\":\"2-3 clear sentences explaining the song's meaning and story\"," +
          "\"mood\":\"1-2 words\",\"themes\":[\"short theme\",\"short theme\"]}. " +
          "Write in language code \"$targetLanguage\". Do not fabricate chart numbers.",
      user = "Explain the song \"$title\" by \"$artist\"$albumPart.",
      maxTokens = 320,
      temperature = 0.35,
    )
  }

  fun moodQueue(
    prompt: String,
    seedArtists: List<String> = emptyList(),
    count: Int = 8,
  ): AiPromptPayload {
    val safeCount = count.coerceIn(3, 15)
    val hints =
      seedArtists
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .take(5)
        .joinToString(", ")
    val hintsLine = if (hints.isNotEmpty()) "\nTaste hints (optional): $hints." else ""
    return AiPromptPayload(
      system =
        "You curate music search queries for a streaming app. Return ONLY valid JSON with no " +
          "markdown fences: {\"moodLabel\":\"2-4 word vibe title\"," +
          "\"queries\":[\"Song Title Artist Name\", ...]}. Provide exactly $safeCount real, " +
          "playable tracks that fit the requested mood or activity.",
      user = "Vibe request: \"$prompt\".$hintsLine",
      maxTokens = 420,
      temperature = 0.65,
    )
  }

  fun translateLines(
    lines: List<String>,
    targetLanguage: String,
    mode: String = "Literal",
  ): AiPromptPayload {
    val numbered =
      lines.mapIndexed { idx, line -> "${idx + 1}. $line" }.joinToString(separator = "\n")
    val styleHint =
      if (mode.equals("Transcribed", ignoreCase = true)) {
        "transliterate/transcribe phonetically into the script of $targetLanguage"
      } else {
        "translate naturally and accurately into language code $targetLanguage"
      }
    return AiPromptPayload(
      system =
        "You translate song lyrics line-by-line. Return ONLY valid JSON with no markdown fences: " +
          "{\"lines\":[\"...\", ...]}. Keep the EXACT same number of lines (${lines.size}) and order.",
      user = "Please $styleHint these ${lines.size} lyric lines:\n$numbered",
      maxTokens = (lines.size * 48).coerceIn(256, 1200),
      temperature = 0.25,
    )
  }
}
