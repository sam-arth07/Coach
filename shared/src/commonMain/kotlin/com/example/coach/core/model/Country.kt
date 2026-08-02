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
    val flagEmoji: String
)

val SUPPORTED_COUNTRIES = listOf(
    Country("India", "IN", "+91", "🇮🇳"),
    Country("United States", "US", "+1", "🇺🇸"),
    Country("United Kingdom", "GB", "+44", "🇬🇧"),
    Country("Canada", "CA", "+1", "🇨🇦"),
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
