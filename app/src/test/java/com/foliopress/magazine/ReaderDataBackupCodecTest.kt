package com.foliopress.magazine

import com.foliopress.magazine.data.LocalIssueReadingState
import com.foliopress.magazine.data.IssueDto
import com.foliopress.magazine.data.ReaderDataBackupCodec
import com.foliopress.magazine.model.ReaderBookmark
import com.foliopress.magazine.model.ReaderPreferences
import com.foliopress.magazine.model.TextHighlightSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import com.google.gson.Gson

class ReaderDataBackupCodecTest {
    @Test
    fun legacyOfflineHighlightsDefaultMissingAnnotations() {
        val dto = Gson().fromJson(
            """{"textHighlights":{"article-1":[{"id":"highlight-1","text":"Older passage"}]},"bookmarks":[{"id":"bookmark-1","articleId":"article-1"}]}""",
            IssueDto::class.java
        )

        val highlight = dto.toModel().textHighlights.getValue("article-1").single()
        assertEquals("", highlight.note)
        assertEquals(emptyList<String>(), highlight.tags)
        val bookmark = dto.toModel().bookmarks.single()
        assertEquals("", bookmark.label)
        assertEquals("", bookmark.note)
        assertEquals(emptyList<String>(), bookmark.tags)
    }

    @Test
    fun backupRoundTripPreservesPreferencesHighlightsNotesTagsAndBookmarks() {
        val preferences = ReaderPreferences(fontSizeSp = 22)
        val state = LocalIssueReadingState(
            lastReadArticleIndex = 2,
            lastReadProgress = 0.61f,
            textHighlights = mapOf(
                "article-1" to listOf(
                    TextHighlightSpan(
                        id = "highlight-1",
                        articleId = "article-1",
                        text = "A saved passage",
                        note = "Read this again",
                        tags = listOf("research", "follow-up")
                    )
                )
            ),
            bookmarks = listOf(
                ReaderBookmark(
                    id = "bookmark-1",
                    articleId = "article-1",
                    articleIndex = 2,
                    blockIndex = 4,
                    passageText = "A saved passage",
                    label = "Review",
                    note = "Quote for the introduction",
                    tags = listOf("research", "writing"),
                    progress = 0.61f,
                    pageIndex = 8,
                    pageCount = 13
                )
            )
        )

        val imported = ReaderDataBackupCodec.decode(
            ReaderDataBackupCodec.encode(preferences, mapOf("issue-1" to state))
        )

        assertEquals(preferences, imported.readerPreferences)
        assertEquals(state, imported.readingStates?.get("issue-1"))
    }

    @Test
    fun backupRejectsUnsupportedSchemaVersion() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            ReaderDataBackupCodec.decode(
                """{"schemaVersion":2,"readerPreferences":{},"readingStates":{}}"""
            )
        }

        assertEquals("This reader backup version is not supported.", error.message)
    }
}
