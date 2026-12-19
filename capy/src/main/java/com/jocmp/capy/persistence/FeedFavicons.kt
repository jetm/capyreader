package com.jocmp.capy.persistence

import com.jocmp.capy.db.Database

/**
 * Feed favicons held once per feed instead of once per article row.
 *
 * Miniflux stores icons as base64 data URIs that reach hundreds of kilobytes. A list query
 * that selected `feeds.favicon_url` copied the whole string into the heap for every row, so
 * one 100-row page could hold more than 20 MB of icon text and scrolling ran the app out of
 * memory. Rows read the shared string from here instead.
 *
 * Icons load per feed on first use and are never invalidated. An instance lives as long as
 * one paging source, and the list queries listen on `feeds`, so a changed icon replaces the
 * source and with it this cache. Nothing registers a query listener: the driver holds those
 * for the life of the process, which would pin every instance and its icons.
 */
internal class FeedFavicons(private val database: Database) {
    private val lock = Any()
    private val icons = HashMap<String, String?>()

    operator fun get(feedID: String?): String? {
        feedID ?: return null

        return synchronized(lock) {
            if (icons.containsKey(feedID)) {
                icons[feedID]
            } else {
                database.feedsQueries.faviconURL(feedID).executeAsOneOrNull()?.favicon_url
                    .also { icons[feedID] = it }
            }
        }
    }
}
