package com.jocmp.capy.persistence

import com.jocmp.capy.Feed
import com.jocmp.capy.InMemoryDatabaseProvider
import com.jocmp.capy.common.withErrors
import com.jocmp.capy.fixtures.FeedFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class FeedErrorsTest {
    @Test
    fun set_addsAndClearsOneFeed() {
        val errors = FeedErrors()

        errors.set("1", "bad xml")
        errors.set("2", "timeout")
        errors.set("1", null)

        assertEquals(mapOf("2" to "timeout"), errors.messages.value)
    }

    @Test
    fun replaceAll_dropsFeedsThatRecovered() {
        val errors = FeedErrors()
        errors.set("1", "bad xml")

        errors.replaceAll(mapOf("2" to "timeout"))

        assertEquals(mapOf("2" to "timeout"), errors.messages.value)
    }

    @Test
    fun withErrors_marksOnlyTheFailingFeed() {
        val fixture = FeedFixture(InMemoryDatabaseProvider.build("778"))
        val failing = fixture.create()
        val healthy = fixture.create()

        val feeds = listOf(failing, healthy).withErrors(mapOf(failing.id to "bad xml"))

        assertEquals("bad xml", feeds[0].errorMessage)
        assertNull(feeds[1].errorMessage)
    }

    @Test
    fun withErrors_withNoErrors_returnsTheSameList() {
        val list = emptyList<Feed>()

        assertSame(list, list.withErrors(emptyMap()))
    }
}
