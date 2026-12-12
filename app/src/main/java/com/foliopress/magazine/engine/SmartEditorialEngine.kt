package com.foliopress.magazine.engine

import com.foliopress.magazine.model.Article
import com.foliopress.magazine.model.ArticleBlock
import com.foliopress.magazine.model.ArticleBlockType
import com.foliopress.magazine.model.CoverStyle
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.IssueType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max

data class SmartFormatResult(
    val formattedBody: String,
    val extractedPullQuote: String,
    val suggestedTitle: String,
    val suggestedDeck: String,
    val wordCount: Int,
    val readMinutes: Int
)

data class ArticleTemplate(
    val id: String,
    val name: String,
    val category: String,
    val headlineHint: String,
    val bodyScaffold: String
)

data class IssueBlueprint(
    val id: String,
    val name: String,
    val description: String,
    val coverStyle: CoverStyle,
    val accentHex: String,
    val titleSuggestion: String,
    val subtitleSuggestion: String,
    val articles: List<Article>
)

data class MagicCardData(
    val articleTitle: String,
    val takeaways: List<String>,
    val coreQuote: String,
    val wordCount: Int,
    val readMinutes: Int,
    val isStudioAuthored: Boolean = false
)

object SmartEditorialEngine {

    private val sentenceSplitRegex = Regex("(?<=[.!?])\\s+")
    private val whitespaceRegex = Regex("[ \\t]+")

    fun countWords(text: String): Int {
        if (text.isBlank()) return 0
        return text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun estimateReadMinutes(text: String, wordsPerMinute: Int = 210): Int {
        val words = countWords(text)
        return max(1, ceil(words.toDouble() / wordsPerMinute).toInt())
    }

    fun currentMonthYear(): String {
        return SimpleDateFormat("MMM yyyy", Locale.US).format(Date()).uppercase(Locale.US)
    }

    /**
     * Cleans raw pasted notes or unformatted text into crisp editorial paragraphs,
     * promotes short standalone section headers to `## Heading`, splits walls of text,
     * and extracts a punchy pull quote + suggested headline & deck.
     */
    fun smartFormat(
        rawBody: String,
        existingTitle: String = "",
        existingPullQuote: String = ""
    ): SmartFormatResult {
        val normalized = rawBody
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        if (normalized.isEmpty()) {
            return SmartFormatResult(
                formattedBody = "",
                extractedPullQuote = existingPullQuote.trim(),
                suggestedTitle = existingTitle.trim(),
                suggestedDeck = "",
                wordCount = 0,
                readMinutes = 1
            )
        }

        val rawLines = normalized
            .split(Regex("\n+"))
            .map { it.replace(whitespaceRegex, " ").trim() }
            .filter { it.isNotEmpty() }

        val processedBlocks = mutableListOf<String>()

        for (line in rawLines) {
            if (line.startsWith("## ")) {
                processedBlocks.add(line)
                continue
            }

            // Detect short standalone heading lines (no trailing sentence punctuation, 2..8 words)
            val wordCountLine = countWords(line)
            val endsWithSentenceMark = line.endsWith(".") || line.endsWith("!") || line.endsWith("?") || line.endsWith(":")
            if (rawLines.size > 2 && wordCountLine in 2..7 && line.length <= 54 && !endsWithSentenceMark) {
                processedBlocks.add("## $line")
                continue
            }

            // Split dense walls of text (> 260 chars) into 3-sentence paragraphs
            if (line.length > 260) {
                val sentences = line.split(sentenceSplitRegex).map { it.trim() }.filter { it.isNotEmpty() }
                if (sentences.size >= 4) {
                    var idx = 0
                    while (idx < sentences.size) {
                        val end = minOf(idx + 3, sentences.size)
                        processedBlocks.add(sentences.subList(idx, end).joinToString(" "))
                        idx = end
                    }
                    continue
                }
            }

            processedBlocks.add(line)
        }

        val formattedBody = processedBlocks.joinToString("\n\n")

        // Auto-extract pull quote if empty
        val pullQuote = if (existingPullQuote.isNotBlank()) {
            existingPullQuote.trim()
        } else {
            val allSentences = formattedBody
                .replace(Regex("^##\\s+.*$", RegexOption.MULTILINE), "")
                .split(sentenceSplitRegex)
                .map { it.trim() }
            allSentences.firstOrNull { it.length in 55..165 }
                ?: allSentences.firstOrNull { it.length in 35..200 }
                ?: ""
        }

        // Auto-suggest headline from first non-heading block if blank
        val firstProse = processedBlocks.firstOrNull { !it.startsWith("## ") } ?: processedBlocks.first()
        val suggestedTitle = if (existingTitle.isNotBlank()) {
            existingTitle.trim()
        } else {
            firstProse
                .split(Regex("\\s+"))
                .take(7)
                .joinToString(" ")
                .trimEnd('.', ',', ';', ':', '!', '?')
        }

        val suggestedDeck = if (firstProse.length > 135) {
            firstProse.take(132).trimEnd() + "..."
        } else {
            firstProse
        }

        val words = countWords(formattedBody)
        return SmartFormatResult(
            formattedBody = formattedBody,
            extractedPullQuote = pullQuote,
            suggestedTitle = suggestedTitle,
            suggestedDeck = suggestedDeck,
            wordCount = words,
            readMinutes = estimateReadMinutes(formattedBody)
        )
    }

    /**
     * Splits a single long article's formatted body into balanced Kindle pages
     * based on the target character budget per page (derived from font size & screen width).
     */
    fun paginateForKindle(
        body: String,
        pullQuote: String,
        charsPerPage: Int = 900
    ): List<List<String>> {
        val blocks = body.split(Regex("\n\\s*\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()

        if (blocks.isEmpty()) return listOf(emptyList())

        if (pullQuote.isNotBlank() && blocks.size >= 2) {
            blocks.add(minOf(2, blocks.size), ">QUOTE:${pullQuote.trim()}")
        }

        val pages = mutableListOf<MutableList<String>>()
        var currentPage = mutableListOf<String>()
        var currentChars = 0

        for (block in blocks) {
            val blockCost = block.length + 60
            if (currentPage.isNotEmpty() && currentChars + blockCost > charsPerPage) {
                pages.add(currentPage)
                currentPage = mutableListOf()
                currentChars = 0
            }
            currentPage.add(block)
            currentChars += blockCost
        }
        if (currentPage.isNotEmpty()) {
            pages.add(currentPage)
        }
        return pages
    }

    /**
     * Parses manuscript markup (`## Heading`, `< Quote`, `> Quote`, `NOTE: Callout`, `---` Divider, paragraphs)
     * into rich ArticleBlock items. Shared by both primary and Studio-authored secondary languages.
     */
    fun parseSmartMarkupBlocks(prefixId: String, rawText: String): List<ArticleBlock> {
        if (rawText.isBlank()) return emptyList()
        return rawText
            .replace("\r\n", "\n")
            .split(Regex("\n\\s*\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, chunk ->
                val id = "${prefixId}_$idx"
                when {
                    chunk.startsWith("## ") || chunk.startsWith("# ") -> ArticleBlock(
                        id = id,
                        type = ArticleBlockType.HEADING,
                        text = chunk.replaceFirst(Regex("^#{1,6}\\s*"), "").trim()
                    )
                    chunk.startsWith(">QUOTE:") -> ArticleBlock(
                        id = id,
                        type = ArticleBlockType.QUOTE,
                        text = chunk.removePrefix(">QUOTE:").trim()
                    )
                    chunk.startsWith("< ") || chunk.startsWith("> ") -> ArticleBlock(
                        id = id,
                        type = ArticleBlockType.QUOTE,
                        text = chunk.drop(2).trim()
                    )
                    Regex("^(---|___|\\*\\*\\*|❦)$").matches(chunk) -> ArticleBlock(
                        id = id,
                        type = ArticleBlockType.DIVIDER
                    )
                    Regex("^(NOTE|CALLOUT|TIP|FACT|BOX)\\s*[:—-].+", RegexOption.IGNORE_CASE).matches(chunk) -> {
                        val label = chunk.substringBefore(':').substringBefore('—').substringBefore('-').trim().uppercase()
                        val body = chunk.replaceFirst(Regex("^(NOTE|CALLOUT|TIP|FACT|BOX)\\s*[:—-]\\s*", RegexOption.IGNORE_CASE), "").trim()
                        ArticleBlock(
                            id = id,
                            type = ArticleBlockType.CALLOUT,
                            title = label.ifBlank { "NOTE" },
                            text = body
                        )
                    }
                    else -> ArticleBlock(
                        id = id,
                        type = ArticleBlockType.PARAGRAPH,
                        text = chunk
                    )
                }
            }
    }

    /**
     * Resolves an Article into rich ArticleBlocks. If structured blocks exist, uses them directly;
     * otherwise converts plain `body` + `pullQuote` into ArticleBlock items seamlessly.
     */
    fun resolveArticleBlocks(article: Article): List<ArticleBlock> {
        if (article.blocks.isNotEmpty()) return article.blocks
        val rawBlocks = parseSmartMarkupBlocks("${article.id}_b", article.body).toMutableList()

        if (article.pullQuote.isNotBlank() && rawBlocks.none { it.type == ArticleBlockType.QUOTE } && rawBlocks.isNotEmpty()) {
            rawBlocks.add(
                minOf(2, rawBlocks.size),
                ArticleBlock(
                    id = "${article.id}_pq",
                    type = ArticleBlockType.QUOTE,
                    text = article.pullQuote.trim()
                )
            )
        }
        return rawBlocks
    }

    fun resolveSecondaryBlocks(article: Article): List<ArticleBlock> {
        if (article.blocks.any { it.secondaryText.isNotBlank() || it.secondaryTitle.isNotBlank() }) {
            return article.blocks.mapIndexed { idx, b ->
                ArticleBlock(
                    id = "${b.id.ifBlank { "blk$idx" }}_sec",
                    type = b.type,
                    text = b.secondaryText.trim(),
                    title = b.secondaryTitle.trim()
                )
            }
        }
        return parseSmartMarkupBlocks("${article.id}_sec", article.secondaryBody)
    }

    /**
     * Breaks ultra-long unspaced tokens (e.g. massive URLs or single words > maxWordChars)
     * cleanly at safe character boundaries so narrow mobile pages never clip or freeze layout.
     */
    fun wrapOversizedWords(text: String, maxWordChars: Int = 34): String {
        if (text.length <= maxWordChars) return text
        val sb = StringBuilder(text.length + 16)
        var runLen = 0
        for (ch in text) {
            if (ch.isWhitespace()) {
                sb.append(ch)
                runLen = 0
            } else {
                if (runLen >= maxWordChars) {
                    sb.append('\u200B')
                    runLen = 0
                }
                sb.append(ch)
                runLen++
            }
        }
        return sb.toString()
    }

    /**
     * Splits a single paragraph cleanly at word boundaries to fit within `maxChars`.
     * Returns Pair(fittingHead, remainingTail), guaranteeing forward progress even on oversized words.
     */
    fun splitParagraphAtBudget(text: String, maxChars: Int): Pair<String, String> {
        val clean = text.trim()
        if (clean.length <= maxChars || maxChars <= 0) return clean to ""
        var cut = clean.lastIndexOf(' ', startIndex = maxChars.coerceAtMost(clean.lastIndex))
        if (cut < (maxChars * 0.45f).toInt()) {
            // Look for zero-width break or force clean cut on giant unbroken token
            val zwCut = clean.lastIndexOf('\u200B', startIndex = maxChars.coerceAtMost(clean.lastIndex))
            cut = if (zwCut > 8) zwCut else maxChars.coerceAtLeast(1)
        }
        val head = clean.substring(0, cut).trimEnd()
        val tail = clean.substring(cut).trimStart(' ', '\u200B', '\n')
        return head to tail
    }

    fun paginateRichBlocks(
        blocks: List<ArticleBlock>,
        charsPerPage: Int = 900
    ): List<List<ArticleBlock>> {
        if (blocks.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<MutableList<ArticleBlock>>()
        var currentPage = mutableListOf<ArticleBlock>()
        var currentCost = 0
        val minRemainingForSplit = 85

        for (rawBlock in blocks) {
            val block = if (rawBlock.type == ArticleBlockType.PARAGRAPH) {
                rawBlock.copy(text = wrapOversizedWords(rawBlock.text))
            } else rawBlock

            if (block.type == ArticleBlockType.PARAGRAPH) {
                var remainingText = block.text.trim()
                var partIndex = 0
                while (remainingText.isNotEmpty()) {
                    val overhead = if (partIndex == 0) 48 else 24
                    val availableChars = (charsPerPage - currentCost - overhead).coerceAtLeast(0)
                    if (remainingText.length <= availableChars) {
                        currentPage.add(
                            block.copy(
                                id = if (partIndex == 0) block.id else "${block.id}_cont_$partIndex",
                                text = remainingText
                            )
                        )
                        currentCost += remainingText.length + overhead
                        remainingText = ""
                    } else if (availableChars >= minRemainingForSplit) {
                        val (head, tail) = splitParagraphAtBudget(remainingText, availableChars)
                        if (head.isNotEmpty()) {
                            currentPage.add(
                                block.copy(
                                    id = if (partIndex == 0) block.id else "${block.id}_cont_$partIndex",
                                    text = head
                                )
                            )
                        }
                        if (currentPage.isNotEmpty()) pages.add(currentPage)
                        currentPage = mutableListOf()
                        currentCost = 0
                        remainingText = tail
                        partIndex++
                    } else {
                        if (currentPage.isNotEmpty()) {
                            pages.add(currentPage)
                            currentPage = mutableListOf()
                            currentCost = 0
                        } else {
                            val fallbackBudget = (charsPerPage - 48).coerceAtLeast(120)
                            val (head, tail) = splitParagraphAtBudget(remainingText, fallbackBudget)
                            currentPage.add(
                                block.copy(
                                    id = if (partIndex == 0) block.id else "${block.id}_cont_$partIndex",
                                    text = head
                                )
                            )
                            pages.add(currentPage)
                            currentPage = mutableListOf()
                            currentCost = 0
                            remainingText = tail
                            partIndex++
                        }
                    }
                }
                continue
            }

            val cost = when (block.type) {
                ArticleBlockType.INLINE_IMAGE, ArticleBlockType.VIDEO -> (charsPerPage * 0.52f).toInt()
                ArticleBlockType.QUOTE, ArticleBlockType.CALLOUT -> block.text.length + 140
                ArticleBlockType.HEADING -> block.text.length + 90
                ArticleBlockType.DIVIDER -> 60
                ArticleBlockType.PARAGRAPH -> block.text.length + 48
            }
            if (currentPage.isNotEmpty() && currentCost + cost > charsPerPage) {
                pages.add(currentPage)
                currentPage = mutableListOf()
                currentCost = 0
            }
            currentPage.add(block)
            currentCost += cost
        }
        if (currentPage.isNotEmpty()) {
            pages.add(currentPage)
        }
        return pages
    }

    fun blocksToPlainText(blocks: List<ArticleBlock>): String {
        return blocks.mapNotNull { b ->
            when (b.type) {
                ArticleBlockType.PARAGRAPH -> b.text.takeIf { it.isNotBlank() }
                ArticleBlockType.HEADING -> b.text.takeIf { it.isNotBlank() }?.let { "## $it" }
                ArticleBlockType.CALLOUT -> b.text.takeIf { it.isNotBlank() }
                else -> null
            }
        }.joinToString("\n\n")
    }

    /**
     * Generates an instant offline Magic Card brief for any article.
     */
    fun generateMagicCard(article: Article): MagicCardData {
        val resolved = resolveArticleBlocks(article)
        val proseText = buildString {
            append(article.title).append(". ")
            if (article.deck.isNotBlank()) append(article.deck).append(". ")
            resolved.forEach { b ->
                if (b.text.isNotBlank()) append(b.text).append(". ")
            }
        }
        val words = countWords(proseText)
        val mins = estimateReadMinutes(proseText)
        val quoteFromBlock = resolved.firstOrNull { it.type == ArticleBlockType.QUOTE }?.text?.trim().orEmpty()
        val authoredTakeaways = article.magicTakeaways.map { it.trim() }.filter { it.isNotBlank() }
        val coreQuote = article.magicThesis.trim()
            .ifBlank { article.pullQuote.ifBlank { quoteFromBlock } }

        val candidateSentences = resolved
            .filter { it.type == ArticleBlockType.PARAGRAPH || it.type == ArticleBlockType.CALLOUT }
            .flatMap { it.text.split(sentenceSplitRegex) }
            .map { it.trim() }
            .filter { it.length in 42..210 }
            .distinct()

        val autoTakeaways = candidateSentences
            .sortedByDescending { s ->
                var score = if (s.length in 70..155) 3 else 1
                if (s != coreQuote) score += 2
                if (s.contains("because", true) || s.contains("why", true) || s.contains("not", true)) score += 1
                score
            }
            .take(3)
            .ifEmpty {
                listOf(article.deck.ifBlank { "Open the essay to explore full commentary & references." })
            }

        val takeaways = authoredTakeaways.ifEmpty { autoTakeaways }
        val studioAuthored = article.magicThesis.isNotBlank() || authoredTakeaways.isNotEmpty()

        return MagicCardData(
            articleTitle = article.title,
            takeaways = takeaways,
            coreQuote = coreQuote,
            wordCount = words,
            readMinutes = mins,
            isStudioAuthored = studioAuthored
        )
    }

    val articleTemplates: List<ArticleTemplate> = listOf(
        ArticleTemplate(
            id = "essay",
            name = "Feature Essay",
            category = "ESSAY",
            headlineHint = "The Quiet Craft of Deliberate Systems",
            bodyScaffold = "Every enduring work begins with a decision about what to leave out. In a world overflowing with noise, editorial clarity becomes an act of respect toward the reader.\n\n## The Anatomy of Restraint\n\nWhen typography, spacing, and cadence align, the interface disappears and only thought remains on the page.\n\nTrue permanence is never loud; it waits patiently on the shelf until the reader is ready."
        ),
        ArticleTemplate(
            id = "dispatch",
            name = "Tech Dispatch",
            category = "DISPATCH",
            headlineHint = "Post-Cloud Devices & Local-First Speed",
            bodyScaffold = "Latency is the silent enemy of flow. When software lives natively in your hand with zero network round-trips, every gesture feels immediate and tactile.\n\n## Built for Offline Longevity\n\nLocal storage and deterministic rendering ensure your personal archive remains readable ten years from today."
        ),
        ArticleTemplate(
            id = "interview",
            name = "Q&A Dialogue",
            category = "INTERVIEW",
            headlineHint = "In Conversation: Building for Ten-Year Readers",
            bodyScaffold = "FOLIO: What separates a disposable feed from a collectible magazine issue?\n\nGUEST: Boundaries. A magazine has a front cover, a sequenced table of contents, and a quiet ending.\n\n## On Digital Tactility\n\nFOLIO: How do you bring paper warmth onto glass?\n\nGUEST: Through generous margins, disciplined contrast, and color modes tailored to the room's light."
        ),
        ArticleTemplate(
            id = "field",
            name = "Field Notes",
            category = "FIELD NOTES",
            headlineHint = "Observations from the Edge of the Grid",
            bodyScaffold = "06:15 AM — First light across the concrete courtyard. The air is cold enough to sharpen every contour.\n\n09:40 AM — Sketched three cover proportions using a 3:4 golden folio ratio and single-rule dividers."
        )
    )

    val issueBlueprints: List<IssueBlueprint> = listOf(
        IssueBlueprint(
            id = "blueprint-futurist",
            name = "Future Craft Quarterly",
            description = "3 ready-to-publish essays on tactile hardware, OLED minimalism & calm software.",
            coverStyle = CoverStyle.HOLO_GLASS,
            accentHex = "#0EA5E9",
            titleSuggestion = "Post-Noise Instruments",
            subtitleSuggestion = "Field dispatches on tactile hardware, local-first software, and enduring digital artifacts.",
            articles = listOf(
                Article(
                    id = "bp-art-1-${UUID.randomUUID().toString().take(5)}",
                    category = "MANIFESTO",
                    title = "Interfaces That Respect Your Horizon",
                    deck = "Why futuristic tools are abandoning notification clutter for calm, spatial precision.",
                    author = "Sora Takahashi",
                    date = currentMonthYear(),
                    pullQuote = "The future of reading is not faster scrolling—it is deeper stillness on glass.",
                    body = "For more than a decade, mobile software equated engagement with interruption. Badges, floating banners, and infinite carousels turned every quiet minute into a slot machine.\n\n## Spatial Quietude\n\nA new generation of editorial software treats the screen like machined slate: crisp hairlines, responsive margins, and optical themes tuned for daylight E-Ink or midnight AMOLED."
                ),
                Article(
                    id = "bp-art-2-${UUID.randomUUID().toString().take(5)}",
                    category = "ENGINEERING",
                    title = "Instant Publishing Without Gatekeepers",
                    deck = "How structured templates turn raw field notes into a print-grade issue in under three minutes.",
                    author = "Mira Deshmukh",
                    date = currentMonthYear(),
                    pullQuote = "When formatting takes one tap instead of an hour, writers publish more bravely.",
                    body = "Independent publishing stalls whenever layout software becomes heavier than the ideas inside it. You should not need desktop publishing suites just to assemble an anthology.\n\nWith smart paragraph pacing and automatic pull-quote extraction, rough notes become a cohesive magazine spread before your coffee cools."
                ),
                Article(
                    id = "bp-art-3-${UUID.randomUUID().toString().take(5)}",
                    category = "ARCHIVE",
                    title = "The Portable Reading Sanctuary",
                    deck = "Carrying curated PDFs and native essays side by side in a unified pocket newsstand.",
                    author = "Julian Vance",
                    date = currentMonthYear(),
                    pullQuote = "Your pocket library should feel like a private reading room, not an inbox.",
                    body = "Whether an issue arrives as an authored digital essay or an archival PDF zine, the reader deserves consistent comfort: calibrated contrast, instant table-of-contents jumping, and zero visual fatigue."
                )
            )
        ),
        IssueBlueprint(
            id = "blueprint-architecture",
            name = "Monolith Design Annual",
            description = "3 curated articles on spatial design, warm paper typography & print craft.",
            coverStyle = CoverStyle.CLASSIC,
            accentHex = "#B83A2D",
            titleSuggestion = "Matter, Grain & Measure",
            subtitleSuggestion = "Conversations with typographers, industrial designers, and independent zine makers.",
            articles = listOf(
                Article(
                    id = "bp-arch-1-${UUID.randomUUID().toString().take(5)}",
                    category = "TYPOGRAPHY",
                    title = "The Sixty-Five Character Rule",
                    deck = "Why line measure governs comprehension far more than screen resolution.",
                    author = "Clara Lindqvist",
                    date = currentMonthYear(),
                    pullQuote = "Good typography is invisible scaffolding for sustained thought.",
                    body = "Across five centuries of print, bookmakers converged on a narrow band of proportions: roughly sixty to seventy characters per line, flanked by generous thumb margins.\n\n## Adaptive Columns\n\nOn a compact phone, one focused column shines; on a tablet or foldable, splitting into a balanced two-column spread restores the rhythm of an open magazine."
                ),
                Article(
                    id = "bp-arch-2-${UUID.randomUUID().toString().take(5)}",
                    category = "MATERIALITY",
                    title = "Pigment, Sepia & Phosphor",
                    deck = "Designing optical palettes for afternoon sun, warm lamps, and pitch-black rooms.",
                    author = "Arjun Mehta",
                    date = currentMonthYear(),
                    pullQuote = "Paper never glows at midnight; digital readers must learn to dim gracefully.",
                    body = "A single static white background fails half the day. Warm sepia softens harsh blue peaks at dusk, monochrome E-Ink removes chromatic distraction, and true zero-nit AMOLED black vanishes into the bezel at night."
                )
            )
        )
    )

    fun createQuickIssueFromBlueprint(
        blueprint: IssueBlueprint,
        nextIssueNumber: String
    ): Issue {
        val now = currentMonthYear()
        return Issue(
            id = "issue-${System.currentTimeMillis()}",
            number = nextIssueNumber,
            type = IssueType.DIGITAL,
            title = blueprint.titleSuggestion,
            subtitle = blueprint.subtitleSuggestion,
            date = now,
            coverStyle = blueprint.coverStyle,
            accentHex = blueprint.accentHex,
            featuredQuote = blueprint.articles.firstOrNull()?.pullQuote ?: "",
            featuredQuoteAuthor = blueprint.articles.firstOrNull()?.author ?: "Editorial Staff",
            articles = blueprint.articles.mapIndexed { idx, a ->
                a.copy(
                    id = "art-${System.currentTimeMillis()}-$idx",
                    date = now
                )
            }
        )
    }
}
