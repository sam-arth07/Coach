package com.example.coach

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.EventKit.EKEvent
import platform.EventKit.EKEventStore
import platform.EventKitUI.EKEventEditViewAction
import platform.EventKitUI.EKEventEditViewController
import platform.EventKitUI.EKEventEditViewDelegateProtocol
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.UIKit.UIApplication
import platform.darwin.NSObject

/** The system runs this screen outside the app, so the app never sees the calendar. */
@Composable
actual fun rememberAddToCalendar(): (CalendarEvent) -> Boolean {
    // The screen holds its delegate weakly, so it is kept here.
    val closeWhenDone = remember { CloseWhenDone() }
    return remember(closeWhenDone) {
        { event ->
            val store = EKEventStore()
            val screen = EKEventEditViewController()
            screen.eventStore = store
            screen.event = EKEvent.eventWithEventStore(store).apply {
                title = event.title
                startDate = event.startsAtEpochMs.toNSDate()
                endDate = event.endsAtEpochMs.toNSDate()
                location = event.location
                notes = event.notes
            }
            screen.editViewDelegate = closeWhenDone
            UIApplication.sharedApplication.keyWindow?.rootViewController
                ?.presentViewController(screen, animated = true, completion = null)
            true
        }
    }
}

private fun Long.toNSDate() = NSDate.dateWithTimeIntervalSince1970(this / 1000.0)

private class CloseWhenDone :
    NSObject(),
    EKEventEditViewDelegateProtocol {
    override fun eventEditViewController(
        controller: EKEventEditViewController,
        didCompleteWithAction: EKEventEditViewAction
    ) = controller.dismissViewControllerAnimated(true, completion = null)
}
