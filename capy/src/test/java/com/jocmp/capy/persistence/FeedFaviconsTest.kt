package com.jocmp.capy.persistence

import com.jocmp.capy.ArticleStatus
import com.jocmp.capy.FeedPriority
import com.jocmp.capy.InMemoryDatabaseProvider
import com.jocmp.capy.articles.SortOrder
import com.jocmp.capy.db.Database
import com.jocmp.capy.fixtures.ArticleFixture
import com.jocmp.capy.fixtures.FeedFixture
import org.junit.Before
import java.lang.ref.WeakReference
import java.time.OffsetDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class FeedFaviconsTest {
    private lateinit var database: Database
    private lateinit var articleFixture: ArticleFixture
    private lateinit var feedFixture: FeedFixture

    @Before
    fun setup() {
        database = InMemoryDatabaseProvider.build("777")
        articleFixture = ArticleFixture(database)
        feedFixture = FeedFixture(database)
    }

    @Test
    fun listRows_shareOneFaviconStringPerFeed() {
        val icon = "data:image/x-icon;base64," + "A".repeat(500_000)
        val feed = feedFixture.create()
        FeedRecords(database).updateFavicon(feed.id, icon)
        repeat(3) { articleFixture.create(feed = feed) }

        val articles = listByFeed(ArticleRecords(database), feed.id)

        assertEquals(3, articles.size)
        articles.forEach { assertEquals(icon, it.faviconURL) }
        assertSame(articles[0].faviconURL, articles[1].faviconURL)
        assertSame(articles[1].faviconURL, articles[2].faviconURL)
    }

    @Test
    fun listRows_ofANewRecordsInstance_seeAChangedFavicon() {
        val feed = feedFixture.create()
        articleFixture.create(feed = feed)

        assertNull(listByFeed(ArticleRecords(database), feed.id).single().faviconURL)

        FeedRecords(database).updateFavicon(feed.id, "https://example.com/favicon.ico")

        assertEquals(
            "https://example.com/favicon.ico",
            listByFeed(ArticleRecords(database), feed.id).single().faviconURL
        )
    }

    @Test
    fun listRows_doNotKeepFaviconsAliveAfterTheRecordsAreDropped() {
        val feed = feedFixture.create()
        FeedRecords(database).updateFavicon(feed.id, "data:image/x-icon;base64," + "A".repeat(200_000))
        articleFixture.create(feed = feed)

        val icons = loadAndDrop(feed.id)

        repeat(5) {
            System.gc()
            if (icons.get() != null) Thread.sleep(50)
        }

        assertNull(icons.get(), "a dropped paging source must not keep its favicon strings reachable")
    }

    private fun loadAndDrop(feedID: String): WeakReference<String> {
        val records = ArticleRecords(database)
        val icon = listByFeed(records, feedID).single().faviconURL

        return WeakReference(icon)
    }

    @Test
    fun listRows_withoutAFavicon_haveNone() {
        val feed = feedFixture.create()
        articleFixture.create(feed = feed)

        assertNull(listByFeed(ArticleRecords(database), feed.id).single().faviconURL)
    }

    @Test
    fun singleArticleLookup_stillCarriesTheFavicon() = kotlinx.coroutines.test.runTest {
        val feed = feedFixture.create()
        FeedRecords(database).updateFavicon(feed.id, "https://example.com/favicon.ico")
        val article = articleFixture.create(feed = feed)

        val found = ArticleRecords(database).find(article.id)

        assertNotNull(found)
        assertEquals("https://example.com/favicon.ico", found.faviconURL)
    }

    private fun listByFeed(records: ArticleRecords, feedID: String) =
        records.byFeed.all(
            status = ArticleStatus.ALL,
            query = null,
            feedIDs = listOf(feedID),
            since = OffsetDateTime.now().minusDays(1),
            limit = 10,
            offset = 0,
            sortOrder = SortOrder.NEWEST_FIRST,
            priority = FeedPriority.FEED,
        ).executeAsList()
}
