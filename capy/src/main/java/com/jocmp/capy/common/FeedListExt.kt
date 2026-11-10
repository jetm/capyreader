package com.jocmp.capy.common

import com.jocmp.capy.Feed
import java.text.Collator
import java.util.Locale

fun List<Feed>.sortedByTitle() =
    sortedWith(compareBy(Collator.getInstance(Locale.getDefault()).apply {
        strength = Collator.PRIMARY
    }) {
        it.title
    })

internal fun List<Feed>.withErrors(errors: Map<String, String>): List<Feed> {
    if (errors.isEmpty()) return this

    return map { feed -> errors[feed.id]?.let { feed.copy(errorMessage = it) } ?: feed }
}
