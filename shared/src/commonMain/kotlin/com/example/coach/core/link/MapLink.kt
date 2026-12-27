package com.example.coach.core.link

import io.ktor.http.encodeURLParameter

/** Opens the address in the Google Maps app, or in the browser on a phone without it. */
fun mapLink(address: String): String =
    "https://www.google.com/maps/search/?api=1&query=" + address.encodeURLParameter()
