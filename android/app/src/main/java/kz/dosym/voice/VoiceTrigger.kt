package kz.dosym.voice

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * One-shot "start listening" events from outside the UI (widget tap, wake word).
 *
 * This used to be a Boolean threaded through DosymNavHost into the composable
 * builder. That was a real bug, not just clutter: NavHost caches its graph with
 * remember(route, startDestination, builder), so a changing flag rebuilt the
 * graph and reset the back stack — which is why the bottom bar stopped working.
 * Keeping the graph static and pushing events through a flow avoids that.
 */
object VoiceTrigger {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    fun request() {
        _events.tryEmit(Unit)
    }
}
