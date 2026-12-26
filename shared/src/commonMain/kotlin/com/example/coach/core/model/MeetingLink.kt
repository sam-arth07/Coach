package com.example.coach.core.model

private const val MAX_LINK_LENGTH = 500
private val linkInText = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
private val meetingLink = Regex("""https://[^\s/@?#]+\.[^\s/@?#.]+([/?#]\S*)?""")

/**
 * The link in what a coach typed or pasted. Meet and Zoom copy a whole invitation, and people leave
 * out the "https://". Empty when there is no text at all.
 */
fun meetingLinkIn(text: String): String {
    val link = linkInText.find(text)?.value?.trimEnd('.', ',', ';', ')', '>') ?: text.trim()
    return if (link.isEmpty()) "" else "https://" + link.substringAfter("://")
}

/** Whether the backend accepts it, and the other person can tap it. */
fun isMeetingLink(link: String): Boolean = link.length <= MAX_LINK_LENGTH && meetingLink.matches(link)
