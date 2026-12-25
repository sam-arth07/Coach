package com.example.coach.core.auth

/** How many digits the code in the text message has. */
const val OTP_LENGTH = 6

private val otpCode = Regex("""\b[0-9]{$OTP_LENGTH}\b""")

/** The sign-in code in a text [message], or null when there is none. */
fun findOtpCode(message: String): String? = otpCode.find(message)?.value
