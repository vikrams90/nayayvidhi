package com.foliopress.magazine

import com.foliopress.magazine.model.ReaderBookmark
import com.foliopress.magazine.model.matchesSameLocation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderBookmarkTest {
    @Test
    fun positionBookmarksAllowDistinctScrollLocations() {
        val saved = ReaderBookmark(articleId = "article-1", progress = 0.25f)
        val nearby = ReaderBookmark(articleId = "article-1", progress = 0.255f)
        val different = ReaderBookmark(articleId = "article-1", progress = 0.4f)

        assertTrue(saved.matchesSameLocation(nearby))
        assertFalse(saved.matchesSameLocation(different))
    }

    @Test
    fun passageAndPagedBookmarksMatchTheirSpecificLocation() {
        val passage = ReaderBookmark(
            articleId = "article-1",
            blockIndex = 2,
            passageText = "A memorable sentence"
        )
        val samePassage = passage.copy(passageText = "a memorable sentence")
        val page = ReaderBookmark(articleId = "article-1", pageIndex = 5)

        assertTrue(passage.matchesSameLocation(samePassage))
        assertFalse(passage.matchesSameLocation(page))
        assertTrue(page.matchesSameLocation(page.copy(progress = 0.9f)))
        assertFalse(page.matchesSameLocation(page.copy(pageIndex = 6)))
    }
}
