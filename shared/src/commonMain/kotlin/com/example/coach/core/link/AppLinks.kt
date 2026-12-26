package com.example.coach.core.link

import com.example.coach.core.network.NetworkConfig
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * The web address to share a coach by. Chat apps don't make a link out of the app's
 * own `coachapp://`, so this is a page of the backend with a button that opens it.
 */
fun coachPageUrl(coachId: String): String = "${NetworkConfig.baseUrl}/c/$coachId"

/** Links that opened the app. The platforms pass them in: MainActivity and ContentView.swift. */
object AppLinks {
    private val coachIds = Channel<String>(Channel.CONFLATED)

    /** Coaches to show. One that arrives while the app is starting waits here. */
    val openedCoaches: Flow<String> = coachIds.receiveAsFlow()

    fun open(url: String) {
        coachIdIn(url)?.let(coachIds::trySend)
    }
}

private val coachLink = Regex("coachapp://coach/([0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12})/?")

/** Null for anything else: any app or website can send a link. */
internal fun coachIdIn(url: String): String? = coachLink.matchEntire(url)?.groupValues?.get(1)
