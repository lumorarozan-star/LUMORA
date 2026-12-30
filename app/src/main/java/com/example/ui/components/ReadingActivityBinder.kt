package com.example.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.insights.ReadingSessionTracker
import kotlinx.coroutines.delay

/**
 * Attaches the lifecycle observer, 1-second foreground timer tick loop, and clean unmount flush
 * to any active reader screen.
 */
@Composable
fun BindReadingSessionTimer(
    tracker: ReadingSessionTracker,
    enabled: Boolean,
    contentType: String,
    contentId: String,
    contentTitle: String,
    languageCode: String,
    initialChapterIndex: Int = 0,
    isCompleted: Boolean = false,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentTitle = rememberUpdatedState(contentTitle)
    val currentChapter = rememberUpdatedState(initialChapterIndex)
    val currentCompleted = rememberUpdatedState(isCompleted)

    DisposableEffect(enabled, contentType, contentId, languageCode) {
        if (!enabled) {
            return@DisposableEffect onDispose {}
        }

        tracker.startOrUpdateSession(
            contentType = contentType,
            contentId = contentId,
            contentTitle = currentTitle.value,
            languageCode = languageCode,
            chapterIndex = currentChapter.value,
            isCompleted = currentCompleted.value,
        )
        tracker.setForeground(
            foreground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> tracker.setForeground(true)
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY -> tracker.setForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            tracker.stopAndFlush()
        }
    }

    LaunchedEffect(enabled, contentType, contentId, languageCode) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            tracker.tick(
                elapsedNowMs = SystemClock.elapsedRealtime(),
                wallNowMs = System.currentTimeMillis(),
                deviceActive = ReadingSessionTracker.isDeviceInteractiveAndUnlocked(context),
            )
        }
    }
}

/**
 * Passively detects user touch/scroll/swipe interactions without consuming pointer events,
 * keeping the reading inactivity timer accurate during normal reading.
 */
fun Modifier.readingActivityDetector(
    tracker: ReadingSessionTracker,
    enabled: Boolean,
): Modifier {
    if (!enabled) return this
    return this.pointerInput(tracker) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(pass = PointerEventPass.Initial)
                tracker.recordUserInteraction()
            }
        }
    }
}
