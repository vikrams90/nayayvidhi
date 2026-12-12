package com.foliopress.magazine

import com.foliopress.magazine.engine.SmartEditorialEngine
import com.foliopress.magazine.model.Article
import com.foliopress.magazine.model.ArticleBlock
import com.foliopress.magazine.model.ArticleBlockType
import com.foliopress.magazine.model.IssueType
import com.foliopress.magazine.model.MediaFrameStyle
import com.foliopress.magazine.viewmodel.SyncSignalCoalescer
import com.foliopress.magazine.viewmodel.SyncSignalDisposition
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartEditorialEngineTest {

    @Test
    fun smartFormat_splitsWallOfTextAndExtractsPullQuote() {
        val raw = "Design systems thrive when they respect human attention. " +
            "Every unnecessary badge and border steals quiet focus from the reader. " +
            "When we remove friction and embrace generous whitespace, clarity returns immediately. " +
            "Typography becomes architecture on glass. " +
            "Readers slow down and remember what they read."

        val result = SmartEditorialEngine.smartFormat(raw)

        assertTrue(result.formattedBody.contains("\n\n"))
        assertTrue(result.extractedPullQuote.isNotBlank())
        assertTrue(result.suggestedTitle.isNotBlank())
        assertTrue(result.wordCount > 30)
        assertEquals(1, result.readMinutes)
    }

    @Test
    fun smartFormat_promotesShortHeaderLinesToSubheadings() {
        val raw = """
            Acoustic Mass
            Stone walls soften reverberation across open spaces.
            Daylight reveals texture slowly across the afternoon.
        """.trimIndent()

        val result = SmartEditorialEngine.smartFormat(raw, existingTitle = "Silence")
        assertTrue(result.formattedBody.startsWith("## Acoustic Mass"))
    }

    @Test
    fun paginateForKindle_splitsLongArticleIntoMultiplePages() {
        val paragraph = "Sustained attention flourishes when line length, contrast, and spacing align harmoniously. ".repeat(6)
        val body = listOf(paragraph, paragraph, paragraph, paragraph).joinToString("\n\n")

        val pages = SmartEditorialEngine.paginateForKindle(
            body = body,
            pullQuote = "Paper respects boundaries.",
            charsPerPage = 700
        )

        assertTrue(pages.size >= 3)
        assertTrue(pages.flatten().any { it.startsWith(">QUOTE:") })
    }

    @Test
    fun createQuickIssueFromBlueprint_producesReadyDigitalIssue() {
        val bp = SmartEditorialEngine.issueBlueprints.first()
        val issue = SmartEditorialEngine.createQuickIssueFromBlueprint(bp, "09")

        assertEquals("09", issue.number)
        assertEquals(IssueType.DIGITAL, issue.type)
        assertEquals(bp.articles.size, issue.articles.size)
        assertTrue(issue.featuredQuote.isNotBlank())
    }

    @Test
    fun richBlocks_resolveAndPaginateImagesAndVideos() {
        val blocks = listOf(
            ArticleBlock(id = "1", type = ArticleBlockType.PARAGRAPH, text = "Intro paragraph."),
            ArticleBlock(id = "2", type = ArticleBlockType.INLINE_IMAGE, mediaUrl = "https://example.com/a.jpg", caption = "Photo", mediaFrame = MediaFrameStyle.POLAROID),
            ArticleBlock(id = "3", type = ArticleBlockType.VIDEO, mediaUrl = "https://youtube.com/watch?v=dQw4w9WgXcQ", caption = "Clip"),
            ArticleBlock(id = "4", type = ArticleBlockType.CALLOUT, title = "NOTE", text = "Key insight."),
            ArticleBlock(id = "5", type = ArticleBlockType.DIVIDER)
        )
        val art = Article(
            id = "rich-1",
            category = "FEATURE",
            title = "Multimedia Story",
            deck = "With photos & video",
            author = "Tester",
            date = "DEC 2026",
            blocks = blocks
        )

        val resolved = SmartEditorialEngine.resolveArticleBlocks(art)
        assertEquals(5, resolved.size)

        val pages = SmartEditorialEngine.paginateRichBlocks(resolved, charsPerPage = 700)
        assertTrue(pages.size >= 2)
        assertTrue(pages.flatten().any { it.type == ArticleBlockType.VIDEO })
    }

    @Test
    fun paginateRichBlocks_splitsGiantParagraphAndLongSingleWordAcrossPages() {
        val megaWord = "X".repeat(260)
        val longParagraph = ("Editorial typography balances generous leading and crisp measure across screens. ".repeat(24)) +
            "Token: $megaWord end."
        val pages = SmartEditorialEngine.paginateRichBlocks(
            listOf(ArticleBlock(id = "long-p", type = ArticleBlockType.PARAGRAPH, text = longParagraph)),
            charsPerPage = 650
        )

        assertTrue(pages.size >= 3)
        assertTrue(pages.any { chunk -> chunk.any { it.id.contains("_cont_") } })
        assertTrue(pages.flatten().joinToString(" ") { it.text }.contains("end."))
    }

    @Test
    fun generateMagicCard_extractsTakeawaysCoreQuoteAndReadingStats() {
        val article = Article(
            id = "law-1",
            category = "LEGAL",
            title = "Constitutional Jurisdiction and Due Process",
            deck = "How appellate precedent shapes digital liberty.",
            author = "Justice Desk",
            date = "DEC 2026",
            pullQuote = "Due process remains the bedrock of constitutional restraint.",
            body = "Under stare decisis, appellate courts honor established precedent unless compelling jurisdiction demands revision. " +
                "Petitioners seeking a writ of habeas corpus or certiorari must satisfy clear statutory standing before injunctive relief issues.\n\n" +
                "Fiduciary accountability and ultra vires limits ensure administrative agencies cannot exceed delegated sovereignty."
        )

        val card = SmartEditorialEngine.generateMagicCard(article)

        assertEquals(article.title, card.articleTitle)
        assertTrue(card.takeaways.isNotEmpty())
        assertEquals("Due process remains the bedrock of constitutional restraint.", card.coreQuote)
        assertTrue(card.wordCount > 30)
    }

    @Test
    fun syncSignalCoalescer_collapsesMultipleWaitingSignalsIntoSingleSyncAndIgnoresStale() = runBlocking {
        val coalescer = SyncSignalCoalescer()
        val firstSyncStarted = CompletableDeferred<Unit>()
        val releaseFirstSync = CompletableDeferred<Unit>()
        var syncRuns = 0

        // Signal v=2 starts executing
        val firstJob = async {
            coalescer.enqueue(signalVersion = 2L) { targetVer ->
                syncRuns += 1
                if (syncRuns == 1) {
                    firstSyncStarted.complete(Unit)
                    releaseFirstSync.await()
                }
                targetVer
            }
        }
        firstSyncStarted.await()

        // While first sync is busy, 4 new signals arrive: v=3, 4, 5, 6
        val d3 = coalescer.enqueue(signalVersion = 3L) { targetVer -> syncRuns += 1; targetVer }
        val d4 = coalescer.enqueue(signalVersion = 4L) { targetVer -> syncRuns += 1; targetVer }
        val d5 = coalescer.enqueue(signalVersion = 5L) { targetVer -> syncRuns += 1; targetVer }
        val d6 = coalescer.enqueue(signalVersion = 6L) { targetVer -> syncRuns += 1; targetVer }

        assertEquals(SyncSignalDisposition.COALESCED_INTO_PENDING, d3)
        assertEquals(SyncSignalDisposition.COALESCED_INTO_PENDING, d4)
        assertEquals(SyncSignalDisposition.COALESCED_INTO_PENDING, d5)
        assertEquals(SyncSignalDisposition.COALESCED_INTO_PENDING, d6)

        // Release first pass; only ONE follow-up pass should run for v=6
        releaseFirstSync.complete(Unit)
        assertEquals(SyncSignalDisposition.EXECUTED, firstJob.await())
        assertEquals(2, syncRuns)
        assertEquals(6L, coalescer.currentCompletedVersion())

        // Duplicate or older signal versions must be ignored with zero extra syncs
        val staleResult = coalescer.enqueue(signalVersion = 6L) { targetVer -> syncRuns += 1; targetVer }
        val olderResult = coalescer.enqueue(signalVersion = 4L) { targetVer -> syncRuns += 1; targetVer }
        assertEquals(SyncSignalDisposition.IGNORED_STALE, staleResult)
        assertEquals(SyncSignalDisposition.IGNORED_STALE, olderResult)
        assertEquals(2, syncRuns)
    }

    @Test
    fun bilingualContent_onlyEnabledWhenStudioAuthoredAndParsesRichMarkup() {
        val englishOnly = Article(
            id = "en-1",
            category = "ESSAY",
            title = "Single Language",
            deck = "",
            author = "Staff",
            date = "DEC 2026",
            body = "Paragraph one."
        )
        assertEquals(false, englishOnly.hasBilingualContent())
        assertTrue(SmartEditorialEngine.resolveSecondaryBlocks(englishOnly).isEmpty())

        val bilingual = englishOnly.copy(
            secondaryLangLabel = "Hindi",
            secondaryTitle = "द्विभाषी शीर्षक",
            secondaryBody = "## परिचय\n\nपहला अनुच्छेद।\n\n< एक महत्वपूर्ण उद्धरण\n\nNOTE: कानूनी टिप्पणी\n\n---"
        )
        assertTrue(bilingual.hasBilingualContent())
        val secBlocks = SmartEditorialEngine.resolveSecondaryBlocks(bilingual)
        assertEquals(5, secBlocks.size)
        assertEquals(ArticleBlockType.HEADING, secBlocks[0].type)
        assertEquals(ArticleBlockType.PARAGRAPH, secBlocks[1].type)
        assertEquals(ArticleBlockType.QUOTE, secBlocks[2].type)
        assertEquals(ArticleBlockType.CALLOUT, secBlocks[3].type)
        assertEquals(ArticleBlockType.DIVIDER, secBlocks[4].type)

        // Element-by-element block bilingual fields
        val elemBilingual = englishOnly.copy(
            blocks = listOf(
                ArticleBlock(id = "e1", type = ArticleBlockType.HEADING, text = "Intro", secondaryText = "परिचय"),
                ArticleBlock(id = "e2", type = ArticleBlockType.PARAGRAPH, text = "Law protects rights.", secondaryText = "क़ानून अधिकारों की रक्षा करता है।")
            )
        )
        assertTrue(elemBilingual.hasBilingualContent())
        val resolvedElems = SmartEditorialEngine.resolveSecondaryBlocks(elemBilingual)
        assertEquals("परिचय", resolvedElems[0].text)
        assertEquals("क़ानून अधिकारों की रक्षा करता है।", resolvedElems[1].text)
    }

    @Test
    fun magicCard_prefersStudioAuthoredBriefOverAutoHeuristic() {
        val art = Article(
            id = "studio-mc-1",
            category = "ESSAY",
            title = "Authored Brief Test",
            deck = "Testing custom Studio Magic Card",
            author = "Editor",
            date = "DEC 2026",
            body = "Long body sentence one that should only be used if Studio did not write a custom brief.",
            magicThesis = "Studio authored thesis stands first.",
            magicTakeaways = listOf("Point A from Studio", "Point B from Studio")
        )
        val card = SmartEditorialEngine.generateMagicCard(art)
        assertTrue(card.isStudioAuthored)
        assertEquals("Studio authored thesis stands first.", card.coreQuote)
        assertEquals(listOf("Point A from Studio", "Point B from Studio"), card.takeaways)
    }
}
