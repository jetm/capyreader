package com.jocmp.capy.persistence

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Per-feed sync errors reported by a server, kept in memory.
 *
 * They are not a database column on purpose: a column needs a schema migration, and a
 * migration number this fork claims before upstream does can leave an existing database
 * on a version upstream then skips. The server repeats the error on every sync, so the
 * only cost of memory-only state is that the indicator appears after the first refresh
 * of a process instead of at launch.
 */
internal class FeedErrors {
    private val state = MutableStateFlow<Map<String, String>>(emptyMap())

    val messages: StateFlow<Map<String, String>> get() = state

    fun replaceAll(errors: Map<String, String>) {
        state.value = errors
    }

    fun set(feedID: String, message: String?) {
        state.value = if (message == null) state.value - feedID else state.value + (feedID to message)
    }
}
