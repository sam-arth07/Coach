package com.example.coach.core.model

/**
 * Minimal country metadata for the mobile-number country picker. [dialCode]
 * always includes the leading "+" so callers can concatenate it directly
 * onto the local number to build an E.164 string.
 *
 * This is a curated list, not the full ISO 3166 set — extend [SUPPORTED_COUNTRIES]
 * as new markets are needed. Whether a given country's SMS delivery actually
 * works is a separate, backend-side concern (the auth provider's own allowed
 * country-code configuration) — this list only controls what dial code the
 * client offers to prefix onto the number.
 */
data class Country(
    val name: String,
    val isoCode: String,
    val dialCode: String,
    val flagEmoji: String,
    /** Digits after the dial code, for the countries where it is always the same. */
    val nationalNumberLength: Int? = null
) {
    /**
     * [input] as an E.164 number, or null if it can't be a number in this
     * country. People also type the "0" used for calls inside the country, and
     * contacts and autofill paste the dial code along; neither may be sent twice.
     */
    fun toE164(input: String): String? {
        val typed = input.filter { it in '0'..'9' }
        val isInternational = input.isPlusFirst() || typed.startsWith("00")
        val digits = typed.trimStart('0')
        val dialDigits = dialCode.drop(1)
        val hasDialCode = digits.startsWith(dialDigits) &&
            (isInternational || digits.length - dialDigits.length == nationalNumberLength)
        // A number from another country, which this dial code would only garble.
        if (isInternational && !hasDialCode) return null
        val national = if (hasDialCode) digits.drop(dialDigits.length).trimStart('0') else digits
        val isRightLength = when (nationalNumberLength) {
            null -> national.length in MIN_NATIONAL_LENGTH..(MAX_E164_DIGITS - dialDigits.length)
            else -> national.length == nationalNumberLength
        }
        return if (isRightLength) "$dialCode$national" else null
    }

    private companion object {
        const val MIN_NATIONAL_LENGTH = 6
        const val MAX_E164_DIGITS = 15
    }
}

/** Whether a "+" comes before the first digit, whatever else is in front: "(+44) 7911...". */
fun String.isPlusFirst(): Boolean = firstOrNull { it == '+' || it in '0'..'9' } == '+'

val SUPPORTED_COUNTRIES = listOf(
    Country("India", "IN", "+91", "🇮🇳", nationalNumberLength = 10),
    Country("United States", "US", "+1", "🇺🇸", nationalNumberLength = 10),
    Country("United Kingdom", "GB", "+44", "🇬🇧"),
    Country("Canada", "CA", "+1", "🇨🇦", nationalNumberLength = 10),
    Country("Australia", "AU", "+61", "🇦🇺"),
    Country("United Arab Emirates", "AE", "+971", "🇦🇪"),
    Country("Saudi Arabia", "SA", "+966", "🇸🇦"),
    Country("Qatar", "QA", "+974", "🇶🇦"),
    Country("Kuwait", "KW", "+965", "🇰🇼"),
    Country("Oman", "OM", "+968", "🇴🇲"),
    Country("Singapore", "SG", "+65", "🇸🇬"),
    Country("Malaysia", "MY", "+60", "🇲🇾"),
    Country("Indonesia", "ID", "+62", "🇮🇩"),
    Country("Philippines", "PH", "+63", "🇵🇭"),
    Country("Nepal", "NP", "+977", "🇳🇵"),
    Country("Sri Lanka", "LK", "+94", "🇱🇰"),
    Country("Bangladesh", "BD", "+880", "🇧🇩"),
    Country("Pakistan", "PK", "+92", "🇵🇰"),
    Country("Japan", "JP", "+81", "🇯🇵"),
    Country("South Korea", "KR", "+82", "🇰🇷"),
    Country("China", "CN", "+86", "🇨🇳"),
    Country("New Zealand", "NZ", "+64", "🇳🇿"),
    Country("South Africa", "ZA", "+27", "🇿🇦"),
    Country("Nigeria", "NG", "+234", "🇳🇬"),
    Country("Kenya", "KE", "+254", "🇰🇪"),
    Country("Brazil", "BR", "+55", "🇧🇷"),
    Country("Mexico", "MX", "+52", "🇲🇽"),
    Country("Germany", "DE", "+49", "🇩🇪"),
    Country("France", "FR", "+33", "🇫🇷"),
    Country("Spain", "ES", "+34", "🇪🇸"),
    Country("Italy", "IT", "+39", "🇮🇹"),
    Country("Netherlands", "NL", "+31", "🇳🇱"),
    Country("Ireland", "IE", "+353", "🇮🇪"),
    Country("Switzerland", "CH", "+41", "🇨🇭")
)

val DEFAULT_COUNTRY = SUPPORTED_COUNTRIES.first { it.isoCode == "IN" }
