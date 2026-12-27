package com.example.coach.core.link

import kotlin.test.Test
import kotlin.test.assertEquals

class MapLinkTest {
    @Test
    fun theWholeAddressIsWhatIsSearchedFor() {
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=12%20A%26B%20Road%2C%20%231",
            mapLink("12 A&B Road, #1")
        )
    }
}
