package com.example.coach.core.model

/** "₹1,25,000", grouped as in India: the last three digits, then pairs. */
fun Long.inRupees(): String {
    val digits = toString()
    val pairs = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
    return "₹" + listOf(pairs, digits.takeLast(3)).filter { it.isNotEmpty() }.joinToString(",")
}
