package app.ourdays.data

/**
 * Our Chat: Telegram API credentials for TDLib.
 *
 * The user gets these from https://my.telegram.org (log in with the Telegram
 * phone number, then "API development tools") and types them into the
 * in-app setup screen (ChatScreen.kt); they are stored on the device in
 * DataStore (LoveRepository.telegramApiCredentials) and read by
 * [TelegramClient] at startup. [API_ID]/[API_HASH] below stay as fallback
 * placeholders only — [isConfigured] is false until real values are stored.
 *
 * Never commit a real API ID/hash here, and never invent one: a wrong pair
 * just makes TDLib refuse to log in, and a real pair in the public repo would
 * let anyone build a client that identifies as ours.
 */
object TelegramConfig {
    /** Placeholder: replace with the API ID from my.telegram.org */
    const val API_ID: Int = 0

    /** Placeholder: replace with the API hash from my.telegram.org */
    const val API_HASH: String = "YOUR_API_ID_AND_HASH_FROM_MY_TELEGRAM_ORG"

    /** The placeholder value [API_HASH] is compared against; keep in sync */
    const val PLACEHOLDER_API_HASH: String = "YOUR_API_ID_AND_HASH_FROM_MY_TELEGRAM_ORG"

    /** True only once the user has put real credentials in [API_ID]/[API_HASH] */
    fun isConfigured(apiId: Int = API_ID, apiHash: String = API_HASH): Boolean =
        apiId != 0 && apiHash.isNotBlank() && apiHash != PLACEHOLDER_API_HASH

    /**
     * Parses a typed API ID: digits only (spaces are ignored), 1..9 digits.
     * Returns null when the text is not a plausible API ID.
     */
    fun parseApiId(raw: String): Int? {
        val digits = raw.trim().filter { it.isDigit() }
        if (digits.isEmpty() || digits.length > 9) return null
        return digits.toIntOrNull()?.takeIf { it != 0 }
    }

    /**
     * A real api_hash from my.telegram.org is 32 lowercase hex characters.
     * Accepts exactly that (case-insensitive); anything else is a typo, not
     * a hash — the setup screen rejects it instead of letting TDLib fail.
     */
    fun isValidApiHash(raw: String): Boolean =
        Regex("""^[0-9a-fA-F]{32}$""").matches(raw.trim())

    /**
     * Normalizes a typed phone number for TDLib: strips spaces, dashes,
     * parentheses and dots, keeps a leading +, and adds one when the number
     * is digits only (TDLib expects international format).
     */
    fun normalizePhoneNumber(raw: String): String {
        val stripped = raw.trim().filter { it.isDigit() || it == '+' }
        if (stripped.isEmpty()) return ""
        val digits = stripped.trimStart('+')
        return "+$digits"
    }

    /** A normalized number is valid when it is + followed by 7-15 digits */
    fun isValidPhoneNumber(normalized: String): Boolean =
        Regex("""^\+[1-9][0-9]{6,14}$""").matches(normalized)

    /** True when the typed text looks like a phone number rather than a username */
    fun looksLikePhoneNumber(raw: String): Boolean {
        val stripped = raw.trim().filter { it.isDigit() || it == '+' }
        return Regex("""^\+?[0-9]{7,15}$""").matches(stripped)
    }

    /**
     * Normalizes a typed @username: strips a leading @, a t.me/ link, or a
     * tg://resolve?domain= link, and lower-cases it (usernames are
     * case-insensitive on Telegram).
     */
    fun normalizeUsername(raw: String): String {
        var value = raw.trim().lowercase()
        value = value.removePrefix("https://").removePrefix("http://")
        value = value.removePrefix("t.me/").removePrefix("telegram.me/")
        value = value.substringBefore('?').substringBefore('/').substringBefore('#')
        value = value.removePrefix("@")
        return value
    }

    /** Telegram usernames: 5-32 chars, letters/digits/underscore, starts with a letter */
    fun isValidUsername(normalized: String): Boolean =
        Regex("""^[a-z][a-z0-9_]{4,31}$""").matches(normalized)

    /**
     * Reads a username out of scanned QR text. Telegram contact QR codes
     * hold a t.me link; a bare @username or username works too. A phone
     * number in the QR is NOT a username — use [normalizePhoneNumber] for it.
     * Returns null when the text holds no username.
     */
    fun extractUsernameFromQr(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val domain = Regex("""tg://resolve\?domain=([A-Za-z0-9_]+)""")
            .find(trimmed)?.groupValues?.getOrNull(1)
        val candidate = when {
            domain != null -> domain
            trimmed.contains("t.me/") || trimmed.contains("telegram.me/") -> normalizeUsername(trimmed)
            trimmed.startsWith("@") -> normalizeUsername(trimmed)
            else -> normalizeUsername(trimmed)
        }
        return candidate.takeIf { isValidUsername(it) }
    }
}
