package com.foliopress.magazine.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import com.foliopress.magazine.model.Article
import com.foliopress.magazine.model.ArticleBackgroundStyle
import com.foliopress.magazine.model.ArticleBlock
import com.foliopress.magazine.model.ArticleBlockType
import com.foliopress.magazine.model.ArticleFrameStyle
import com.foliopress.magazine.model.BilingualLanguage
import com.foliopress.magazine.model.CoverStyle
import com.foliopress.magazine.model.HighlightColor
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.IssueType
import com.foliopress.magazine.model.MediaFrameStyle
import com.foliopress.magazine.model.NewsstandSortOrder
import com.foliopress.magazine.model.NewsstandViewStyle
import com.foliopress.magazine.model.PageTurnEffect
import com.foliopress.magazine.model.ReaderFontChoice
import com.foliopress.magazine.model.ReaderLayoutMode
import com.foliopress.magazine.model.ReaderLeading
import com.foliopress.magazine.model.ReaderPreferences
import com.foliopress.magazine.model.ReaderThemeMode
import com.foliopress.magazine.model.ReaderBookmark
import com.foliopress.magazine.model.normalized
import com.foliopress.magazine.model.TextHighlightSpan
import com.foliopress.magazine.network.FolioApiClient
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

internal data class ArticleBlockDto(
    val id: String? = null,
    val type: ArticleBlockType? = null,
    val text: String? = null,
    val title: String? = null,
    val mediaUrl: String? = null,
    val caption: String? = null,
    val mediaFrame: MediaFrameStyle? = null,
    val secondaryText: String? = null,
    val secondaryTitle: String? = null
) {
    fun toModel(): ArticleBlock = ArticleBlock(
        id = id ?: "blk-${System.nanoTime()}",
        type = type ?: ArticleBlockType.PARAGRAPH,
        text = text ?: "",
        title = title ?: "",
        mediaUrl = mediaUrl ?: "",
        caption = caption ?: "",
        mediaFrame = mediaFrame ?: MediaFrameStyle.CLEAN,
        secondaryText = secondaryText ?: "",
        secondaryTitle = secondaryTitle ?: ""
    )
}

internal data class ArticleDto(
    val id: String? = null,
    val category: String? = null,
    val title: String? = null,
    val deck: String? = null,
    val author: String? = null,
    val date: String? = null,
    val imagePath: String? = null,
    val caption: String? = null,
    val pullQuote: String? = null,
    val body: String? = null,
    val backgroundStyle: ArticleBackgroundStyle? = null,
    val customBackgroundHex: String? = null,
    val backgroundImagePath: String? = null,
    val bgScrimAlpha: Float? = null,
    val frameStyle: ArticleFrameStyle? = null,
    val accentHex: String? = null,
    val fontChoice: ReaderFontChoice? = null,
    val dropCapEnabled: Boolean? = null,
    val secondaryLangLabel: String? = null,
    val secondaryTitle: String? = null,
    val secondaryBody: String? = null,
    val magicThesis: String? = null,
    val magicTakeaways: List<String>? = null,
    val blocks: List<ArticleBlockDto>? = null
) {
    fun toModel(): Article = Article(
        id = id ?: "art-${System.nanoTime()}",
        category = category ?: "ESSAY",
        title = title ?: "Untitled Article",
        deck = deck ?: "",
        author = author ?: "Editorial Staff",
        date = date ?: "",
        imagePath = imagePath ?: "",
        caption = caption ?: "",
        pullQuote = pullQuote ?: "",
        body = body ?: "",
        backgroundStyle = backgroundStyle ?: ArticleBackgroundStyle.DEFAULT,
        customBackgroundHex = customBackgroundHex ?: "#12131A",
        backgroundImagePath = backgroundImagePath ?: "",
        bgScrimAlpha = (bgScrimAlpha ?: 0.78f).coerceIn(0f, 0.96f),
        frameStyle = frameStyle ?: ArticleFrameStyle.NONE,
        accentHex = accentHex ?: "",
        fontChoice = fontChoice,
        dropCapEnabled = dropCapEnabled,
        secondaryLangLabel = secondaryLangLabel ?: "",
        secondaryTitle = secondaryTitle ?: "",
        secondaryBody = secondaryBody ?: "",
        magicThesis = magicThesis ?: "",
        magicTakeaways = magicTakeaways?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList(),
        blocks = blocks?.map { it.toModel() } ?: emptyList()
    )
}

internal data class IssueDto(
    val id: String? = null,
    val number: String? = null,
    val type: IssueType? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val date: String? = null,
    val coverStyle: CoverStyle? = null,
    val accentHex: String? = null,
    val coverImagePath: String? = null,
    val coverSvg: String? = null,
    val featuredQuote: String? = null,
    val featuredQuoteAuthor: String? = null,
    val articles: List<ArticleDto>? = null,
    val lastReadArticleIndex: Int? = null,
    val lastReadProgress: Float? = null,
    val highlightedBlocks: Map<String, List<Int>>? = null,
    val blockHighlightColors: Map<String, Map<Int, String>>? = null,
    val textHighlights: Map<String, List<TextHighlightSpan>>? = null,
    val bookmarks: List<ReaderBookmark>? = null
) {
    fun toModel(): Issue = Issue(
        id = id ?: "issue-${System.nanoTime()}",
        number = number ?: "01",
        type = IssueType.DIGITAL,
        title = title ?: "Untitled Issue",
        subtitle = subtitle ?: "",
        date = date ?: "",
        coverStyle = coverStyle ?: CoverStyle.SWISS,
        accentHex = accentHex ?: "#B83A2D",
        coverImagePath = coverImagePath ?: "",
        coverSvg = coverSvg ?: "",
        featuredQuote = featuredQuote ?: "",
        featuredQuoteAuthor = featuredQuoteAuthor ?: "",
        articles = articles?.map { it.toModel() } ?: emptyList(),
        lastReadArticleIndex = lastReadArticleIndex ?: 0,
        lastReadProgress = lastReadProgress ?: 0f,
        highlightedBlocks = highlightedBlocks ?: emptyMap(),
        blockHighlightColors = blockHighlightColors ?: emptyMap(),
        textHighlights = textHighlights.orEmpty().mapValues { (_, spans) ->
            spans.orEmpty().map { span ->
                span.copy(note = span.note.orEmpty(), tags = span.tags.orEmpty())
            }
        },
        bookmarks = bookmarks.orEmpty().map { it.normalized() }
    )
}

internal data class LocalIssueReadingState(
    val lastReadArticleIndex: Int = 0,
    val lastReadProgress: Float = 0f,
    val highlightedBlocks: Map<String, List<Int>> = emptyMap(),
    val blockHighlightColors: Map<String, Map<Int, String>> = emptyMap(),
    val textHighlights: Map<String, List<TextHighlightSpan>> = emptyMap(),
    val bookmarks: List<ReaderBookmark> = emptyList()
)

class MagazineRepository(private val context: Context) {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val savedOfflineFile: File get() = File(context.filesDir, "saved_offline_issues.json")
    private val readingStateFile: File get() = File(context.filesDir, "local_reading_state.json")
    private val prefsFile: File get() = File(context.filesDir, "reader_prefs.json")
    private val offlineMediaDir: File get() = File(context.filesDir, "offline_media").apply { mkdirs() }

    private data class ReaderPreferencesDto(
        val theme: ReaderThemeMode? = null,
        val pageEffect: PageTurnEffect? = null,
        val layoutMode: ReaderLayoutMode? = null,
        val fontChoice: ReaderFontChoice? = null,
        val fontSizeSp: Int? = null,
        val leading: ReaderLeading? = null,
        val dropCapEnabled: Boolean? = null,
        val justifiedText: Boolean? = null,
        val bilingualEnabled: Boolean? = null,
        val bilingualLanguage: BilingualLanguage? = null,
        val activeHighlightColor: HighlightColor? = null,
        val newsstandViewStyle: NewsstandViewStyle? = null,
        val newsstandSortOrder: NewsstandSortOrder? = null
    ) {
        fun toModel(): ReaderPreferences = ReaderPreferences(
            theme = theme ?: ReaderThemeMode.EINK_BW,
            pageEffect = pageEffect ?: PageTurnEffect.CURL_3D,
            layoutMode = layoutMode ?: ReaderLayoutMode.SMART_AUTO,
            fontChoice = fontChoice ?: ReaderFontChoice.SERIF,
            fontSizeSp = (fontSizeSp ?: 18).coerceIn(14, 28),
            leading = leading ?: ReaderLeading.COMFORT,
            dropCapEnabled = dropCapEnabled ?: true,
            justifiedText = justifiedText ?: false,
            bilingualEnabled = bilingualEnabled ?: false,
            bilingualLanguage = bilingualLanguage ?: BilingualLanguage.HI,
            activeHighlightColor = activeHighlightColor ?: HighlightColor.AMBER,
            newsstandViewStyle = newsstandViewStyle ?: NewsstandViewStyle.STORE_3D,
            newsstandSortOrder = newsstandSortOrder ?: NewsstandSortOrder.NEWEST
        )
    }

    /**
     * Loads ONLY the magazines explicitly saved by the user for offline reading.
     * Starts empty so no hardcoded magazines appear when offline.
     */
    fun loadSavedOfflineIssues(): List<Issue> {
        return try {
            if (!savedOfflineFile.exists()) return emptyList()
            val json = savedOfflineFile.readText()
            val type = object : TypeToken<List<IssueDto>>() {}.type
            val parsed: List<IssueDto>? = gson.fromJson(json, type)
            val stateMap = loadReadingStateMap()
            (parsed ?: emptyList()).map { dto ->
                val model = dto.toModel()
                mergeIssueReadingState(model, stateMap)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeSavedOfflineIssues(issues: List<Issue>) {
        runCatching {
            savedOfflineFile.writeText(gson.toJson(issues))
        }
    }

    fun syncAllIssuesForOffline(remoteIssues: List<Issue>, apiClient: FolioApiClient): List<Issue> {
        val stateMap = loadReadingStateMap()
        val retainedAssetsByIssue = mutableMapOf<String, MutableSet<String>>()
        val localizedList = remoteIssues.map { issue ->
            val merged = mergeIssueReadingState(issue, stateMap)
            val safeId = merged.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val issueMediaDir = File(offlineMediaDir, safeId).apply { mkdirs() }
            val retainedAssets = retainedAssetsByIssue.getOrPut(safeId) { mutableSetOf() }

            fun localize(urlOrPath: String): String {
                if (urlOrPath.isBlank()) return ""
                if (!urlOrPath.startsWith("http://") && !urlOrPath.startsWith("https://")) {
                    return urlOrPath
                }
                val key = MessageDigest.getInstance("SHA-256")
                    .digest(urlOrPath.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                    .take(20)
                val ext = urlOrPath.substringBefore('?').substringAfterLast('.', "bin").take(8)
                val dest = File(issueMediaDir, "asset_${key}.$ext")
                if (dest.exists() && dest.length() > 0L) {
                    retainedAssets.add(dest.name)
                    return dest.absolutePath
                }
                val ok = apiClient.downloadFile(urlOrPath, dest)
                return if (ok && dest.exists() && dest.length() > 0L) {
                    retainedAssets.add(dest.name)
                    dest.absolutePath
                } else {
                    urlOrPath
                }
            }

            merged.copy(
                coverImagePath = localize(merged.coverImagePath),
                articles = merged.articles.map { art ->
                    art.copy(
                        imagePath = localize(art.imagePath),
                        backgroundImagePath = localize(art.backgroundImagePath),
                        blocks = art.blocks.map { blk ->
                            // Preserve external video embed URLs (YouTube/Vimeo); localize inline images only
                            if (blk.type == ArticleBlockType.INLINE_IMAGE) {
                                blk.copy(mediaUrl = localize(blk.mediaUrl))
                            } else {
                                blk
                            }
                        }
                    )
                }
            )
        }

        writeSavedOfflineIssues(localizedList)

        // Remove assets no longer referenced by an active issue.
        val activeDirs = localizedList.map { it.id.replace(Regex("[^a-zA-Z0-9_-]"), "_") }.toSet()
        offlineMediaDir.listFiles()?.forEach { issueDir ->
            if (!issueDir.isDirectory) return@forEach
            if (!activeDirs.contains(issueDir.name)) {
                runCatching { issueDir.deleteRecursively() }
            } else {
                val retainedAssets = retainedAssetsByIssue[issueDir.name].orEmpty()
                issueDir.listFiles()?.forEach { asset ->
                    if (asset.isFile && asset.name !in retainedAssets) {
                        runCatching { asset.delete() }
                    }
                }
            }
        }
        return localizedList
    }

    fun updateSavedIssueCopyIfPresent(issue: Issue) {
        val saved = loadSavedOfflineIssues()
        if (saved.none { it.id == issue.id }) return
        val next = saved.map { if (it.id == issue.id) it.copy(
            lastReadArticleIndex = issue.lastReadArticleIndex,
            lastReadProgress = issue.lastReadProgress,
            highlightedBlocks = issue.highlightedBlocks,
            blockHighlightColors = issue.blockHighlightColors,
            textHighlights = issue.textHighlights,
            bookmarks = issue.bookmarks
        ) else it }
        writeSavedOfflineIssues(next)
    }

    fun exportReaderData(): String =
        ReaderDataBackupCodec.encode(loadReaderPreferences(), loadReadingStateMap())

    fun importReaderData(json: String): ReaderPreferences {
        val backup = ReaderDataBackupCodec.decode(json)
        val readerPreferences = requireNotNull(backup.readerPreferences)
        val readingStates = requireNotNull(backup.readingStates)
        val mergedState = loadReadingStateMap().toMutableMap().apply {
            putAll(readingStates)
        }
        readingStateFile.writeText(gson.toJson(mergedState))
        prefsFile.writeText(gson.toJson(readerPreferences))
        return readerPreferences
    }

    internal fun loadReadingStateMap(): Map<String, LocalIssueReadingState> {
        return try {
            if (!readingStateFile.exists()) return emptyMap()
            val type = object : TypeToken<Map<String, LocalIssueReadingState>>() {}.type
            val stored = gson.fromJson<Map<String, LocalIssueReadingState>>(readingStateFile.readText(), type)
                ?: emptyMap()
            stored.mapValues { (_, state) ->
                state.copy(
                    textHighlights = state.textHighlights.orEmpty().mapValues { (_, spans) ->
                        spans.orEmpty().map { span ->
                            span.copy(note = span.note.orEmpty(), tags = span.tags.orEmpty())
                        }
                    },
                    bookmarks = state.bookmarks.orEmpty().map { it.normalized() }
                )
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveIssueReadingState(
        issueId: String,
        articleIndex: Int,
        progress: Float,
        highlightedBlocks: Map<String, List<Int>>,
        blockHighlightColors: Map<String, Map<Int, String>>,
        textHighlights: Map<String, List<TextHighlightSpan>> = emptyMap(),
        bookmarks: List<ReaderBookmark> = emptyList()
    ) {
        runCatching {
            val map = loadReadingStateMap().toMutableMap()
            map[issueId] = LocalIssueReadingState(
                lastReadArticleIndex = articleIndex,
                lastReadProgress = progress,
                highlightedBlocks = highlightedBlocks,
                blockHighlightColors = blockHighlightColors,
                textHighlights = textHighlights,
                bookmarks = bookmarks
            )
            readingStateFile.writeText(gson.toJson(map))
        }
    }

    internal fun mergeIssueReadingState(issue: Issue, stateMap: Map<String, LocalIssueReadingState>): Issue {
        val local = stateMap[issue.id] ?: return issue
        return issue.copy(
            lastReadArticleIndex = local.lastReadArticleIndex,
            lastReadProgress = local.lastReadProgress,
            highlightedBlocks = local.highlightedBlocks,
            blockHighlightColors = local.blockHighlightColors,
            textHighlights = local.textHighlights,
            bookmarks = local.bookmarks
        )
    }

    fun loadReaderPreferences(): ReaderPreferences {
        return try {
            if (!prefsFile.exists()) {
                ReaderPreferences()
            } else {
                val dto = gson.fromJson(prefsFile.readText(), ReaderPreferencesDto::class.java)
                dto?.toModel() ?: ReaderPreferences()
            }
        } catch (_: Exception) {
            ReaderPreferences()
        }
    }

    fun saveReaderPreferences(prefs: ReaderPreferences) {
        runCatching {
            prefsFile.writeText(gson.toJson(prefs))
        }
    }

    /**
     * Renders a crisp 1080x1350 editorial Quote Card PNG for sharing highlights & pull quotes.
     */
    fun renderQuoteCardPng(
        issueTitle: String,
        issueNumber: String,
        articleTitle: String,
        author: String,
        quoteText: String,
        accentHex: String
    ): File? {
        return try {
            val w = 1080
            val h = 1350
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#0B0C10"))

            val accentInt = runCatching { Color.parseColor(accentHex) }
                .getOrDefault(Color.parseColor("#B83A2D"))

            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInt }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2A2D37")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRect(56f, 56f, w - 56f, h - 56f, borderPaint)
            canvas.drawRect(56f, 56f, 70f, h - 56f, accentPaint)

            val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#9CA3AF")
                textSize = 26f
                typeface = Typeface.MONOSPACE
            }
            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F7F5F0")
                textSize = 52f
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F7F5F0")
                textSize = 34f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }

            canvas.drawText("FOLIO // PRESS   •   ISSUE $issueNumber", 112f, 134f, monoPaint)

            val cleanQuote = "“${quoteText.trim('“', '”', '"', ' ')}”"
            val qLayout = StaticLayout.Builder
                .obtain(cleanQuote, 0, cleanQuote.length, quotePaint, w - 224)
                .setLineSpacing(10f, 1.15f)
                .build()
            canvas.save()
            val qTop = maxOf(250f, (h - qLayout.height) / 2f - 40f)
            canvas.translate(112f, qTop)
            qLayout.draw(canvas)
            canvas.restore()

            canvas.drawText(articleTitle.take(44), 112f, h - 180f, titlePaint)
            canvas.drawText(
                "${issueTitle.uppercase().take(28)}  —  ${author.uppercase()}",
                112f,
                h - 130f,
                monoPaint
            )

            val outFile = File(context.cacheDir, "folio_quote_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bmp.recycle()
            outFile
        } catch (_: Exception) {
            null
        }
    }
}
