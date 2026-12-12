package com.foliopress.magazine.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import com.foliopress.magazine.ui.components.rememberVideoThumbnailBitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.foliopress.magazine.engine.SmartEditorialEngine
import com.foliopress.magazine.model.Article
import com.foliopress.magazine.model.ArticleBackgroundStyle
import com.foliopress.magazine.model.ArticleBlock
import com.foliopress.magazine.model.ArticleBlockType
import com.foliopress.magazine.model.ArticleFrameStyle
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.MediaFrameStyle
import com.foliopress.magazine.model.PageTurnEffect
import com.foliopress.magazine.model.ReaderFontChoice
import com.foliopress.magazine.model.ReaderLayoutMode
import com.foliopress.magazine.model.ReaderLeading
import com.foliopress.magazine.model.ReaderPreferences
import com.foliopress.magazine.model.ReaderThemeMode
import com.foliopress.magazine.model.matchesSameLocation
import com.foliopress.magazine.ui.components.MagazineCoverView
import com.foliopress.magazine.ui.components.rememberLocalImageBitmap
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import com.foliopress.magazine.engine.MagicCardData
import com.foliopress.magazine.model.BilingualLanguage
import com.foliopress.magazine.model.HighlightColor
import com.foliopress.magazine.model.ReaderBookmark
import com.foliopress.magazine.model.TextHighlightSpan
import com.foliopress.magazine.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlin.math.sin

private class ReaderSelectionToolbar(
    private val onShowMenu: (Rect, (() -> Unit)?) -> Unit,
    private val onHideMenu: () -> Unit
) : TextToolbar {
    override var status: TextToolbarStatus = TextToolbarStatus.Hidden
        private set

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        status = TextToolbarStatus.Shown
        onShowMenu(rect, onCopyRequested)
    }

    override fun hide() {
        status = TextToolbarStatus.Hidden
        onHideMenu()
    }
}

private data class BlockActionTarget(
    val articleId: String,
    val articleTitle: String,
    val author: String,
    val blockIndex: Int,
    val block: ArticleBlock
)

private val LocalSelectionBlockIndexObserved = compositionLocalOf<(Int) -> Unit> { {} }
private val SelectionBlockIndexPattern = Regex("""(?:^|:)b(\d+)(?:$|:)""")

private sealed interface MagazinePageUnit {
    data object CoverPage : MagazinePageUnit
    data class ArticlePage(
        val articleIndex: Int,
        val article: Article,
        val pageInArticle: Int,
        val totalPagesInArticle: Int,
        val blocks: List<ArticleBlock>
    ) : MagazinePageUnit
}

private data class ResolvedArticlePalette(
    val bg: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val card: Color,
    val accent: Color
)

@Composable
private fun resolveArticlePalette(
    article: Article,
    issueAccentHex: String,
    readerTheme: ReaderThemeMode
): ResolvedArticlePalette {
    val accentHex = article.accentHex.ifBlank { issueAccentHex }
    val customAccent = parseHexColor(accentHex, readerTheme.defaultAccentColor)
    val effectiveAccent = if (readerTheme == ReaderThemeMode.EDITORIAL_COLOR ||
        readerTheme == ReaderThemeMode.CYBER_AMBER ||
        article.backgroundStyle != ArticleBackgroundStyle.DEFAULT
    ) customAccent else readerTheme.defaultAccentColor

    return when (article.backgroundStyle) {
        ArticleBackgroundStyle.DEFAULT -> ResolvedArticlePalette(
            bg = readerTheme.bgColor,
            text = readerTheme.textColor,
            muted = readerTheme.mutedColor,
            border = readerTheme.borderColor,
            card = readerTheme.cardColor,
            accent = effectiveAccent
        )
        ArticleBackgroundStyle.CUSTOM_COLOR -> {
            val bg = parseHexColor(article.customBackgroundHex, Color(0xFF12131A))
            val isDark = bg.luminance() < 0.45f
            ResolvedArticlePalette(
                bg = bg,
                text = if (isDark) Color(0xFFF3F4F6) else Color(0xFF141414),
                muted = if (isDark) Color(0xFF9CA3AF) else Color(0xFF5A5751),
                border = if (isDark) Color(0xFF2B2E3B) else Color(0xFFD6D2C9),
                card = if (isDark) Color(0xFF1C1E26) else Color(0xFFEBE7DD),
                accent = effectiveAccent
            )
        }
        else -> {
            val bg = Color(article.backgroundStyle.bgHex ?: readerTheme.bgHex)
            val txt = Color(article.backgroundStyle.textHex ?: readerTheme.textHex)
            val mut = Color(article.backgroundStyle.mutedHex ?: readerTheme.mutedHex)
            val isDark = article.backgroundStyle.isDark ?: readerTheme.isDark
            ResolvedArticlePalette(
                bg = bg,
                text = txt,
                muted = mut,
                border = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f),
                card = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f),
                accent = effectiveAccent
            )
        }
    }
}

@Composable
fun KindleReaderScreen(
    issue: Issue,
    initialArticleIndex: Int,
    initialBookmark: ReaderBookmark? = null,
    prefs: ReaderPreferences,
    onClose: () -> Unit,
    onThemeChange: (ReaderThemeMode) -> Unit,
    onPageEffectChange: (PageTurnEffect) -> Unit,
    onLayoutChange: (ReaderLayoutMode) -> Unit,
    onFontChange: (ReaderFontChoice) -> Unit,
    onFontSizeDelta: (Int) -> Unit,
    onLeadingChange: (ReaderLeading) -> Unit,
    onToggleDropCap: () -> Unit,
    onToggleJustified: () -> Unit,
    onToggleBilingual: () -> Unit,
    onBilingualLangChange: (BilingualLanguage) -> Unit,
    onActiveHighlightColorChange: (HighlightColor) -> Unit,
    onSetBlockHighlight: (articleId: String, blockIndex: Int, colorHex: String?) -> Unit,
    onAddTextHighlight: (articleId: String, blockIndex: Int, snippet: String, colorHex: String) -> Unit,
    onUpdateTextHighlightColor: (articleId: String, highlightId: String, newColorHex: String) -> Unit = { _, _, _ -> },
    onUpdateTextHighlightAnnotations: (articleId: String, highlightId: String, note: String, tags: List<String>) -> Unit = { _, _, _, _ -> },
    onRemoveTextHighlightPortion: (articleId: String, blockIndex: Int, snippet: String) -> Unit = { _, _, _ -> },
    onRemoveTextHighlight: (articleId: String, highlightId: String) -> Unit,
    onToggleHighlight: (articleId: String, blockIndex: Int) -> Unit,
    onAddBookmark: (ReaderBookmark) -> Unit,
    onRemoveBookmark: (bookmarkId: String) -> Unit,
    onUpdateBookmark: (bookmarkId: String, label: String, note: String, tags: List<String>) -> Unit,
    onExportReaderData: () -> Unit,
    onImportReaderData: () -> Unit,
    onShareQuoteCard: (articleTitle: String, author: String, quoteText: String) -> Unit,
    onProgressUpdate: (articleIndex: Int, progress: Float) -> Unit
) {
    val theme = prefs.theme
    val accentColor = if (theme == ReaderThemeMode.EDITORIAL_COLOR || theme == ReaderThemeMode.CYBER_AMBER) {
        parseHexColor(issue.accentHex, theme.defaultAccentColor)
    } else {
        theme.defaultAccentColor
    }

    var activeArticleIndex by remember(issue.id, initialBookmark?.id) {
        mutableIntStateOf(initialArticleIndex.coerceIn(0, maxOf(0, issue.articles.lastIndex)))
    }
    var tocJumpNonce by remember(issue.id, initialBookmark?.id) {
        mutableIntStateOf(if (initialBookmark == null) 0 else 1)
    }
    var tocJumpBlockIndex by remember(issue.id, initialBookmark?.id) {
        mutableStateOf(initialBookmark?.blockIndex?.takeIf { initialBookmark.passageText.isNotBlank() && it >= 0 })
    }
    var tocJumpSnippet by remember(issue.id, initialBookmark?.id) {
        mutableStateOf(initialBookmark?.passageText?.takeIf { it.isNotBlank() })
    }
    var tocJumpPageIndex by remember(issue.id, initialBookmark?.id) {
        mutableStateOf(initialBookmark?.pageIndex?.takeIf { initialBookmark.passageText.isBlank() && it >= 0 })
    }
    var tocJumpPageCount by remember(issue.id, initialBookmark?.id) {
        mutableStateOf(initialBookmark?.pageCount?.takeIf { initialBookmark.pageIndex >= 0 })
    }
    var tocJumpProgress by remember(issue.id, initialBookmark?.id) {
        mutableStateOf(initialBookmark?.progress?.takeIf { initialBookmark.passageText.isBlank() })
    }
    var focusedBlockKey by remember(issue.id, initialBookmark?.id) {
        mutableStateOf(initialBookmark?.let { "${it.articleId}:${it.blockIndex}" })
    }
    val highlightedSpanBounds = remember(issue.id) {
        mutableStateMapOf<String, List<Pair<TextHighlightSpan, List<Rect>>>>()
    }
    var hudVisible by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showTocDrawer by remember { mutableStateOf(false) }
    var activeVideoModal by remember { mutableStateOf<ArticleBlock?>(null) }
    var activeImageModal by remember { mutableStateOf<ArticleBlock?>(null) }

    var progressFraction by remember(issue.id, initialBookmark?.id) {
        mutableFloatStateOf((initialBookmark?.progress ?: issue.lastReadProgress).coerceIn(0f, 1f))
    }
    var currentBookPageIndex by remember(issue.id, initialBookmark?.id) {
        mutableIntStateOf(initialBookmark?.pageIndex?.coerceAtLeast(0) ?: 0)
    }
    var currentBookPageCount by remember(issue.id, initialBookmark?.id) {
        mutableIntStateOf(initialBookmark?.pageCount?.coerceAtLeast(0) ?: 0)
    }
    var footerLocationText by remember { mutableStateOf("") }
    var footerRemainingText by remember { mutableStateOf("") }

    // Text Selection Context Menu + Reader Modals
    var showMagicCard by remember { mutableStateOf(false) }
    var activeHighlightedSpanTarget by remember { mutableStateOf<TextHighlightSpan?>(null) }
    var activeBookmarkTarget by remember { mutableStateOf<ReaderBookmark?>(null) }
    var blockInspectorTarget by remember { mutableStateOf<BlockActionTarget?>(null) }
    var drawerTabIndex by remember { mutableIntStateOf(0) }
    var selectedHighlightTag by remember(issue.id) { mutableStateOf<String?>(null) }
    var selectedTextBlock by remember(issue.id, initialBookmark?.id) { mutableStateOf<Pair<String, Int>?>(null) }
    var clearSelectionNonce by remember(issue.id) { mutableIntStateOf(0) }

    var selectionMenuRect by remember { mutableStateOf<Rect?>(null) }
    var selectionOnCopy by remember { mutableStateOf<(() -> Unit)?>(null) }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val readerTextToolbar = remember {
        ReaderSelectionToolbar(
            onShowMenu = { rect, onCopy ->
                selectionMenuRect = rect
                selectionOnCopy = onCopy
            },
            onHideMenu = {
                selectionMenuRect = null
                selectionOnCopy = null
            }
        )
    }

    fun searchOnline(query: String) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return
        val searchUri = Uri.parse("https://www.google.com/search")
            .buildUpon()
            .appendQueryParameter("q", cleanQuery)
            .build()
        context.startActivity(Intent(Intent.ACTION_VIEW, searchUri))
    }

    fun dismissSelectionCompletely() {
        readerTextToolbar.hide()
        focusManager.clearFocus(force = true)
        selectedTextBlock = null
        clearSelectionNonce += 1
    }

    fun extractSelectionText(keepClipboard: Boolean = false): String {
        val prev = clipboardManager.getText()
        selectionOnCopy?.invoke()
        val copied = clipboardManager.getText()?.text?.trim().orEmpty()
        if (!keepClipboard && prev != null && copied != prev.text) {
            clipboardManager.setText(prev)
        }
        return copied
    }

    val currentReadingArticle = issue.articles.getOrNull(activeArticleIndex)
    val currentHasBilingual = currentReadingArticle?.hasBilingualContent() == true
    val highlighterPenMode = false

    fun saveReadingPositionBookmark() {
        val article = currentReadingArticle ?: return
        onAddBookmark(
            ReaderBookmark(
                articleId = article.id,
                articleIndex = activeArticleIndex,
                label = if (currentBookPageCount > 0) {
                    "Page ${currentBookPageIndex + 1}"
                } else {
                    "Reading position ${(progressFraction * 100).roundToInt()}%"
                },
                progress = progressFraction,
                pageIndex = currentBookPageIndex.takeIf { currentBookPageCount > 0 } ?: -1,
                pageCount = currentBookPageCount
            )
        )
    }

    val currentPosition = currentReadingArticle?.let { article ->
        ReaderBookmark(
            articleId = article.id,
            progress = progressFraction,
            pageIndex = currentBookPageIndex.takeIf { currentBookPageCount > 0 } ?: -1
        )
    }
    val currentPositionBookmark = currentPosition?.let { position ->
        issue.bookmarks.firstOrNull { it.matchesSameLocation(position) }
    }

    fun selectedBlockIndex(article: Article, snippet: String): Int {
        val blocks = SmartEditorialEngine.resolveArticleBlocks(article)
        val headerHit = article.title.contains(snippet, ignoreCase = true) ||
            article.deck.contains(snippet, ignoreCase = true)
        return blocks.indexOfFirst {
            it.text.contains(snippet, ignoreCase = true) || it.title.contains(snippet, ignoreCase = true)
        }.takeIf { it >= 0 } ?: if (headerHit) -1 else 0
    }

    fun selectedBlockIndexForText(article: Article, snippet: String): Int =
        selectedTextBlock?.takeIf { it.first == article.id }?.second
            ?: selectedBlockIndex(article, snippet)

    LaunchedEffect(
        hudVisible,
        activeArticleIndex,
        showSettingsSheet,
        showTocDrawer,
        selectionMenuRect,
        activeHighlightedSpanTarget,
        showMagicCard,
        activeImageModal,
        activeVideoModal,
        activeBookmarkTarget
    ) {
        if (hudVisible &&
            !showSettingsSheet &&
            !showTocDrawer &&
            selectionMenuRect == null &&
            activeHighlightedSpanTarget == null &&
            !showMagicCard &&
            activeImageModal == null &&
            activeVideoModal == null &&
            activeBookmarkTarget == null
        ) {
            delay(3200L)
            hudVisible = false
        }
    }

    BackHandler(enabled = showTocDrawer) {
        showTocDrawer = false
    }

    LaunchedEffect(selectionMenuRect) {
        if (selectionMenuRect != null) {
            hudVisible = false
        }
    }

    LaunchedEffect(activeArticleIndex) {
        showTocDrawer = false
        selectedTextBlock = null
    }

    LaunchedEffect(focusedBlockKey, tocJumpNonce) {
        if (focusedBlockKey != null) {
            delay(1900L)
            focusedBlockKey = null
        }
    }

    val reportHighlightBounds: (String, List<Pair<TextHighlightSpan, List<Rect>>>) -> Unit = { key, entries ->
        if (entries.isEmpty()) {
            highlightedSpanBounds.remove(key)
        } else {
            highlightedSpanBounds[key] = entries
        }
    }

    activeHighlightedSpanTarget?.let { span ->
        HighlightedSpanPopupDialog(
            span = span,
            theme = theme,
            accent = accentColor,
            onChangeColor = { hex ->
                onUpdateTextHighlightColor(span.articleId, span.id, hex)
                activeHighlightedSpanTarget = span.copy(colorHex = hex)
            },
            onSaveAnnotations = { note, tags ->
                onUpdateTextHighlightAnnotations(span.articleId, span.id, note, tags)
                activeHighlightedSpanTarget = span.copy(note = note.trim(), tags = tags)
            },
            onRemove = {
                onRemoveTextHighlight(span.articleId, span.id)
                activeHighlightedSpanTarget = null
            },
            onSearchOnline = {
                activeHighlightedSpanTarget = null
                searchOnline(span.text)
            },
            onDismiss = { activeHighlightedSpanTarget = null }
        )
    }

    activeBookmarkTarget?.let { bookmark ->
        BookmarkEditorDialog(
            bookmark = bookmark,
            theme = theme,
            accent = accentColor,
            onSave = { label, note, tags ->
                onUpdateBookmark(bookmark.id, label, note, tags)
                activeBookmarkTarget = null
            },
            onDismiss = { activeBookmarkTarget = null }
        )
    }

    if (showMagicCard && currentReadingArticle != null) {
        MagicCardDialog(
            article = currentReadingArticle,
            theme = theme,
            accent = accentColor,
            onShareQuote = { q -> onShareQuoteCard(currentReadingArticle.title, currentReadingArticle.author, q) },
            onDismiss = { showMagicCard = false }
        )
    }

    blockInspectorTarget?.let { target ->
        val currentHex = issue.blockHighlightColors[target.articleId]?.get(target.blockIndex)
            ?: if (issue.highlightedBlocks[target.articleId]?.contains(target.blockIndex) == true) {
                HighlightColor.AMBER.hex
            } else {
                null
            }
        BlockInspectorDialog(
            block = target.block,
            currentHighlightHex = currentHex,
            theme = theme,
            accent = accentColor,
            onPickColor = { hex ->
                onSetBlockHighlight(target.articleId, target.blockIndex, hex)
                blockInspectorTarget = null
            },
            onShareQuote = {
                onShareQuoteCard(target.articleTitle, target.author, target.block.text)
                blockInspectorTarget = null
            },
            onDismiss = { blockInspectorTarget = null }
        )
    }

    activeVideoModal?.let { videoBlock ->
        VideoTheaterDialog(
            videoBlock = videoBlock,
            onDismiss = { activeVideoModal = null }
        )
    }

    // Fullscreen Pinch-to-Zoom Inline Image Lightbox
    activeImageModal?.let { imgBlock ->
        ImageLightboxDialog(
            imageBlock = imgBlock,
            onDismiss = { activeImageModal = null }
        )
    }

    CompositionLocalProvider(
        LocalTextToolbar provides readerTextToolbar,
        LocalSelectionBlockIndexObserved provides { blockIndex ->
            currentReadingArticle?.let { selectedTextBlock = it.id to blockIndex }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.bgColor)
        ) {
            val screenDensity = LocalDensity.current
            val screenHeightPx = with(screenDensity) { maxHeight.toPx() }
            val topSafePx = with(screenDensity) { 68.dp.toPx() }
            val bottomSafePx = with(screenDensity) { 140.dp.toPx() }
        val articles = issue.articles
        val currentArticle = articles.getOrNull(activeArticleIndex)
        if (articles.isEmpty() || currentArticle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { hudVisible = !hudVisible },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No articles in this issue yet.",
                    color = theme.mutedColor,
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp
                )
            }
        } else {
            if (prefs.pageEffect == PageTurnEffect.SCROLL) {
                ScrollArticleCanvas(
                    issue = issue,
                    article = currentArticle,
                    articleIndex = activeArticleIndex,
                    totalArticles = articles.size,
                    tocJumpNonce = tocJumpNonce,
                    tocJumpBlockIndex = tocJumpBlockIndex,
                    tocJumpSnippet = tocJumpSnippet,
                    tocJumpProgress = tocJumpProgress,
                    focusedBlockKey = focusedBlockKey,
                    prefs = prefs,
                    theme = theme,
                    clearSelectionNonce = clearSelectionNonce,
                    highlighterPenMode = highlighterPenMode,
                    onTapCanvas = {
                        if (selectionMenuRect != null) {
                            dismissSelectionCompletely()
                        } else if (showSettingsSheet || showTocDrawer) {
                            showSettingsSheet = false
                            showTocDrawer = false
                        } else {
                            hudVisible = !hudVisible
                        }
                    },
                    onDismissSelection = ::dismissSelectionCompletely,
                    onTapHighlightedSpan = { span -> activeHighlightedSpanTarget = span },
                    onReportHighlightBounds = reportHighlightBounds,
                    onTapBlockInHighlighter = { idx ->
                        val existingHex = issue.blockHighlightColors[currentArticle.id]?.get(idx)
                            ?: if (issue.highlightedBlocks[currentArticle.id]?.contains(idx) == true) HighlightColor.AMBER.hex else null
                        val nextHex = if (existingHex.equals(prefs.activeHighlightColor.hex, ignoreCase = true)) null else prefs.activeHighlightColor.hex
                        onSetBlockHighlight(currentArticle.id, idx, nextHex)
                    },
                    onLongPressBlock = { idx, blk ->
                        blockInspectorTarget = BlockActionTarget(
                            articleId = currentArticle.id,
                            articleTitle = currentArticle.title,
                            author = currentArticle.author,
                            blockIndex = idx,
                            block = blk
                        )
                    },
                    onShareQuote = { q -> onShareQuoteCard(currentArticle.title, currentArticle.author, q) },
                    onOpenImage = { blk -> activeImageModal = blk },
                    onOpenVideo = { blk -> activeVideoModal = blk },
                    onPrevArticle = { if (activeArticleIndex > 0) {
                        activeArticleIndex -= 1
                        tocJumpBlockIndex = null
                        tocJumpSnippet = null
                        tocJumpPageIndex = null
                        tocJumpPageCount = null
                        tocJumpProgress = null
                        focusedBlockKey = null
                        tocJumpNonce += 1
                    } },
                    onNextArticle = { if (activeArticleIndex < articles.lastIndex) {
                        activeArticleIndex += 1
                        tocJumpBlockIndex = null
                        tocJumpSnippet = null
                        tocJumpPageIndex = null
                        tocJumpPageCount = null
                        tocJumpProgress = null
                        focusedBlockKey = null
                        tocJumpNonce += 1
                    } },
                    onScrollProgress = { frac ->
                        currentBookPageCount = 0
                        progressFraction = frac
                        footerLocationText = "Article ${activeArticleIndex + 1} of ${articles.size}"
                        val mins = SmartEditorialEngine.estimateReadMinutes(currentArticle.body)
                        val rem = maxOf(0, kotlin.math.ceil(mins * (1f - frac)).toInt())
                        footerRemainingText = if (rem == 0) "Finished" else "$rem min left"
                        onProgressUpdate(activeArticleIndex, frac)
                    }
                )
            } else {
                BookPagedIssueCanvas(
                    issue = issue,
                    articles = articles,
                    requestedArticleIndex = activeArticleIndex,
                    tocJumpNonce = tocJumpNonce,
                    tocJumpBlockIndex = tocJumpBlockIndex,
                    tocJumpSnippet = tocJumpSnippet,
                    tocJumpPageIndex = tocJumpPageIndex,
                    tocJumpPageCount = tocJumpPageCount,
                    tocJumpProgress = tocJumpProgress,
                    focusedBlockKey = focusedBlockKey,
                    clearSelectionNonce = clearSelectionNonce,
                    prefs = prefs,
                    theme = theme,
                    highlighterPenMode = highlighterPenMode,
                    onPageFlipped = {
                        hudVisible = false
                        showTocDrawer = false
                    },
                    onTapCenter = {
                        if (selectionMenuRect != null) {
                            dismissSelectionCompletely()
                        } else if (showSettingsSheet || showTocDrawer) {
                            showSettingsSheet = false
                            showTocDrawer = false
                        } else {
                            hudVisible = !hudVisible
                        }
                    },
                    onDismissSelection = ::dismissSelectionCompletely,
                    onTapHighlightedSpan = { span -> activeHighlightedSpanTarget = span },
                    onReportHighlightBounds = reportHighlightBounds,
                    onTapBlockInHighlighter = { artId, blkIdx ->
                        val existingHex = issue.blockHighlightColors[artId]?.get(blkIdx)
                            ?: if (issue.highlightedBlocks[artId]?.contains(blkIdx) == true) HighlightColor.AMBER.hex else null
                        val nextHex = if (existingHex.equals(prefs.activeHighlightColor.hex, ignoreCase = true)) null else prefs.activeHighlightColor.hex
                        onSetBlockHighlight(artId, blkIdx, nextHex)
                    },
                    onLongPressBlock = { artId, artTitle, artAuthor, blkIdx, blk ->
                        blockInspectorTarget = BlockActionTarget(
                            articleId = artId,
                            articleTitle = artTitle,
                            author = artAuthor,
                            blockIndex = blkIdx,
                            block = blk
                        )
                    },
                    onShareQuote = onShareQuoteCard,
                    onOpenImage = { blk -> activeImageModal = blk },
                    onOpenVideo = { blk -> activeVideoModal = blk },
                    onActiveArticleChanged = { idx -> activeArticleIndex = idx },
                    onBookProgress = { pageIdx, totalPages, artIdx, _, artBody ->
                        currentBookPageIndex = pageIdx
                        currentBookPageCount = totalPages
                        val frac = if (totalPages <= 1) 1f else (pageIdx + 1).toFloat() / totalPages.toFloat()
                        progressFraction = frac
                        footerLocationText = if (pageIdx == 0) "Cover • $totalPages pgs" else "Pg $pageIdx/${totalPages - 1}"
                        val mins = if (artBody.isNotBlank()) SmartEditorialEngine.estimateReadMinutes(artBody) else 1
                        footerRemainingText = "${prefs.pageEffect.shortLabel} • ${mins}m"
                        onProgressUpdate(artIdx, frac)
                    }
                )
            }
        }

        // Top Collapsible Reader HUD
        AnimatedVisibility(
            visible = hudVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = theme.bgColor.copy(alpha = 0.95f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(onClick = onClose) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Gallery",
                                    tint = theme.textColor
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ISSUE ${issue.number} // ${issue.title.uppercase()}",
                                    color = theme.mutedColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = issue.articles.getOrNull(activeArticleIndex)?.title ?: issue.title,
                                    color = theme.textColor,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentReadingArticle != null) {
                                IconButton(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics {
                                            contentDescription = if (currentPositionBookmark == null) {
                                                "Bookmark this reading position"
                                            } else {
                                                "Remove bookmark at current reading position"
                                            }
                                        },
                                    onClick = {
                                        currentPositionBookmark?.let { onRemoveBookmark(it.id) }
                                            ?: saveReadingPositionBookmark()
                                    }
                                ) {
                                    Canvas(modifier = Modifier.size(22.dp)) {
                                        val bookmarkShape = Path().apply {
                                            moveTo(0f, 0f)
                                            lineTo(size.width, 0f)
                                            lineTo(size.width, size.height)
                                            lineTo(size.width / 2f, size.height * 0.72f)
                                            lineTo(0f, size.height)
                                            close()
                                        }
                                        drawPath(
                                            bookmarkShape,
                                            if (currentPositionBookmark == null) theme.mutedColor else accentColor
                                        )
                                    }
                                }
                                ReaderHudChip(
                                    label = "✦ Brief",
                                    active = showMagicCard,
                                    theme = theme,
                                    accent = accentColor,
                                    onClick = {
                                        showSettingsSheet = false
                                        showTocDrawer = false
                                        showMagicCard = true
                                    }
                                )
                            }
                            if (currentHasBilingual) {
                                ReaderHudChip(
                                    label = "あ/A",
                                    active = prefs.bilingualEnabled,
                                    theme = theme,
                                    accent = accentColor,
                                    onClick = onToggleBilingual
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (showSettingsSheet) accentColor.copy(alpha = 0.2f) else theme.cardColor)
                                    .border(0.75.dp, if (showSettingsSheet) accentColor else theme.borderColor, RoundedCornerShape(10.dp))
                                    .clickable {
                                        showTocDrawer = false
                                        showSettingsSheet = !showSettingsSheet
                                    }
                                    .semantics {
                                        contentDescription = "Reader display settings"
                                        role = Role.Button
                                        stateDescription = if (showSettingsSheet) "Open" else "Closed"
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "Aa",
                                    color = theme.textColor,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }

                            if (issue.articles.isNotEmpty()) {
                                IconButton(
                                    modifier = Modifier.size(48.dp),
                                    onClick = {
                                        showSettingsSheet = false
                                        showTocDrawer = !showTocDrawer
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.List,
                                        contentDescription = "Contents",
                                        tint = theme.textColor
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.75.dp, color = theme.borderColor)
                }
            }
        }

        // Bottom Progress Bar
        AnimatedVisibility(
            visible = hudVisible,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = theme.bgColor.copy(alpha = 0.96f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(thickness = 0.75.dp, color = theme.borderColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = footerLocationText,
                            color = theme.mutedColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(theme.cardColor)
                                .semantics {
                                    contentDescription = "Reading progress"
                                    progressBarRangeInfo = ProgressBarRangeInfo(
                                        progressFraction.coerceIn(0f, 1f),
                                        0f..1f
                                    )
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressFraction.coerceIn(0.04f, 1f))
                                    .clip(RoundedCornerShape(50))
                                    .background(accentColor)
                            )
                        }
                        Text(
                            text = footerRemainingText,
                            color = theme.mutedColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }

        // Contextual floating selection actions.
        selectionMenuRect?.let { rect ->
            val menuHeightPx = with(screenDensity) { 60.dp.toPx() }
            val preferAbove = rect.top > topSafePx + menuHeightPx + 18f
            val rawY = if (preferAbove) (rect.top - menuHeightPx - 14f) else (rect.bottom + 14f)
            val clampedY = rawY.coerceIn(topSafePx, maxOf(topSafePx, screenHeightPx - bottomSafePx)).toInt()
            val activeArtId = currentReadingArticle?.id.orEmpty()
            val overlappingSpans = highlightedSpanBounds.values
                .flatten()
                .filter { (span, lineRects) ->
                    span.articleId == activeArtId && rectsMeaningfullyOverlap(rect, lineRects)
                }
                .map { it.first }
                .distinctBy { it.id }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, clampedY) }
                    .padding(horizontal = 12.dp)
                    .zIndex(35f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = theme.bgColor.copy(alpha = 0.98f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                    shadowElevation = 20.dp,
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReaderHudChip(
                            label = "Highlight",
                            active = true,
                            theme = theme,
                            accent = parseHexColor(prefs.activeHighlightColor.hex, accentColor),
                            enabled = currentReadingArticle != null,
                            onClick = {
                                val art = currentReadingArticle ?: return@ReaderHudChip
                                val snippet = extractSelectionText(keepClipboard = false)
                                if (snippet.isNotBlank()) {
                                    onAddTextHighlight(
                                        art.id,
                                        selectedBlockIndexForText(art, snippet),
                                        snippet,
                                        prefs.activeHighlightColor.hex
                                    )
                                }
                                dismissSelectionCompletely()
                            }
                        )
                        ReaderHudChip(
                            label = "Bookmark",
                            active = false,
                            theme = theme,
                            accent = accentColor,
                            enabled = currentReadingArticle != null,
                            onClick = {
                                val art = currentReadingArticle ?: return@ReaderHudChip
                                val snippet = extractSelectionText(keepClipboard = false)
                                if (snippet.isNotBlank()) {
                                    onAddBookmark(
                                        ReaderBookmark(
                                            articleId = art.id,
                                            articleIndex = activeArticleIndex,
                                            blockIndex = selectedBlockIndexForText(art, snippet),
                                            passageText = snippet,
                                            label = snippet.take(48),
                                            progress = progressFraction,
                                            pageIndex = currentBookPageIndex.takeIf { currentBookPageCount > 0 } ?: -1,
                                            pageCount = currentBookPageCount
                                        )
                                    )
                                }
                                dismissSelectionCompletely()
                            }
                        )
                        if (overlappingSpans.isNotEmpty() && currentReadingArticle != null) {
                            ReaderHudChip(
                                label = "Clear",
                                active = false,
                                theme = theme,
                                accent = Color(0xFFEF4444),
                                onClick = {
                                    val snippet = extractSelectionText(keepClipboard = false)
                                    if (snippet.isNotBlank()) {
                                        onRemoveTextHighlightPortion(
                                            currentReadingArticle.id,
                                            selectedBlockIndexForText(currentReadingArticle, snippet),
                                            snippet
                                        )
                                    } else {
                                        overlappingSpans.forEach { sp ->
                                            onRemoveTextHighlight(currentReadingArticle.id, sp.id)
                                        }
                                    }
                                    dismissSelectionCompletely()
                                }
                            )
                        }
                        ReaderHudChip(
                            label = "Web",
                            active = false,
                            theme = theme,
                            accent = accentColor,
                            onClick = {
                                val snippet = extractSelectionText(keepClipboard = false)
                                    .trim(' ', '.', ',', ';', ':', '!', '?', '“', '”', '"', '\'')
                                dismissSelectionCompletely()
                                searchOnline(snippet)
                            }
                        )
                        ReaderHudChip(
                            label = "Copy",
                            active = false,
                            theme = theme,
                            accent = accentColor,
                            onClick = {
                                selectionOnCopy?.invoke()
                                dismissSelectionCompletely()
                            }
                        )
                    }
                }
            }
        }

        // Display, Optics & Page Engine Popover
        AnimatedVisibility(
            visible = showSettingsSheet,
            enter = fadeIn() + slideInVertically { -it / 4 },
            exit = fadeOut() + slideOutVertically { -it / 4 },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 64.dp, end = 14.dp, start = 14.dp)
        ) {
            ReaderDisplayPopover(
                prefs = prefs,
                theme = theme,
                accent = accentColor,
                articleHasBilingual = currentHasBilingual,
                secondaryLangLabel = currentReadingArticle?.secondaryLangLabel?.ifBlank { "Translation" } ?: "Translation",
                onThemeChange = onThemeChange,
                onPageEffectChange = onPageEffectChange,
                onLayoutChange = onLayoutChange,
                onFontChange = onFontChange,
                onFontSizeDelta = onFontSizeDelta,
                onLeadingChange = onLeadingChange,
                onToggleDropCap = onToggleDropCap,
                onToggleJustified = onToggleJustified,
                onToggleBilingual = onToggleBilingual,
                onClose = { showSettingsSheet = false }
            )
        }

        // In-Reader Articles Drawer
        if (showTocDrawer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showTocDrawer = false }
                    .semantics { contentDescription = "Close reader drawer" }
            )
        }
        AnimatedVisibility(
            visible = showTocDrawer,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                color = theme.bgColor,
                border = BorderStroke(0.75.dp, theme.borderColor),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.9f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(18.dp)
                ) {
                    val totalIssueHighlights = remember(issue.highlightedBlocks, issue.blockHighlightColors, issue.textHighlights) {
                        issue.articles.sumOf { art ->
                            val legacy = issue.highlightedBlocks[art.id].orEmpty()
                            val colored = issue.blockHighlightColors[art.id].orEmpty().keys
                            val spans = issue.textHighlights[art.id].orEmpty().size
                            (legacy + colored).toSet().size + spans
                        }
                    }
                    val highlightTagOptions = remember(issue.textHighlights) {
                        issue.textHighlights.values
                            .flatten()
                            .flatMap { it.tags }
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinctBy { it.lowercase() }
                            .sortedBy { it.lowercase() }
                    }
                    val taggedHighlightCount = remember(issue.textHighlights, selectedHighlightTag) {
                        if (selectedHighlightTag == null) {
                            totalIssueHighlights
                        } else {
                            issue.textHighlights.values.sumOf { spans ->
                                spans.count { span -> span.tags.any { it.equals(selectedHighlightTag, ignoreCase = true) } }
                            }
                        }
                    }
                    val totalBookmarks = issue.bookmarks.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ISSUE GUIDE",
                                color = accentColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 1.3.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = issue.title,
                                color = theme.textColor,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showTocDrawer = false },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.cardColor)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close drawer", tint = theme.textColor)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OptionPill(
                            label = "Contents",
                            active = drawerTabIndex == 0,
                            theme = theme,
                            accent = accentColor,
                            onClick = { drawerTabIndex = 0 }
                        )
                        OptionPill(
                            label = "Highlights ($totalIssueHighlights)",
                            active = drawerTabIndex == 1,
                            theme = theme,
                            accent = accentColor,
                            onClick = { drawerTabIndex = 1 }
                        )
                        OptionPill(
                            label = "Bookmarks ($totalBookmarks)",
                            active = drawerTabIndex == 2,
                            theme = theme,
                            accent = accentColor,
                            onClick = { drawerTabIndex = 2 }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OptionPill(
                            label = "Export backup",
                            active = false,
                            theme = theme,
                            accent = accentColor,
                            modifier = Modifier.weight(1f),
                            onClick = onExportReaderData
                        )
                        OptionPill(
                            label = "Import backup",
                            active = false,
                            theme = theme,
                            accent = accentColor,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                showTocDrawer = false
                                onImportReaderData()
                            }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 10.dp), thickness = 0.75.dp, color = theme.borderColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (drawerTabIndex == 0) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            issue.articles.forEachIndexed { idx, art ->
                                val selected = idx == activeArticleIndex
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) theme.cardColor else Color.Transparent)
                                        .border(
                                            0.75.dp,
                                            if (selected) accentColor else theme.borderColor,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            activeArticleIndex = idx
                                            tocJumpBlockIndex = null
                                            tocJumpSnippet = null
                                            tocJumpPageIndex = null
                                            tocJumpPageCount = null
                                            tocJumpProgress = null
                                            focusedBlockKey = null
                                            tocJumpNonce += 1
                                            showTocDrawer = false
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "${(idx + 1).toString().padStart(2, '0')} • ${art.category}",
                                        color = accentColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = art.title,
                                        color = theme.textColor,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    } else if (drawerTabIndex == 1) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (highlightTagOptions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OptionPill(
                                        label = "All tags",
                                        active = selectedHighlightTag == null,
                                        theme = theme,
                                        accent = accentColor,
                                        onClick = { selectedHighlightTag = null }
                                    )
                                    highlightTagOptions.forEach { tag ->
                                        OptionPill(
                                            label = tag,
                                            active = selectedHighlightTag.equals(tag, ignoreCase = true),
                                            theme = theme,
                                            accent = accentColor,
                                            onClick = { selectedHighlightTag = tag }
                                        )
                                    }
                                }
                            }
                            if (totalIssueHighlights == 0) {
                                Text(
                                    text = "Long-press any word or sentence to search online, copy, or highlight it in Amber, Mint, Rose, or Cobalt.",
                                    color = theme.mutedColor,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp
                                )
                            } else if (selectedHighlightTag != null && taggedHighlightCount == 0) {
                                Text(
                                    text = "No text highlights tagged “$selectedHighlightTag”.",
                                    color = theme.mutedColor,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp
                                )
                            } else {
                                issue.articles.forEachIndexed { idx, art ->
                                    val spans = issue.textHighlights[art.id].orEmpty()
                                    spans
                                        .filter { span ->
                                            selectedHighlightTag == null ||
                                                span.tags.any { it.equals(selectedHighlightTag, ignoreCase = true) }
                                        }
                                        .forEach { span ->
                                        val inkColor = parseHexColor(span.colorHex, accentColor)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(inkColor.copy(alpha = 0.16f))
                                                .border(0.75.dp, inkColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                                .clickable {
                                                    activeArticleIndex = idx
                                                    tocJumpBlockIndex = span.blockIndex.takeIf { it >= 0 }
                                                    tocJumpSnippet = span.text
                                                    tocJumpPageIndex = null
                                                    tocJumpPageCount = null
                                                    tocJumpProgress = null
                                                    focusedBlockKey = "${art.id}:${span.blockIndex}"
                                                    tocJumpNonce += 1
                                                    showTocDrawer = false
                                                }
                                                .padding(11.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(inkColor)
                                                    )
                                                    Text(
                                                        text = art.title,
                                                        color = theme.mutedColor,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 9.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        text = "Edit",
                                                        color = accentColor,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.clickable {
                                                            showTocDrawer = false
                                                            activeHighlightedSpanTarget = span
                                                        }
                                                    )
                                                    Text(
                                                        text = "Web",
                                                        color = accentColor,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.clickable {
                                                            showTocDrawer = false
                                                            searchOnline(span.text)
                                                        }
                                                    )
                                                    Text(
                                                        text = "Share",
                                                        color = accentColor,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.clickable {
                                                            onShareQuoteCard(art.title, art.author, span.text)
                                                        }
                                                    )
                                                    Text(
                                                        text = "Clear",
                                                        color = theme.mutedColor,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.clickable {
                                                            onRemoveTextHighlight(art.id, span.id)
                                                        }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Text(
                                                text = "“${span.text}”",
                                                color = theme.textColor,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 13.sp,
                                                lineHeight = 19.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (span.note.isNotBlank()) {
                                                Text(
                                                    text = "Note: ${span.note}",
                                                    color = theme.mutedColor,
                                                    fontFamily = FontFamily.Serif,
                                                    fontSize = 12.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (span.tags.isNotEmpty()) {
                                                Text(
                                                    text = span.tags.joinToString("  •  "),
                                                    color = accentColor,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 9.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                HighlightColor.entries.forEach { ink ->
                                                    val col = parseHexColor(ink.hex, accentColor)
                                                    val activeInk = span.colorHex.equals(ink.hex, ignoreCase = true)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(col)
                                                            .border(
                                                                if (activeInk) 1.8.dp else 0.75.dp,
                                                                if (activeInk) theme.textColor else theme.borderColor,
                                                                CircleShape
                                                            )
                                                            .clickable {
                                                                onUpdateTextHighlightColor(art.id, span.id, ink.hex)
                                                            }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val blocks = SmartEditorialEngine.resolveArticleBlocks(art)
                                    val colorMap = issue.blockHighlightColors[art.id].orEmpty()
                                    val indices = if (selectedHighlightTag == null) {
                                        (issue.highlightedBlocks[art.id].orEmpty() + colorMap.keys)
                                            .distinct()
                                            .sorted()
                                    } else {
                                        emptyList()
                                    }
                                    indices.forEach { blkIdx ->
                                        val blkText = blocks.getOrNull(blkIdx)?.text?.trim().orEmpty()
                                        if (blkText.isNotBlank()) {
                                            val hex = colorMap[blkIdx] ?: HighlightColor.AMBER.hex
                                            val inkColor = parseHexColor(hex, accentColor)
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(inkColor.copy(alpha = 0.14f))
                                                    .border(0.75.dp, inkColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        activeArticleIndex = idx
                                                        tocJumpBlockIndex = blkIdx
                                                        tocJumpSnippet = blkText.take(64)
                                                        tocJumpPageIndex = null
                                                        tocJumpPageCount = null
                                                        tocJumpProgress = null
                                                        focusedBlockKey = "${art.id}:$blkIdx"
                                                        tocJumpNonce += 1
                                                        showTocDrawer = false
                                                    }
                                                    .padding(11.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(inkColor)
                                                        )
                                                        Text(
                                                            text = art.title,
                                                            color = theme.mutedColor,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontSize = 9.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Text(
                                                            text = "Share",
                                                            color = accentColor,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp,
                                                            modifier = Modifier.clickable {
                                                                onShareQuoteCard(art.title, art.author, blkText)
                                                            }
                                                        )
                                                        Text(
                                                            text = "Clear",
                                                            color = theme.mutedColor,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontSize = 10.sp,
                                                            modifier = Modifier.clickable {
                                                                onSetBlockHighlight(art.id, blkIdx, null)
                                                            }
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(5.dp))
                                                Text(
                                                    text = blkText,
                                                    color = theme.textColor,
                                                    fontFamily = FontFamily.Serif,
                                                    fontSize = 13.sp,
                                                    lineHeight = 19.sp,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (issue.bookmarks.isEmpty()) {
                                    Text(
                                        text = "Save a passage from the selection menu or tap the bookmark icon to save your reading position.",
                                        color = theme.mutedColor,
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                                issue.bookmarks.sortedByDescending { it.createdAt }.forEach { bookmark ->
                                    val bookmarkedArticle = issue.articles.getOrNull(bookmark.articleIndex)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(theme.cardColor)
                                            .border(0.75.dp, theme.borderColor, RoundedCornerShape(12.dp))
                                            .clickable {
                                                val targetIndex = issue.articles.indexOfFirst { it.id == bookmark.articleId }
                                                    .takeIf { it >= 0 } ?: bookmark.articleIndex
                                                activeArticleIndex = targetIndex.coerceIn(0, maxOf(0, issue.articles.lastIndex))
                                                progressFraction = bookmark.progress
                                                tocJumpBlockIndex = bookmark.blockIndex.takeIf { bookmark.passageText.isNotBlank() && it >= 0 }
                                                tocJumpSnippet = bookmark.passageText.takeIf { it.isNotBlank() }
                                                tocJumpPageIndex = bookmark.pageIndex.takeIf { bookmark.passageText.isBlank() && it >= 0 }
                                                tocJumpPageCount = bookmark.pageCount.takeIf {
                                                    bookmark.passageText.isBlank() && bookmark.pageIndex >= 0
                                                }
                                                tocJumpProgress = bookmark.progress.takeIf { bookmark.passageText.isBlank() }
                                                focusedBlockKey = "${bookmark.articleId}:${bookmark.blockIndex}"
                                                tocJumpNonce += 1
                                                showTocDrawer = false
                                            }
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = bookmark.label.ifBlank {
                                                    bookmarkedArticle?.title ?: "Saved reading position"
                                                },
                                                color = accentColor,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "Edit",
                                                color = accentColor,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                modifier = Modifier
                                                    .clickable { activeBookmarkTarget = bookmark }
                                                    .semantics {
                                                        role = Role.Button
                                                        contentDescription = "Edit bookmark details"
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                            )
                                            IconButton(
                                                onClick = { onRemoveBookmark(bookmark.id) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove bookmark",
                                                    tint = theme.mutedColor
                                                )
                                            }
                                        }
                                        Text(
                                            text = bookmark.passageText.ifBlank {
                                                "Reading position • ${(bookmark.progress * 100).roundToInt()}%"
                                            },
                                            color = theme.textColor,
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (bookmark.pageIndex >= 0 && bookmark.pageCount > 0) {
                                            Text(
                                                text = "Page ${bookmark.pageIndex + 1} of ${bookmark.pageCount}",
                                                color = theme.mutedColor,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.5.sp
                                            )
                                        }
                                        if (bookmark.note.isNotBlank()) {
                                            Text(
                                                text = bookmark.note,
                                                color = theme.mutedColor,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 12.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (bookmark.tags.isNotEmpty()) {
                                            Text(
                                                text = bookmark.tags.joinToString("  •  "),
                                                color = accentColor,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Wraps an article page in its per-article custom Background (color, gradient, or photo + scrim)
 * and Editorial Frame (Hairline, Double Print, HUD Corner Brackets, Luminous Glow).
 */
@Composable
private fun ArticleStyledSurface(
    article: Article,
    palette: ResolvedArticlePalette,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val bgBitmap = rememberLocalImageBitmap(article.backgroundImagePath)
    val isDarkSurface = palette.bg.luminance() < 0.45f
    val selectionColors = remember(isDarkSurface) {
        TextSelectionColors(
            handleColor = if (isDarkSurface) Color(0xFFF3F4F6) else Color(0xFF111827),
            backgroundColor = if (isDarkSurface) Color.White.copy(alpha = 0.28f) else Color(0xFF111827).copy(alpha = 0.22f)
        )
    }

    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bg)
        ) {
        if (article.backgroundStyle == ArticleBackgroundStyle.MIDNIGHT_GRADIENT) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(300f, 240f),
                            radius = 900f
                        )
                    )
            )
        }

        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg.copy(alpha = article.bgScrimAlpha.coerceIn(0f, 0.96f)))
            )
        }

        // Frame Overlay & Padded Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 66.dp, bottom = 58.dp, start = 12.dp, end = 12.dp)
                .let { mod ->
                    when (article.frameStyle) {
                        ArticleFrameStyle.NONE -> mod
                        ArticleFrameStyle.CLASSIC_HAIRLINE -> mod
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        ArticleFrameStyle.DOUBLE_PRINT -> mod
                            .border(1.2.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(4.dp)
                            .border(0.75.dp, palette.border, RoundedCornerShape(8.dp))
                        ArticleFrameStyle.GLOW_BORDER -> mod
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(palette.accent, palette.border, palette.accent.copy(alpha = 0.6f))),
                                RoundedCornerShape(16.dp)
                            )
                        ArticleFrameStyle.CORNER_BRACKETS -> mod.drawWithContent {
                            drawContent()
                            val len = 24.dp.toPx()
                            val stroke = 2.dp.toPx()
                            val c = palette.accent
                            // Top-Left
                            drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
                            drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
                            // Top-Right
                            drawLine(c, Offset(size.width - len, 0f), Offset(size.width, 0f), stroke)
                            drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke)
                            // Bottom-Left
                            drawLine(c, Offset(0f, size.height - len), Offset(0f, size.height), stroke)
                            drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke)
                            // Bottom-Right
                            drawLine(c, Offset(size.width - len, size.height), Offset(size.width, size.height), stroke)
                            drawLine(c, Offset(size.width, size.height - len), Offset(size.width, size.height), stroke)
                        }
                    }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            content()
        }
        }
    }
}

@Composable
private fun BookPagedIssueCanvas(
    issue: Issue,
    articles: List<Article>,
    requestedArticleIndex: Int,
    tocJumpNonce: Int,
    tocJumpBlockIndex: Int? = null,
    tocJumpSnippet: String? = null,
    tocJumpPageIndex: Int? = null,
    tocJumpPageCount: Int? = null,
    tocJumpProgress: Float? = null,
    focusedBlockKey: String? = null,
    clearSelectionNonce: Int = 0,
    prefs: ReaderPreferences,
    theme: ReaderThemeMode,
    highlighterPenMode: Boolean,
    onPageFlipped: () -> Unit = {},
    onTapCenter: () -> Unit,
    onDismissSelection: () -> Unit = {},
    onTapHighlightedSpan: (TextHighlightSpan) -> Unit = {},
    onReportHighlightBounds: (String, List<Pair<TextHighlightSpan, List<Rect>>>) -> Unit = { _, _ -> },
    onTapBlockInHighlighter: (articleId: String, blockIndex: Int) -> Unit,
    onLongPressBlock: (articleId: String, articleTitle: String, author: String, blockIndex: Int, block: ArticleBlock) -> Unit,
    onShareQuote: (articleTitle: String, author: String, quoteText: String) -> Unit,
    onOpenImage: (ArticleBlock) -> Unit,
    onOpenVideo: (ArticleBlock) -> Unit,
    onActiveArticleChanged: (Int) -> Unit,
    onBookProgress: (pageIdx: Int, totalPages: Int, artIdx: Int, artTitle: String, artBody: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val einkFlashAlpha = remember { Animatable(0f) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val sysTopPx = WindowInsets.statusBars.getTop(density).toFloat()
        val sysBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()

        val contentWidthPx = with(density) {
            minOf(maxWidth - 48.dp, 660.dp).toPx().toInt().coerceAtLeast(180)
        }
        val availablePageHeightPx = with(density) {
            (maxHeight.toPx() - sysTopPx - sysBottomPx - 146.dp.toPx()).coerceAtLeast(240f)
        }

        val bookPages = remember(
            issue.id,
            articles,
            contentWidthPx,
            availablePageHeightPx,
            prefs.fontSizeSp,
            prefs.leading,
            prefs.fontChoice,
            prefs.dropCapEnabled
        ) {
            buildList {
                add(MagazinePageUnit.CoverPage)
                articles.forEachIndexed { artIdx, art ->
                    val richBlocks = SmartEditorialEngine.resolveArticleBlocks(art)
                    val chunks = paginateArticlePixelExact(
                        article = art,
                        blocks = richBlocks,
                        prefs = prefs,
                        textMeasurer = textMeasurer,
                        contentWidthPx = contentWidthPx,
                        pageHeightPx = availablePageHeightPx,
                        density = density
                    )
                    chunks.forEachIndexed { pIdx, blocks ->
                        add(
                            MagazinePageUnit.ArticlePage(
                                articleIndex = artIdx,
                                article = art,
                                pageInArticle = pIdx,
                                totalPagesInArticle = chunks.size,
                                blocks = blocks
                            )
                        )
                    }
                }
            }
        }

        val resumePage = remember(issue.id, issue.lastReadProgress, requestedArticleIndex, bookPages.size) {
            if (issue.lastReadProgress > 0f) {
                (issue.lastReadProgress * (bookPages.lastIndex.coerceAtLeast(0))).roundToInt()
                    .coerceIn(0, bookPages.lastIndex.coerceAtLeast(0))
            } else {
                bookPages.indexOfFirst { unit ->
                    unit is MagazinePageUnit.ArticlePage && unit.articleIndex == requestedArticleIndex
                }.coerceAtLeast(0)
            }
        }
        val pagerState = rememberPagerState(initialPage = resumePage, pageCount = { bookPages.size })
        var lastObservedPage by remember(issue.id) { mutableIntStateOf(0) }

        LaunchedEffect(pagerState.isScrollInProgress) {
            if (pagerState.isScrollInProgress) {
                onDismissSelection()
            }
        }

        LaunchedEffect(tocJumpNonce, requestedArticleIndex, bookPages.size, tocJumpPageIndex, tocJumpPageCount) {
            if (tocJumpNonce == 0) return@LaunchedEffect
            val byPageIndex = tocJumpPageIndex?.let { savedPageIndex ->
                val targetPage = if (tocJumpPageCount != null && tocJumpPageCount > 0) {
                    (((savedPageIndex + 1).toFloat() / tocJumpPageCount) * bookPages.size - 1f)
                        .roundToInt()
                } else {
                    savedPageIndex
                }
                targetPage
            }?.takeIf { it in bookPages.indices }
            val articlePages = bookPages.withIndex().filter {
                val u = it.value
                u is MagazinePageUnit.ArticlePage && u.articleIndex == requestedArticleIndex
            }
            val snippetNeedle = tocJumpSnippet?.trim().takeIf { !it.isNullOrBlank() }
            val bySnippet = if (snippetNeedle != null) {
                articlePages.firstOrNull { (_, unit) ->
                    val ap = unit as MagazinePageUnit.ArticlePage
                    ap.blocks.any { b ->
                        b.text.contains(snippetNeedle, ignoreCase = true) ||
                            b.title.contains(snippetNeedle, ignoreCase = true)
                    }
                }?.index
            } else {
                null
            }
            val byBlockIdx = if (bySnippet == null && tocJumpBlockIndex != null) {
                articlePages.firstOrNull { (_, unit) ->
                    val ap = unit as MagazinePageUnit.ArticlePage
                    val baseTarget = SmartEditorialEngine.resolveArticleBlocks(ap.article)
                        .getOrNull(tocJumpBlockIndex)?.id
                    baseTarget != null && ap.blocks.any { b -> b.id.substringBefore("_cont_") == baseTarget }
                }?.index
            } else {
                null
            }
            val byProgress = tocJumpProgress?.let { progress ->
                (progress.coerceIn(0f, 1f) * bookPages.lastIndex.coerceAtLeast(0)).roundToInt()
            }
            val targetIdx = byPageIndex ?: bySnippet ?: byBlockIdx ?: byProgress
                ?: articlePages.firstOrNull()?.index ?: -1
            if (targetIdx >= 0 && pagerState.currentPage != targetIdx) {
                onDismissSelection()
                pagerState.animateScrollToPage(targetIdx)
            }
        }

        LaunchedEffect(pagerState.currentPage, bookPages.size) {
            if (pagerState.currentPage != lastObservedPage) {
                lastObservedPage = pagerState.currentPage
                onDismissSelection()
                onPageFlipped()
            }
            if (prefs.pageEffect == PageTurnEffect.EINK_FLASH && pagerState.currentPage > 0) {
                einkFlashAlpha.snapTo(0.85f)
                einkFlashAlpha.animateTo(0f, tween(170))
            }
            when (val unit = bookPages.getOrNull(pagerState.currentPage)) {
                is MagazinePageUnit.CoverPage -> onBookProgress(0, bookPages.size, 0, issue.title, "")
                is MagazinePageUnit.ArticlePage -> {
                    onActiveArticleChanged(unit.articleIndex)
                    onBookProgress(pagerState.currentPage, bookPages.size, unit.articleIndex, unit.article.title, unit.article.body)
                }
                null -> Unit
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { pageIdx ->
            val unit = bookPages[pageIdx]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .applyPageTurnTransform(pagerState, pageIdx, prefs.pageEffect, theme)
                    .pointerInput(pageIdx, bookPages.size) {
                        detectTapGestures { offset ->
                            val third = size.width / 3f
                            when {
                                offset.x < third -> {
                                    onDismissSelection()
                                    if (pageIdx > 0) scope.launch { pagerState.animateScrollToPage(pageIdx - 1) }
                                }
                                offset.x > third * 2f -> {
                                    onDismissSelection()
                                    if (pageIdx < bookPages.lastIndex) scope.launch { pagerState.animateScrollToPage(pageIdx + 1) }
                                }
                                else -> onTapCenter()
                            }
                        }
                    }
            ) {
                when (unit) {
                    is MagazinePageUnit.CoverPage -> {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(theme.bgColor)
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(top = 56.dp, bottom = 44.dp, start = 10.dp, end = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val coverWidth = minOf(maxWidth, maxHeight * (3f / 4.15f))
                            MagazineCoverView(
                                issue = issue,
                                modifier = Modifier.width(coverWidth)
                            )
                        }
                    }
                    is MagazinePageUnit.ArticlePage -> {
                        val art = unit.article
                        val palette = resolveArticlePalette(art, issue.accentHex, theme)
                        val highlighted = issue.highlightedBlocks[art.id].orEmpty()
                        val highlightColorsMap = issue.blockHighlightColors[art.id].orEmpty()
                        val articleTextSpans = issue.textHighlights[art.id].orEmpty()
                        val hasHeaderPassageBookmark = remember(issue.bookmarks, art.id) {
                            issue.bookmarks.any {
                                it.articleId == art.id && it.blockIndex < 0 && it.passageText.isNotBlank()
                            }
                        }
                        val bookmarkedBlockIndices = remember(issue.bookmarks, art.id) {
                            issue.bookmarks.asSequence()
                                .filter { it.articleId == art.id && it.blockIndex >= 0 && it.passageText.isNotBlank() }
                                .map { it.blockIndex }
                                .toSet()
                        }
                        val effectiveBilingual = prefs.bilingualEnabled && art.hasBilingualContent()
                        val secBlocks = remember(art.id, art.secondaryBody) {
                            SmartEditorialEngine.resolveSecondaryBlocks(art)
                        }

                        ArticleStyledSurface(article = art, palette = palette) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                key(art.id, unit.pageInArticle, clearSelectionNonce) {
                                SelectionContainer {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 660.dp)
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        if (unit.pageInArticle == 0) {
                                            ArticleHeaderBlock(
                                                article = art,
                                                articleIndex = unit.articleIndex,
                                                issueDate = issue.date,
                                                theme = theme,
                                                palette = palette,
                                                bilingualEnabled = effectiveBilingual,
                                                bilingualLanguage = prefs.bilingualLanguage,
                                                textHighlights = articleTextSpans.filter { it.blockIndex < 0 },
                                                highlightInstancePrefix = "${art.id}:p${unit.pageInArticle}:hdr",
                                                isFocused = (focusedBlockKey == "${art.id}:-1"),
                                                isPassageBookmarked = hasHeaderPassageBookmark,
                                                onTapHighlightedSpan = onTapHighlightedSpan,
                                                onReportHighlightBounds = onReportHighlightBounds,
                                            )
                                        }
                                        val articleBlocks = remember(art.id, art.blocks, art.body) {
                                            SmartEditorialEngine.resolveArticleBlocks(art)
                                        }
                                        unit.blocks.forEachIndexed { bIdx, block ->
                                            val isContChunk = block.id.contains("_cont_")
                                            val baseId = block.id.substringBefore("_cont_")
                                            val globalBlockIdx = articleBlocks.indexOfFirst { it.id == baseId }
                                                .takeIf { it >= 0 } ?: (unit.pageInArticle * 100 + bIdx)
                                            val blockHighlightHex = highlightColorsMap[globalBlockIdx]
                                                ?: if (highlighted.contains(globalBlockIdx)) HighlightColor.AMBER.hex else null
                                            val secBlk = if (effectiveBilingual && !isContChunk) {
                                                secBlocks.getOrNull(globalBlockIdx)
                                            } else {
                                                null
                                            }
                                            RenderRichArticleBlock(
                                                block = block,
                                                isFirstParagraph = (unit.pageInArticle == 0 && bIdx == 0 && !isContChunk),
                                                isFocused = (focusedBlockKey == "${art.id}:$globalBlockIdx"),
                                                highlightInstanceKey = "${art.id}:p${unit.pageInArticle}:b$globalBlockIdx",
                                                highlightHex = blockHighlightHex,
                                                hasPassageBookmark = globalBlockIdx in bookmarkedBlockIndices,
                                                textHighlights = articleTextSpans.filter { it.blockIndex == globalBlockIdx },
                                                onTapHighlightedSpan = onTapHighlightedSpan,
                                                onReportHighlightBounds = onReportHighlightBounds,
                                                secondaryBlock = secBlk,
                                                secondaryLangLabel = art.secondaryLangLabel,
                                                secondaryParagraphText = secBlk?.text,
                                                highlighterPenMode = highlighterPenMode,
                                                fontOverride = art.fontChoice,
                                                dropCapOverride = art.dropCapEnabled,
                                                prefs = prefs,
                                                theme = theme,
                                                palette = palette,
                                                onTapInHighlighter = { onTapBlockInHighlighter(art.id, globalBlockIdx) },
                                                onLongPressBlock = {
                                                    onLongPressBlock(art.id, art.title, art.author, globalBlockIdx, block)
                                                },
                                                onShareQuote = { q -> onShareQuote(art.title, art.author, q) },
                                                onOpenImage = onOpenImage,
                                                onOpenVideo = onOpenVideo
                                            )
                                        }
                                        if (effectiveBilingual &&
                                            unit.pageInArticle == unit.totalPagesInArticle - 1 &&
                                            secBlocks.size > articleBlocks.size
                                        ) {
                                            secBlocks.drop(articleBlocks.size).forEach { extraSec ->
                                                SecondaryArticleBlockView(
                                                    block = extraSec,
                                                    langLabel = art.secondaryLangLabel.ifBlank { prefs.bilingualLanguage.label },
                                                    palette = palette,
                                                    prefs = prefs
                                                )
                                            }
                                        }
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (einkFlashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.textColor.copy(alpha = einkFlashAlpha.value))
            )
        }
    }
}

/**
 * Pixel-exact Kindle pagination using Compose TextMeasurer:
 * - Subtracts the real Page-0 header & hero image height from Page 0.
 * - Fills each page down to the bottom margin by splitting Paragraphs at the exact line wrap boundary.
 * - Wraps oversized unspaced tokens and spans arbitrarily huge paragraphs across as many pages as needed.
 */
private fun paginateArticlePixelExact(
    article: Article,
    blocks: List<ArticleBlock>,
    prefs: ReaderPreferences,
    textMeasurer: TextMeasurer,
    contentWidthPx: Int,
    pageHeightPx: Float,
    density: Density
): List<List<ArticleBlock>> {
    if (blocks.isEmpty()) return listOf(emptyList())

    val effectiveFont = article.fontChoice ?: prefs.fontChoice
    val effectiveDropCap = article.dropCapEnabled ?: prefs.dropCapEnabled
    val fontFamily = when (effectiveFont) {
        ReaderFontChoice.SERIF -> FontFamily.Serif
        ReaderFontChoice.SANS -> FontFamily.SansSerif
        ReaderFontChoice.MONO -> FontFamily.Monospace
    }
    val paraStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = prefs.fontSizeSp.sp,
        lineHeight = (prefs.fontSizeSp * prefs.leading.multiplier).sp
    )
    val constraints = Constraints(maxWidth = contentWidthPx)
    val spacingPx = with(density) { 16.dp.toPx() }

    // 1. Measure ArticleHeaderBlock height on Page 0
    val safeTitle = SmartEditorialEngine.wrapOversizedWords(article.title.ifBlank { "Untitled" }, 24)
    val titleH = textMeasurer.measure(
        safeTitle,
        TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 35.sp),
        constraints = constraints
    ).size.height.toFloat()
    val deckH = if (article.deck.isNotBlank()) {
        with(density) { 10.dp.toPx() } + textMeasurer.measure(
            article.deck,
            TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 17.5.sp, lineHeight = 25.sp),
            constraints = constraints
        ).size.height.toFloat()
    } else 0f
    val heroH = if (article.imagePath.isNotBlank()) {
        with(density) { (220.dp + if (article.caption.isNotBlank()) 22.dp else 0.dp + 16.dp).toPx() }
    } else 0f
    val headerFixedPx = with(density) { 106.dp.toPx() }
    val headerTotalPx = headerFixedPx + titleH + deckH + heroH

    val pages = mutableListOf<MutableList<ArticleBlock>>()
    var currentPage = mutableListOf<ArticleBlock>()
    var usedHeightPx = headerTotalPx.coerceAtMost(pageHeightPx * 0.92f)
    var seenFirstPara = false

    fun flushPage() {
        if (currentPage.isNotEmpty() || pages.isEmpty()) {
            pages.add(currentPage)
        }
        currentPage = mutableListOf()
        usedHeightPx = 0f
    }

    for (rawBlk in blocks) {
        if (rawBlk.type == ArticleBlockType.PARAGRAPH) {
            var remaining = SmartEditorialEngine.wrapOversizedWords(rawBlk.text.trim())
            var part = 0
            while (remaining.isNotEmpty()) {
                val gapPx = if (currentPage.isEmpty() && usedHeightPx == 0f) 0f else spacingPx
                val remPx = pageHeightPx - usedHeightPx - gapPx

                val useDropCap = !seenFirstPara && pages.isEmpty() && currentPage.isEmpty() && part == 0 && effectiveDropCap && remaining.length > 1
                val measured = if (useDropCap) {
                    val ann = buildAnnotatedString {
                        withStyle(SpanStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = (prefs.fontSizeSp * 2.1f).sp)) {
                            append(remaining.first())
                        }
                        append(remaining.drop(1))
                    }
                    textMeasurer.measure(ann, style = paraStyle, constraints = constraints)
                } else {
                    textMeasurer.measure(AnnotatedString(remaining), style = paraStyle, constraints = constraints)
                }

                if (measured.size.height <= remPx) {
                    currentPage.add(
                        rawBlk.copy(
                            id = if (part == 0) rawBlk.id else "${rawBlk.id}_cont_$part",
                            text = remaining
                        )
                    )
                    usedHeightPx += gapPx + measured.size.height.toFloat()
                    seenFirstPara = true
                    remaining = ""
                } else {
                    var lastFitLine = -1
                    for (ln in 0 until measured.lineCount) {
                        if (measured.getLineBottom(ln) <= remPx) {
                            lastFitLine = ln
                        } else {
                            break
                        }
                    }

                    if (lastFitLine >= 0) {
                        val cut = measured.getLineEnd(lastFitLine, visibleEnd = true).coerceIn(1, remaining.length)
                        val head = remaining.substring(0, cut).trimEnd()
                        val tail = remaining.substring(cut).trimStart(' ', '\u200B', '\n')
                        if (head.isNotEmpty()) {
                            currentPage.add(
                                rawBlk.copy(
                                    id = if (part == 0) rawBlk.id else "${rawBlk.id}_cont_$part",
                                    text = head
                                )
                            )
                            seenFirstPara = true
                        }
                        flushPage()
                        remaining = tail
                        part++
                    } else if (currentPage.isNotEmpty() || usedHeightPx > 0f) {
                        // Start fresh page if virtually no vertical space left on current page (or after tall header)
                        flushPage()
                    } else {
                        // Fresh empty page, yet even line 0 exceeds viewport height — force at least line 0 cleanly
                        val cut = measured.getLineEnd(0, visibleEnd = true).coerceIn(1, remaining.length)
                        val head = remaining.substring(0, cut).trimEnd()
                        val tail = remaining.substring(cut).trimStart(' ', '\u200B', '\n')
                        currentPage.add(
                            rawBlk.copy(
                                id = if (part == 0) rawBlk.id else "${rawBlk.id}_cont_$part",
                                text = head
                            )
                        )
                        seenFirstPara = true
                        flushPage()
                        remaining = tail
                        part++
                    }
                }
            }
            continue
        }

        val blk = when (rawBlk.type) {
            ArticleBlockType.HEADING -> rawBlk.copy(text = SmartEditorialEngine.wrapOversizedWords(rawBlk.text, 26))
            ArticleBlockType.QUOTE, ArticleBlockType.CALLOUT -> rawBlk.copy(text = SmartEditorialEngine.wrapOversizedWords(rawBlk.text, 32))
            else -> rawBlk
        }

        val blockHeightPx = when (blk.type) {
            ArticleBlockType.HEADING -> with(density) { 6.dp.toPx() } + textMeasurer.measure(
                blk.text,
                TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = (prefs.fontSizeSp + 5).sp, lineHeight = (prefs.fontSizeSp + 10).sp),
                constraints = constraints
            ).size.height.toFloat()
            ArticleBlockType.QUOTE -> {
                val qW = (contentWidthPx - with(density) { 52.dp.toPx() }.toInt()).coerceAtLeast(120)
                val qH = textMeasurer.measure(
                    "“${blk.text.trim('“', '”', '"', ' ')}”",
                    TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = (prefs.fontSizeSp + 2).sp, lineHeight = ((prefs.fontSizeSp + 2) * 1.48f).sp),
                    constraints = Constraints(maxWidth = qW)
                ).size.height.toFloat()
                qH + with(density) { 68.dp.toPx() }
            }
            ArticleBlockType.CALLOUT -> {
                val cW = (contentWidthPx - with(density) { 28.dp.toPx() }.toInt()).coerceAtLeast(120)
                val cH = textMeasurer.measure(
                    blk.text,
                    TextStyle(fontFamily = fontFamily, fontSize = (prefs.fontSizeSp - 1).sp, lineHeight = ((prefs.fontSizeSp - 1) * 1.55f).sp),
                    constraints = Constraints(maxWidth = cW)
                ).size.height.toFloat()
                cH + with(density) { 52.dp.toPx() }
            }
            ArticleBlockType.INLINE_IMAGE -> with(density) { (236.dp + if (blk.caption.isNotBlank()) 24.dp else 0.dp).toPx() }
            ArticleBlockType.VIDEO -> with(density) { 188.dp.toPx() }
            ArticleBlockType.DIVIDER -> with(density) { 36.dp.toPx() }
            ArticleBlockType.PARAGRAPH -> 0f
        }

        val gapPx = if (currentPage.isEmpty() && usedHeightPx == 0f) 0f else spacingPx
        if ((currentPage.isNotEmpty() || usedHeightPx > 0f) && usedHeightPx + gapPx + blockHeightPx > pageHeightPx) {
            flushPage()
        }
        val activeGap = if (currentPage.isEmpty() && usedHeightPx == 0f) 0f else spacingPx
        currentPage.add(blk)
        usedHeightPx += activeGap + blockHeightPx
    }

    if (currentPage.isNotEmpty()) {
        pages.add(currentPage)
    }
    return if (pages.isEmpty()) listOf(emptyList()) else pages
}

private class KindleCurlShape(
    private val foldFraction: Float,
    private val bowFraction: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val f = foldFraction.coerceIn(0f, 1f)
        val foldX = size.width * f
        val bowPx = size.width * bowFraction * sin(PI * f).toFloat().coerceAtLeast(0f)
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo((foldX - bowPx * 0.3f).coerceAtLeast(0f), 0f)
            quadraticTo(
                (foldX + bowPx).coerceIn(0f, size.width),
                size.height * 0.5f,
                (foldX - bowPx * 0.3f).coerceAtLeast(0f),
                size.height
            )
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

private fun Modifier.applyPageTurnTransform(
    pagerState: PagerState,
    pageIndex: Int,
    effect: PageTurnEffect,
    theme: ReaderThemeMode
): Modifier {
    val rawOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
    val inTransitionWindow = rawOffset > -0.996f && rawOffset < 0.996f
    val pageOffset = rawOffset.coerceIn(-1f, 1f)
    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)

    return when (effect) {
        PageTurnEffect.CURL_3D -> {
            // Only the active leaving sheet and immediate incoming sheet participate in the stack;
            // all distant offscreen pages stay hidden so no random page ever flashes during rapid curls.
            if (!inTransitionWindow) {
                return this
                    .zIndex(-1f)
                    .graphicsLayer {
                        alpha = 0f
                    }
            }
            val isUpperLeaf = pageOffset >= 0f
            val foldFraction = if (isUpperLeaf) (1f - pageOffset).coerceIn(0f, 1f) else (-pageOffset).coerceIn(0f, 1f)
            val curlWave = sin(PI * pageOffset.absoluteValue).toFloat().coerceIn(0f, 1f)
            val paperSheenColor = if (theme.isDark) Color(0xFF2B2E3A) else Color(0xFFFAF7F0)
            val paperCreaseColor = if (theme.isDark) Color(0xFF0A0B0F) else Color(0xFFC9C2B6)

            this
                .zIndex(if (isUpperLeaf) 2f else 1f)
                .graphicsLayer {
                    alpha = if (absOffset >= 0.992f) 0f else 1f
                    translationX = rawOffset * size.width
                    if (isUpperLeaf && pageOffset > 0.002f) {
                        clip = true
                        shape = KindleCurlShape(foldFraction = foldFraction, bowFraction = 0.045f)
                        cameraDistance = maxOf(10f, 20f * density)
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        rotationY = -pageOffset * 10f
                    }
                }
                .drawWithContent {
                    drawContent()
                    if (absOffset <= 0.002f) return@drawWithContent

                    val foldX = (size.width * foldFraction).coerceIn(0f, size.width)
                    if (isUpperLeaf) {
                        val curlWidth = (size.width * 0.13f * curlWave).coerceAtLeast(1f)
                        val startX = (foldX - curlWidth).coerceIn(0f, size.width)
                        if (foldX > startX) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Transparent,
                                    0.35f to paperCreaseColor.copy(alpha = 0.24f * curlWave),
                                    0.68f to paperSheenColor.copy(alpha = 0.88f * curlWave),
                                    0.90f to Color.White.copy(alpha = if (theme.isDark) 0.28f * curlWave else 0.72f * curlWave),
                                    1.0f to Color.Black.copy(alpha = 0.42f * curlWave),
                                    startX = startX,
                                    endX = foldX
                                ),
                                topLeft = Offset(startX, 0f),
                                size = Size(foldX - startX, size.height)
                            )
                        }
                    } else {
                        val dimAlpha = (0.14f * (1f - foldFraction)).coerceIn(0f, 0.14f)
                        if (dimAlpha > 0.005f) {
                            drawRect(color = Color.Black.copy(alpha = dimAlpha))
                        }
                        val shadowWidth = (size.width * 0.18f * curlWave).coerceAtLeast(1f)
                        val shadowEnd = (foldX + shadowWidth).coerceIn(0f, size.width)
                        if (shadowEnd > foldX) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.48f * curlWave),
                                    0.25f to Color.Black.copy(alpha = 0.24f * curlWave),
                                    1.0f to Color.Transparent,
                                    startX = foldX,
                                    endX = shadowEnd
                                ),
                                topLeft = Offset(foldX, 0f),
                                size = Size(shadowEnd - foldX, size.height)
                            )
                        }
                    }
                }
        }
        PageTurnEffect.BOOK_FLIP -> {
            if (!inTransitionWindow) {
                return this
                    .zIndex(-1f)
                    .graphicsLayer {
                        alpha = 0f
                    }
            }
            this
                .zIndex(if (pageOffset >= 0f) 2f else 1f)
                .graphicsLayer {
                    cameraDistance = maxOf(8f, 14f * density)
                    transformOrigin = if (pageOffset >= 0f) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
                    rotationY = -pageOffset * 88f
                    alpha = if (absOffset > 0.72f) 0f else 1f
                }
                .drawWithContent {
                    drawContent()
                    if (absOffset > 0.02f) {
                        drawRect(color = theme.bgColor.copy(alpha = absOffset * 0.25f))
                    }
                }
        }
        PageTurnEffect.EINK_FLASH, PageTurnEffect.SCROLL -> this
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScrollArticleCanvas(
    issue: Issue,
    article: Article,
    articleIndex: Int,
    totalArticles: Int,
    tocJumpNonce: Int = 0,
    tocJumpBlockIndex: Int? = null,
    tocJumpSnippet: String? = null,
    tocJumpProgress: Float? = null,
    focusedBlockKey: String? = null,
    prefs: ReaderPreferences,
    theme: ReaderThemeMode,
    clearSelectionNonce: Int = 0,
    highlighterPenMode: Boolean,
    onTapCanvas: () -> Unit,
    onDismissSelection: () -> Unit = {},
    onTapHighlightedSpan: (TextHighlightSpan) -> Unit = {},
    onReportHighlightBounds: (String, List<Pair<TextHighlightSpan, List<Rect>>>) -> Unit = { _, _ -> },
    onTapBlockInHighlighter: (Int) -> Unit,
    onLongPressBlock: (Int, ArticleBlock) -> Unit,
    onShareQuote: (String) -> Unit,
    onOpenImage: (ArticleBlock) -> Unit,
    onOpenVideo: (ArticleBlock) -> Unit,
    onPrevArticle: () -> Unit,
    onNextArticle: () -> Unit,
    onScrollProgress: (Float) -> Unit
) {
    val scrollState = rememberScrollState()
    val palette = resolveArticlePalette(article, issue.accentHex, theme)
    val highlightedIndices = issue.highlightedBlocks[article.id].orEmpty()
    val highlightColorsMap = issue.blockHighlightColors[article.id].orEmpty()
    val articleTextSpans = issue.textHighlights[article.id].orEmpty()
    val hasHeaderPassageBookmark = remember(issue.bookmarks, article.id) {
        issue.bookmarks.any {
            it.articleId == article.id && it.blockIndex < 0 && it.passageText.isNotBlank()
        }
    }
    val bookmarkedBlockIndices = remember(issue.bookmarks, article.id) {
        issue.bookmarks.asSequence()
            .filter { it.articleId == article.id && it.blockIndex >= 0 && it.passageText.isNotBlank() }
            .map { it.blockIndex }
            .toSet()
    }
    val effectiveBilingual = prefs.bilingualEnabled && article.hasBilingualContent()
    val secBlocks = remember(article.id, article.secondaryBody) {
        SmartEditorialEngine.resolveSecondaryBlocks(article)
    }
    var lastHandledJumpNonce by remember(issue.id) { mutableIntStateOf(0) }

    LaunchedEffect(scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress) {
            onDismissSelection()
        }
    }

    LaunchedEffect(scrollState.value, scrollState.maxValue, article.id) {
        val max = scrollState.maxValue
        val frac = if (max <= 0) 1f else (scrollState.value.toFloat() / max.toFloat()).coerceIn(0.04f, 1f)
        onScrollProgress(frac)
    }

    ArticleStyledSurface(
        article = article,
        palette = palette,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onTapCanvas
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useTwoColumns = when (prefs.layoutMode) {
                ReaderLayoutMode.SMART_AUTO -> maxWidth >= 720.dp
                ReaderLayoutMode.MAGAZINE_SPREAD -> maxWidth >= 560.dp
                ReaderLayoutMode.SINGLE_COLUMN -> false
            }

            val maxContentWidth = if (useTwoColumns) 980.dp else 660.dp
            val bodyBlocks = remember(article.id, article.body, article.pullQuote, article.blocks) {
                SmartEditorialEngine.resolveArticleBlocks(article)
            }
            val headerRequester = remember(article.id) { BringIntoViewRequester() }
            val blockRequesters = remember(article.id, bodyBlocks.size) {
                List(bodyBlocks.size) { BringIntoViewRequester() }
            }

            LaunchedEffect(article.id, tocJumpNonce, scrollState.maxValue) {
                onDismissSelection()
                if (tocJumpNonce > lastHandledJumpNonce && tocJumpNonce > 0) {
                    lastHandledJumpNonce = tocJumpNonce
                    val targetBlkIdx = tocJumpBlockIndex?.takeIf { it in bodyBlocks.indices }
                        ?: tocJumpSnippet?.trim()?.takeIf { it.isNotBlank() }?.let { q ->
                            bodyBlocks.indexOfFirst { blk ->
                                blk.text.contains(q, ignoreCase = true) ||
                                    blk.title.contains(q, ignoreCase = true)
                            }.takeIf { it >= 0 }
                        }
                    // Allow one layout pass when switching articles so BringIntoViewRequester coordinates settle
                    delay(24L)
                    if (targetBlkIdx != null) {
                        blockRequesters.getOrNull(targetBlkIdx)?.bringIntoView()
                    } else if (tocJumpBlockIndex == null && !tocJumpSnippet.isNullOrBlank()) {
                        headerRequester.bringIntoView()
                    } else if (tocJumpProgress != null) {
                        scrollState.scrollTo((scrollState.maxValue * tocJumpProgress!!.coerceIn(0f, 1f)).toInt())
                    } else {
                        scrollState.scrollTo(0)
                    }
                } else if (tocJumpNonce == 0) {
                    scrollState.scrollTo((scrollState.maxValue * issue.lastReadProgress.coerceIn(0f, 1f)).toInt())
                } else {
                    scrollState.scrollTo(0)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(top = 8.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                key(article.id, clearSelectionNonce) {
                SelectionContainer {
                    Column(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
                        Box(modifier = Modifier.bringIntoViewRequester(headerRequester)) {
                            ArticleHeaderBlock(
                                article = article,
                                articleIndex = articleIndex,
                                issueDate = issue.date,
                                theme = theme,
                                palette = palette,
                                bilingualEnabled = effectiveBilingual,
                                bilingualLanguage = prefs.bilingualLanguage,
                                textHighlights = articleTextSpans.filter { it.blockIndex < 0 },
                                highlightInstancePrefix = "${article.id}:scroll:hdr",
                                isFocused = (focusedBlockKey == "${article.id}:-1"),
                                isPassageBookmarked = hasHeaderPassageBookmark,
                                onTapHighlightedSpan = onTapHighlightedSpan,
                                onReportHighlightBounds = onReportHighlightBounds,
                            )
                        }

                        if (useTwoColumns && bodyBlocks.size >= 3) {
                            val splitIdx = (bodyBlocks.size + 1) / 2
                            val leftBlocks = bodyBlocks.subList(0, splitIdx)
                            val rightBlocks = bodyBlocks.subList(splitIdx, bodyBlocks.size)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(28.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    leftBlocks.forEachIndexed { i, block ->
                                        val blockHex = highlightColorsMap[i]
                                            ?: if (highlightedIndices.contains(i)) HighlightColor.AMBER.hex else null
                                        val secBlk = if (effectiveBilingual) secBlocks.getOrNull(i) else null
                                        val reqMod = blockRequesters.getOrNull(i)?.let {
                                            Modifier.bringIntoViewRequester(it)
                                        } ?: Modifier
                                        Box(modifier = reqMod) {
                                            RenderRichArticleBlock(
                                                block = block,
                                                isFirstParagraph = i == 0,
                                                isFocused = (focusedBlockKey == "${article.id}:$i"),
                                                highlightInstanceKey = "${article.id}:scroll:b$i",
                                                highlightHex = blockHex,
                                                hasPassageBookmark = i in bookmarkedBlockIndices,
                                                textHighlights = articleTextSpans.filter { it.blockIndex == i },
                                                onTapHighlightedSpan = onTapHighlightedSpan,
                                                onReportHighlightBounds = onReportHighlightBounds,
                                                secondaryBlock = secBlk,
                                                secondaryLangLabel = article.secondaryLangLabel,
                                                secondaryParagraphText = secBlk?.text,
                                                highlighterPenMode = highlighterPenMode,
                                                fontOverride = article.fontChoice,
                                                dropCapOverride = article.dropCapEnabled,
                                                prefs = prefs,
                                                theme = theme,
                                                palette = palette,
                                                onTapInHighlighter = { onTapBlockInHighlighter(i) },
                                                onLongPressBlock = { onLongPressBlock(i, block) },
                                                onShareQuote = onShareQuote,
                                                onOpenImage = onOpenImage,
                                                onOpenVideo = onOpenVideo
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(0.75.dp)
                                        .height(360.dp)
                                        .background(palette.border)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    rightBlocks.forEachIndexed { j, block ->
                                        val idx = splitIdx + j
                                        val blockHex = highlightColorsMap[idx]
                                            ?: if (highlightedIndices.contains(idx)) HighlightColor.AMBER.hex else null
                                        val secBlk = if (effectiveBilingual) secBlocks.getOrNull(idx) else null
                                        val reqMod = blockRequesters.getOrNull(idx)?.let {
                                            Modifier.bringIntoViewRequester(it)
                                        } ?: Modifier
                                        Box(modifier = reqMod) {
                                            RenderRichArticleBlock(
                                                block = block,
                                                isFirstParagraph = false,
                                                isFocused = (focusedBlockKey == "${article.id}:$idx"),
                                                highlightInstanceKey = "${article.id}:scroll:b$idx",
                                                highlightHex = blockHex,
                                                hasPassageBookmark = idx in bookmarkedBlockIndices,
                                                textHighlights = articleTextSpans.filter { it.blockIndex == idx },
                                                onTapHighlightedSpan = onTapHighlightedSpan,
                                                onReportHighlightBounds = onReportHighlightBounds,
                                                secondaryBlock = secBlk,
                                                secondaryLangLabel = article.secondaryLangLabel,
                                                secondaryParagraphText = secBlk?.text,
                                                highlighterPenMode = highlighterPenMode,
                                                fontOverride = article.fontChoice,
                                                dropCapOverride = article.dropCapEnabled,
                                                prefs = prefs,
                                                theme = theme,
                                                palette = palette,
                                                onTapInHighlighter = { onTapBlockInHighlighter(idx) },
                                                onLongPressBlock = { onLongPressBlock(idx, block) },
                                                onShareQuote = onShareQuote,
                                                onOpenImage = onOpenImage,
                                                onOpenVideo = onOpenVideo
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                bodyBlocks.forEachIndexed { i, block ->
                                    val blockHex = highlightColorsMap[i]
                                        ?: if (highlightedIndices.contains(i)) HighlightColor.AMBER.hex else null
                                    val secBlk = if (effectiveBilingual) secBlocks.getOrNull(i) else null
                                    val reqMod = blockRequesters.getOrNull(i)?.let {
                                        Modifier.bringIntoViewRequester(it)
                                    } ?: Modifier
                                    Box(modifier = reqMod) {
                                        RenderRichArticleBlock(
                                            block = block,
                                            isFirstParagraph = i == 0,
                                            isFocused = (focusedBlockKey == "${article.id}:$i"),
                                            highlightInstanceKey = "${article.id}:scroll:b$i",
                                            highlightHex = blockHex,
                                            hasPassageBookmark = i in bookmarkedBlockIndices,
                                            textHighlights = articleTextSpans.filter { it.blockIndex == i },
                                            onTapHighlightedSpan = onTapHighlightedSpan,
                                            onReportHighlightBounds = onReportHighlightBounds,
                                            secondaryBlock = secBlk,
                                            secondaryLangLabel = article.secondaryLangLabel,
                                            secondaryParagraphText = secBlk?.text,
                                            highlighterPenMode = highlighterPenMode,
                                            fontOverride = article.fontChoice,
                                            dropCapOverride = article.dropCapEnabled,
                                            prefs = prefs,
                                            theme = theme,
                                            palette = palette,
                                            onTapInHighlighter = { onTapBlockInHighlighter(i) },
                                            onLongPressBlock = { onLongPressBlock(i, block) },
                                            onShareQuote = onShareQuote,
                                            onOpenImage = onOpenImage,
                                            onOpenVideo = onOpenVideo
                                        )
                                    }
                                }
                            }
                        }

                        if (effectiveBilingual && secBlocks.size > bodyBlocks.size) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                secBlocks.drop(bodyBlocks.size).forEach { extraSec ->
                                    SecondaryArticleBlockView(
                                        block = extraSec,
                                        langLabel = article.secondaryLangLabel.ifBlank { prefs.bilingualLanguage.label },
                                        palette = palette,
                                        prefs = prefs
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))
                        HorizontalDivider(thickness = 0.75.dp, color = palette.border)
                        Spacer(modifier = Modifier.height(16.dp))

                        ArticlePrevNextFooter(
                            articleIndex = articleIndex,
                            totalArticles = totalArticles,
                            palette = palette,
                            onPrev = onPrevArticle,
                            onNext = onNextArticle
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun ArticleHeaderBlock(
    article: Article,
    articleIndex: Int,
    issueDate: String,
    theme: ReaderThemeMode,
    palette: ResolvedArticlePalette,
    bilingualEnabled: Boolean = false,
    bilingualLanguage: BilingualLanguage = BilingualLanguage.HI,
    textHighlights: List<TextHighlightSpan> = emptyList(),
    highlightInstancePrefix: String = "${article.id}:hdr",
    isFocused: Boolean = false,
    isPassageBookmarked: Boolean = false,
    onTapHighlightedSpan: (TextHighlightSpan) -> Unit = {},
    onReportHighlightBounds: (String, List<Pair<TextHighlightSpan, List<Rect>>>) -> Unit = { _, _ -> },
) {
    val numStr = (articleIndex + 1).toString().padStart(2, '0')
    val mins = SmartEditorialEngine.estimateReadMinutes(article.body)
    val headerFocusMod = if (isFocused) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.accent.copy(alpha = 0.12f))
            .border(1.5.dp, palette.accent.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    } else {
        Modifier.fillMaxWidth()
    }

    Column(modifier = headerFocusMod) {
        if (isPassageBookmarked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                PassageBookmarkBadge(palette.accent)
            }
        }
        Text(
            text = "$numStr / ${article.category} • $mins MIN READ",
            color = palette.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        HighlightableReaderText(
            rawText = article.title,
            textHighlights = textHighlights,
            instanceKey = "$highlightInstancePrefix:title",
            color = palette.text,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 35.sp,
            letterSpacing = (-0.5).sp,
            defaultAccent = palette.accent,
            onTapHighlightedSpan = onTapHighlightedSpan,
            onReportHighlightBounds = onReportHighlightBounds
        )
        if (article.deck.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            HighlightableReaderText(
                rawText = article.deck,
                textHighlights = textHighlights,
                instanceKey = "$highlightInstancePrefix:deck",
                color = palette.muted,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 17.5.sp,
                lineHeight = 25.sp,
                defaultAccent = palette.accent,
                onTapHighlightedSpan = onTapHighlightedSpan,
                onReportHighlightBounds = onReportHighlightBounds
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "BY ${article.author.uppercase()}",
                color = palette.muted,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp
            )
            Text(
                text = article.date.ifBlank { issueDate },
                color = palette.muted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 0.75.dp, color = palette.border)
        Spacer(modifier = Modifier.height(16.dp))

        val imgBitmap = rememberLocalImageBitmap(article.imagePath)
        if (imgBitmap != null) {
            Image(
                bitmap = imgBitmap,
                contentDescription = article.caption.ifBlank { article.title },
                contentScale = ContentScale.Crop,
                colorFilter = opticalImageColorFilter(theme),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.75.dp, palette.border, RoundedCornerShape(14.dp))
            )
            if (article.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = article.caption,
                    color = palette.muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (bilingualEnabled && article.hasBilingualContent()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.card)
                    .border(0.75.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "BILINGUAL EDITION • ${(article.secondaryLangLabel.ifBlank { bilingualLanguage.label }).uppercase()}",
                    color = palette.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.2.sp
                )
                if (article.secondaryTitle.isNotBlank()) {
                    Text(
                        text = article.secondaryTitle,
                        color = palette.text,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RenderRichArticleBlock(
    block: ArticleBlock,
    isFirstParagraph: Boolean,
    isFocused: Boolean = false,
    highlightInstanceKey: String = block.id,
    highlightHex: String? = null,
    hasPassageBookmark: Boolean = false,
    textHighlights: List<TextHighlightSpan> = emptyList(),
    onTapHighlightedSpan: (TextHighlightSpan) -> Unit = {},
    onReportHighlightBounds: (String, List<Pair<TextHighlightSpan, List<Rect>>>) -> Unit = { _, _ -> },
    secondaryBlock: ArticleBlock? = null,
    secondaryLangLabel: String = "",
    secondaryParagraphText: String? = null,
    highlighterPenMode: Boolean = false,
    fontOverride: ReaderFontChoice?,
    dropCapOverride: Boolean?,
    prefs: ReaderPreferences,
    theme: ReaderThemeMode,
    palette: ResolvedArticlePalette,
    onTapInHighlighter: () -> Unit = {},
    onLongPressBlock: () -> Unit,
    onShareQuote: (String) -> Unit,
    onOpenImage: (ArticleBlock) -> Unit,
    onOpenVideo: (ArticleBlock) -> Unit
) {
    val effectiveFont = fontOverride ?: prefs.fontChoice
    val effectiveDropCap = dropCapOverride ?: prefs.dropCapEnabled
    val fontFamily = when (effectiveFont) {
        ReaderFontChoice.SERIF -> FontFamily.Serif
        ReaderFontChoice.SANS -> FontFamily.SansSerif
        ReaderFontChoice.MONO -> FontFamily.Monospace
    }
    val fontSize = prefs.fontSizeSp.sp
    val lineHeight = (prefs.fontSizeSp * prefs.leading.multiplier).sp
    val align = if (prefs.justifiedText) TextAlign.Justify else TextAlign.Start

    val inkColor = highlightHex?.let { parseHexColor(it, palette.accent) }
    val baseContainerModifier = if (inkColor != null) {
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(inkColor.copy(alpha = 0.20f))
            .border(1.dp, inkColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
    } else {
        Modifier
    }
    val containerModifier = if (isFocused) {
        baseContainerModifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent.copy(alpha = 0.12f))
            .border(1.5.dp, palette.accent.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    } else {
        baseContainerModifier
    }
    val nonParagraphFocusModifier = if (isFocused) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent.copy(alpha = 0.12f))
            .border(1.5.dp, palette.accent.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    } else {
        Modifier
    }

    if (hasPassageBookmark) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp),
            horizontalArrangement = Arrangement.End
        ) {
            PassageBookmarkBadge(palette.accent)
        }
    }

    when (block.type) {
        ArticleBlockType.HEADING -> {
            Column(
                modifier = nonParagraphFocusModifier.semantics { heading() }
            ) {
                HighlightableReaderText(
                    rawText = block.text,
                    textHighlights = textHighlights,
                    instanceKey = "$highlightInstanceKey:hdg",
                    color = palette.text,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = (prefs.fontSizeSp + 5).sp,
                    lineHeight = (prefs.fontSizeSp + 10).sp,
                    defaultAccent = palette.accent,
                    modifier = Modifier.padding(top = 6.dp),
                    onTapHighlightedSpan = onTapHighlightedSpan,
                    onReportHighlightBounds = onReportHighlightBounds
                )
                if (secondaryBlock != null && secondaryBlock.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SecondaryArticleBlockView(
                        block = secondaryBlock,
                        langLabel = secondaryLangLabel.ifBlank { prefs.bilingualLanguage.label },
                        palette = palette,
                        prefs = prefs
                    )
                }
            }
        }
        ArticleBlockType.QUOTE -> {
            val quote = block.text.trim('“', '”', '"', ' ')
            Column(
                modifier = nonParagraphFocusModifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.card)
                    .border(
                        if (isFocused) 1.5.dp else 0.75.dp,
                        if (isFocused) palette.accent.copy(alpha = 0.85f) else palette.border,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(48.dp)
                            .background(palette.accent)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    HighlightableReaderText(
                        rawText = "“$quote”",
                        textHighlights = textHighlights,
                        instanceKey = "$highlightInstanceKey:qte",
                        color = palette.text,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = (prefs.fontSizeSp + 2).sp,
                        lineHeight = ((prefs.fontSizeSp + 2) * 1.48f).sp,
                        defaultAccent = palette.accent,
                        modifier = Modifier.weight(1f),
                        onTapHighlightedSpan = onTapHighlightedSpan,
                        onReportHighlightBounds = onReportHighlightBounds
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.bg)
                            .border(0.75.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable { onShareQuote(quote) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share Quote Card",
                                tint = palette.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Share Quote Card",
                                color = palette.text,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
        ArticleBlockType.INLINE_IMAGE -> {
            val imgBitmap = rememberLocalImageBitmap(block.mediaUrl)
            val isPolaroid = block.mediaFrame == MediaFrameStyle.POLAROID
            DisableSelection {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { mod ->
                            when (block.mediaFrame) {
                                MediaFrameStyle.CLEAN -> mod
                                MediaFrameStyle.EDITORIAL_BORDER -> mod
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                                    .padding(8.dp)
                                MediaFrameStyle.POLAROID -> mod
                                    .shadow(6.dp, RoundedCornerShape(6.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFAF8F4))
                                    .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 14.dp)
                                MediaFrameStyle.CINEMA_GLOW -> mod
                                    .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = palette.accent)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.2.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                                    .padding(4.dp)
                            }
                        }
                ) {
                    if (imgBitmap != null) {
                        Image(
                            bitmap = imgBitmap,
                            contentDescription = block.caption.ifBlank { "Article image" },
                            contentScale = ContentScale.Crop,
                            colorFilter = opticalImageColorFilter(theme),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(if (isPolaroid) 2.dp else 10.dp))
                                .clickable { onOpenImage(block) }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .border(0.75.dp, palette.border, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (block.mediaUrl.isBlank()) "Image missing" else "Image unavailable (${block.mediaUrl.take(24)})",
                                color = palette.muted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    if (block.caption.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = block.caption,
                            color = if (isPolaroid) Color(0xFF3F3D39) else palette.muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }
        ArticleBlockType.VIDEO -> {
            val isDirectVideo = isDirectVideoUrl(block.mediaUrl)
            val ytId = remember(block.mediaUrl) { extractYouTubeId(block.mediaUrl) }
            val posterUrl = remember(ytId) { ytId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }.orEmpty() }
            val ytPoster = rememberLocalImageBitmap(posterUrl)
            val localThumb = if (isDirectVideo) rememberVideoThumbnailBitmap(block.mediaUrl) else null
            val posterBmp = ytPoster ?: localThumb

            DisableSelection {
                Surface(
                    onClick = { onOpenVideo(block) },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0D0F16),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(185.dp)
                                .background(Color(0xFF131622)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (posterBmp != null) {
                                Image(
                                    bitmap = posterBmp,
                                    contentDescription = block.caption.ifBlank { "Video preview" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.92f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play video",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = when {
                                        ytId != null -> "YOUTUBE EMBED"
                                        isDirectVideo -> "VIDEO DISPATCH"
                                        else -> "EMBEDDED VIDEO"
                                    },
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = block.caption.ifBlank { "Tap to play video in theater mode" },
                                color = Color(0xFFF5F3EE),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            if (block.mediaUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = block.mediaUrl,
                                    color = Color(0xFF9CA3AF),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        ArticleBlockType.CALLOUT -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isFocused) palette.accent.copy(alpha = 0.14f) else palette.card)
                    .border(
                        if (isFocused) 1.5.dp else 1.dp,
                        if (isFocused) palette.accent else palette.accent.copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(14.dp)
            ) {
                HighlightableReaderText(
                    rawText = block.title.ifBlank { "EDITORIAL NOTE" }.uppercase(),
                    textHighlights = textHighlights,
                    instanceKey = "$highlightInstanceKey:cal_t",
                    color = palette.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 1.3.sp,
                    defaultAccent = palette.accent,
                    onTapHighlightedSpan = onTapHighlightedSpan,
                    onReportHighlightBounds = onReportHighlightBounds
                )
                Spacer(modifier = Modifier.height(6.dp))
                HighlightableReaderText(
                    rawText = block.text,
                    textHighlights = textHighlights,
                    instanceKey = "$highlightInstanceKey:cal_b",
                    color = palette.text,
                    fontFamily = fontFamily,
                    fontSize = (prefs.fontSizeSp - 1).sp,
                    lineHeight = ((prefs.fontSizeSp - 1) * 1.55f).sp,
                    defaultAccent = palette.accent,
                    onTapHighlightedSpan = onTapHighlightedSpan,
                    onReportHighlightBounds = onReportHighlightBounds
                )
            }
        }
        ArticleBlockType.DIVIDER -> {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), thickness = 0.75.dp, color = palette.border)
                Text(
                    text = "  ❦  ",
                    color = palette.accent,
                    fontSize = 16.sp
                )
                HorizontalDivider(modifier = Modifier.weight(1f), thickness = 0.75.dp, color = palette.border)
            }
        }
        ArticleBlockType.PARAGRAPH -> {
            val useDropCap = isFirstParagraph && effectiveDropCap && block.text.length > 1
            Column(modifier = containerModifier) {
                HighlightableReaderText(
                    rawText = block.text,
                    textHighlights = textHighlights,
                    instanceKey = "$highlightInstanceKey:par",
                    color = palette.text,
                    fontFamily = fontFamily,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    textAlign = align,
                    dropCap = useDropCap,
                    dropCapColor = palette.accent,
                    dropCapSize = (prefs.fontSizeSp * 2.1f).sp,
                    defaultAccent = palette.accent,
                    onTapHighlightedSpan = onTapHighlightedSpan,
                    onReportHighlightBounds = onReportHighlightBounds
                )
                ParagraphFooterEnhancements(
                    highlightHex = highlightHex,
                    inkColor = inkColor,
                    secondaryBlock = secondaryBlock,
                    secondaryLangLabel = secondaryLangLabel,
                    prefs = prefs,
                    palette = palette,
                    onShareQuote = { onShareQuote(block.text) }
                )
            }
        }
    }
}

private fun extractYouTubeId(rawUrl: String): String? {
    val match = Regex("(?:youtube\\.com/(?:watch\\?v=|shorts/|embed/)|youtu\\.be/)([A-Za-z0-9_-]{6,})").find(rawUrl.trim())
    return match?.groupValues?.getOrNull(1)
}

private fun isDirectVideoUrl(url: String): Boolean {
    val low = url.lowercase().substringBefore('?')
    return low.endsWith(".mp4") || low.endsWith(".m4v") || low.endsWith(".webm") ||
        low.endsWith(".mov") || !url.startsWith("http")
}

private fun normalizeEmbedUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    val ytId = extractYouTubeId(trimmed)
    if (ytId != null) {
        return "https://www.youtube-nocookie.com/embed/$ytId?autoplay=1&playsinline=1&rel=0"
    }
    val vimeo = Regex("vimeo\\.com/(\\d+)").find(trimmed)
    if (vimeo != null) {
        return "https://player.vimeo.com/video/${vimeo.groupValues[1]}?autoplay=1"
    }
    return trimmed
}

@Composable
private fun ImageLightboxDialog(
    imageBlock: ArticleBlock,
    onDismiss: () -> Unit
) {
    val bmp = rememberLocalImageBitmap(imageBlock.mediaUrl)
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 4f)
                        scale = next
                        if (next > 1.05f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = imageBlock.caption,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
            if (imageBlock.caption.isNotBlank()) {
                Text(
                    text = imageBlock.caption,
                    color = Color(0xFFE5E7EB),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(20.dp)
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun VideoTheaterDialog(
    videoBlock: ArticleBlock,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val url = videoBlock.mediaUrl.trim()
    val isDirect = isDirectVideoUrl(url)
    var videoError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF07080C),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, Color(0xFF272A38), RoundedCornerShape(18.dp))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = videoBlock.caption.ifBlank { "MEDIA PLAYER" },
                        color = Color(0xFFF5F3EE),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (url.startsWith("http")) {
                        Text(
                            text = "Open ↗",
                            color = Color(0xFF60A5FA),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (url.isBlank() || videoError) {
                        Text(
                            text = if (videoError) "Unable to play video stream. Tap Open ↗ above." else "No video URL or file attached.",
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.5.sp
                        )
                    } else if (isDirect) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    val uri = if (url.startsWith("http")) Uri.parse(url) else Uri.fromFile(File(url))
                                    setVideoURI(uri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        videoError = true
                                        true
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val embedUrl = remember(url) { normalizeEmbedUrl(url) }
                        val html = remember(embedUrl) {
                            """
                            <!DOCTYPE html>
                            <html>
                            <head>
                              <meta name="viewport" content="width=device-width, initial-scale=1.0">
                              <style>html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}iframe{width:100%;height:100%;border:0;}</style>
                            </head>
                            <body>
                              <iframe src="$embedUrl" allow="autoplay; encrypted-media; fullscreen; picture-in-picture" allowfullscreen></iframe>
                            </body>
                            </html>
                            """.trimIndent()
                        }
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.mediaPlaybackRequiresUserGesture = false
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    webViewClient = WebViewClient()
                                    webChromeClient = WebChromeClient()
                                    loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "UTF-8", null)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticlePrevNextFooter(
    articleIndex: Int,
    totalArticles: Int,
    palette: ResolvedArticlePalette,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPrev,
            enabled = articleIndex > 0,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.75.dp, palette.border)
        ) {
            Text(
                text = "← Previous",
                color = if (articleIndex > 0) palette.text else palette.muted.copy(alpha = 0.4f),
                fontSize = 13.sp
            )
        }

        Text(text = "❦", color = palette.muted, fontSize = 18.sp)

        Button(
            onClick = onNext,
            enabled = articleIndex < totalArticles - 1,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.card,
                contentColor = palette.text,
                disabledContainerColor = palette.card.copy(alpha = 0.4f),
                disabledContentColor = palette.muted.copy(alpha = 0.4f)
            ),
            border = BorderStroke(0.75.dp, palette.border)
        ) {
            Text(text = "Next →", fontSize = 13.sp)
        }
    }
}

@Composable
private fun ReaderDisplayPopover(
    prefs: ReaderPreferences,
    theme: ReaderThemeMode,
    accent: Color,
    articleHasBilingual: Boolean = false,
    secondaryLangLabel: String = "Translation",
    onThemeChange: (ReaderThemeMode) -> Unit,
    onPageEffectChange: (PageTurnEffect) -> Unit,
    onLayoutChange: (ReaderLayoutMode) -> Unit,
    onFontChange: (ReaderFontChoice) -> Unit,
    onFontSizeDelta: (Int) -> Unit,
    onLeadingChange: (ReaderLeading) -> Unit,
    onToggleDropCap: () -> Unit,
    onToggleJustified: () -> Unit,
    onToggleBilingual: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = theme.bgColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.9.dp, theme.borderColor),
        shadowElevation = 20.dp,
        modifier = Modifier.widthIn(max = 365.dp).fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "KINDLE OPTICS & PAGE ENGINE",
                    color = theme.mutedColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Done",
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onClose)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Color & Paper Mode", color = theme.mutedColor, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReaderThemeMode.entries.forEach { mode ->
                        val active = mode == prefs.theme
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) theme.cardColor else Color.Transparent)
                                .border(
                                    if (active) 1.5.dp else 0.75.dp,
                                    if (active) accent else theme.borderColor,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onThemeChange(mode) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(mode.bgColor)
                                    .border(0.75.dp, theme.mutedColor.copy(alpha = 0.5f), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = mode.shortLabel,
                                color = theme.textColor,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Page-Turn Effect", color = theme.mutedColor, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PageTurnEffect.entries.forEach { eff ->
                        OptionPill(
                            label = eff.shortLabel,
                            active = eff == prefs.pageEffect,
                            theme = theme,
                            accent = accent,
                            modifier = Modifier.width(84.dp),
                            onClick = { onPageEffectChange(eff) }
                        )
                    }
                }
            }

            if (prefs.pageEffect == PageTurnEffect.SCROLL) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Smart Page Layout", color = theme.mutedColor, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReaderLayoutMode.entries.forEach { mode ->
                            OptionPill(
                                label = mode.label,
                                active = mode == prefs.layoutMode,
                                theme = theme,
                                accent = accent,
                                modifier = Modifier.weight(1f),
                                onClick = { onLayoutChange(mode) }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Typeface", color = theme.mutedColor, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReaderFontChoice.entries.forEach { fc ->
                            val short = when (fc) {
                                ReaderFontChoice.SERIF -> "Serif"
                                ReaderFontChoice.SANS -> "Sans"
                                ReaderFontChoice.MONO -> "Mono"
                            }
                            OptionPill(
                                label = short,
                                active = fc == prefs.fontChoice,
                                theme = theme,
                                accent = accent,
                                modifier = Modifier.weight(1f),
                                onClick = { onFontChange(fc) }
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Size (${prefs.fontSizeSp})", color = theme.mutedColor, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OptionPill(
                            label = "A-",
                            active = false,
                            theme = theme,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = { onFontSizeDelta(-1) }
                        )
                        OptionPill(
                            label = "A+",
                            active = false,
                            theme = theme,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = { onFontSizeDelta(1) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Line Spacing & Editorial Style", color = theme.mutedColor, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReaderLeading.entries.forEach { ld ->
                        OptionPill(
                            label = ld.label,
                            active = ld == prefs.leading,
                            theme = theme,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = { onLeadingChange(ld) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionPill(
                        label = "Drop Cap",
                        active = prefs.dropCapEnabled,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleDropCap
                    )
                    OptionPill(
                        label = "Justify",
                        active = prefs.justifiedText,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleJustified
                    )
                }

                if (articleHasBilingual) {
                    HorizontalDivider(thickness = 0.75.dp, color = theme.borderColor)
                    Text(
                        text = "BILINGUAL EDITION ($secondaryLangLabel)",
                        color = theme.mutedColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp
                    )
                    OptionPill(
                        label = if (prefs.bilingualEnabled) "Bilingual Mode • ON" else "Bilingual Mode • OFF",
                        active = prefs.bilingualEnabled,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onToggleBilingual
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionPill(
    label: String,
    active: Boolean,
    theme: ReaderThemeMode,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) theme.cardColor else Color.Transparent)
            .border(
                if (active) 1.4.dp else 0.75.dp,
                if (active) accent else theme.borderColor,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Button
                if (active) stateDescription = "Selected"
            }
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = theme.textColor,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ReaderHudChip(
    label: String,
    active: Boolean,
    theme: ReaderThemeMode,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else theme.cardColor)
            .border(0.75.dp, if (active) accent else theme.borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Button
                if (active) stateDescription = "Selected"
                if (!enabled) stateDescription = "Unavailable"
            }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (enabled) (if (active) accent else theme.textColor) else theme.mutedColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

private fun buildHighlightedParagraphText(
    raw: String,
    dropCap: Boolean,
    dropCapColor: Color,
    dropCapSize: TextUnit,
    textHighlights: List<TextHighlightSpan>,
    defaultAccent: Color
): AnnotatedString {
    return buildAnnotatedString {
        append(raw)
        if (dropCap && raw.length > 1) {
            addStyle(
                SpanStyle(
                    color = dropCapColor,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = dropCapSize
                ),
                0,
                1
            )
        }
        textHighlights.forEach { span ->
            val needle = span.text.trim()
            if (needle.length >= 2) {
                val bg = parseHexColor(span.colorHex, defaultAccent).copy(alpha = 0.34f)
                var searchFrom = 0
                while (searchFrom < raw.length) {
                    val foundIdx = raw.indexOf(needle, startIndex = searchFrom, ignoreCase = true)
                    if (foundIdx < 0) break
                    addStyle(SpanStyle(background = bg), foundIdx, foundIdx + needle.length)
                    addStringAnnotation("HL_ID", span.id, foundIdx, foundIdx + needle.length)
                    searchFrom = foundIdx + needle.length
                }
            }
        }
    }
}

@Composable
private fun HighlightableReaderText(
    rawText: String,
    textHighlights: List<TextHighlightSpan>,
    instanceKey: String,
    color: Color,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    defaultAccent: Color,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    dropCap: Boolean = false,
    dropCapColor: Color = defaultAccent,
    dropCapSize: TextUnit = TextUnit.Unspecified,
    modifier: Modifier = Modifier,
    onTapHighlightedSpan: (TextHighlightSpan) -> Unit = {},
    onReportHighlightBounds: (String, List<Pair<TextHighlightSpan, List<Rect>>>) -> Unit = { _, _ -> }
) {
    val observedBlockIndex = remember(instanceKey) {
        SelectionBlockIndexPattern.find(instanceKey)?.groupValues?.get(1)?.toIntOrNull() ?: -1
    }
    val onSelectionBlockIndexObserved = LocalSelectionBlockIndexObserved.current
    val annotated = remember(rawText, dropCap, dropCapColor, dropCapSize, textHighlights, defaultAccent) {
        buildHighlightedParagraphText(
            raw = rawText,
            dropCap = dropCap,
            dropCapColor = dropCapColor,
            dropCapSize = dropCapSize,
            textHighlights = textHighlights,
            defaultAccent = defaultAccent
        )
    }
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    DisposableEffect(instanceKey) {
        onDispose {
            onReportHighlightBounds(instanceKey, emptyList())
        }
    }

    LaunchedEffect(annotated, textHighlights, textLayout, layoutCoords) {
        publishHighlightBounds(
            instanceKey = instanceKey,
            annotated = annotated,
            textHighlights = textHighlights,
            layout = textLayout,
            coords = layoutCoords,
            onReportBounds = onReportHighlightBounds
        )
    }

    Text(
        text = annotated,
        color = color,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        fontSize = fontSize,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
        textAlign = textAlign ?: TextAlign.Unspecified,
        onTextLayout = { layout ->
            textLayout = layout
            publishHighlightBounds(
                instanceKey = instanceKey,
                annotated = annotated,
                textHighlights = textHighlights,
                layout = layout,
                coords = layoutCoords,
                onReportBounds = onReportHighlightBounds
            )
        },
        modifier = modifier
            .onGloballyPositioned { coords ->
                layoutCoords = coords
                publishHighlightBounds(
                    instanceKey = instanceKey,
                    annotated = annotated,
                    textHighlights = textHighlights,
                    layout = textLayout,
                    coords = coords,
                    onReportBounds = onReportHighlightBounds
                )
            }
            .pointerInput(annotated, textHighlights, observedBlockIndex, onSelectionBlockIndexObserved) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onSelectionBlockIndexObserved(observedBlockIndex)
                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                    if (textHighlights.isEmpty()) return@awaitEachGesture
                    val layout = textLayout ?: return@awaitEachGesture
                    val charIdx = layout.getOffsetForPosition(up.position)
                    val hitId = annotated
                        .getStringAnnotations("HL_ID", charIdx, charIdx)
                        .firstOrNull()?.item
                    if (hitId != null) {
                        val span = textHighlights.firstOrNull { it.id == hitId }
                        if (span != null) {
                            up.consume()
                            onTapHighlightedSpan(span)
                        }
                    }
                }
            }
    )
}

private fun publishHighlightBounds(
    instanceKey: String,
    annotated: AnnotatedString,
    textHighlights: List<TextHighlightSpan>,
    layout: TextLayoutResult?,
    coords: LayoutCoordinates?,
    onReportBounds: (String, List<Pair<TextHighlightSpan, List<Rect>>>) -> Unit
) {
    if (layout == null || coords == null || !coords.isAttached || textHighlights.isEmpty()) {
        onReportBounds(instanceKey, emptyList())
        return
    }
    val byId = textHighlights.associateBy { it.id }
    val textLen = layout.layoutInput.text.length
    if (textLen <= 0) {
        onReportBounds(instanceKey, emptyList())
        return
    }
    val entries = annotated.getStringAnnotations("HL_ID", 0, annotated.length)
        .mapNotNull { ann ->
            val span = byId[ann.item] ?: return@mapNotNull null
            val start = ann.start.coerceIn(0, textLen - 1)
            val end = ann.end.coerceIn(start + 1, textLen)
            if (end <= start) return@mapNotNull null
            val startLine = layout.getLineForOffset(start)
            val endLine = layout.getLineForOffset((end - 1).coerceAtLeast(start))
            val lineRects = (startLine..endLine).mapNotNull { line ->
                val lStart = maxOf(start, layout.getLineStart(line))
                val lEnd = minOf(end, layout.getLineEnd(line, visibleEnd = true))
                if (lEnd <= lStart) null
                else {
                    val bStart = layout.getBoundingBox(lStart)
                    val bEnd = layout.getBoundingBox((lEnd - 1).coerceAtLeast(lStart))
                    val localLeft = minOf(bStart.left, bEnd.left)
                    val localTop = minOf(bStart.top, bEnd.top)
                    val localRight = maxOf(bStart.right, bEnd.right)
                    val localBottom = maxOf(bStart.bottom, bEnd.bottom)
                    val tl = coords.localToRoot(Offset(localLeft, localTop))
                    val br = coords.localToRoot(Offset(localRight, localBottom))
                    Rect(
                        left = minOf(tl.x, br.x),
                        top = minOf(tl.y, br.y),
                        right = maxOf(tl.x, br.x),
                        bottom = maxOf(tl.y, br.y)
                    )
                }
            }
            if (lineRects.isEmpty()) null else span to lineRects
        }
    onReportBounds(instanceKey, entries)
}

private fun rectsMeaningfullyOverlap(selectionRect: Rect, spanRects: List<Rect>): Boolean {
    return spanRects.any { r ->
        val left = maxOf(selectionRect.left, r.left)
        val top = maxOf(selectionRect.top, r.top)
        val right = minOf(selectionRect.right, r.right)
        val bottom = minOf(selectionRect.bottom, r.bottom)
        (right - left) > 4f &&
            (bottom - top) > 4f &&
            r.center.y in selectionRect.top..selectionRect.bottom
    }
}

@Composable
private fun PassageBookmarkBadge(accent: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .semantics { contentDescription = "Saved passage bookmark" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(11.dp)) {
            val bookmark = Path().apply {
                moveTo(size.width * 0.2f, size.height * 0.08f)
                lineTo(size.width * 0.8f, size.height * 0.08f)
                lineTo(size.width * 0.8f, size.height * 0.95f)
                lineTo(size.width * 0.5f, size.height * 0.7f)
                lineTo(size.width * 0.2f, size.height * 0.95f)
                close()
            }
            drawPath(bookmark, accent)
        }
    }
}

@Composable
private fun SecondaryArticleBlockView(
    block: ArticleBlock,
    langLabel: String,
    palette: ResolvedArticlePalette,
    prefs: ReaderPreferences
) {
    when (block.type) {
        ArticleBlockType.DIVIDER -> {
            HorizontalDivider(thickness = 0.75.dp, color = palette.accent.copy(alpha = 0.35f))
        }
        ArticleBlockType.HEADING -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.card)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "${langLabel.uppercase()} HEADING",
                    color = palette.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp
                )
                Text(
                    text = block.text,
                    color = palette.text,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = (prefs.fontSizeSp + 2).sp
                )
            }
        }
        ArticleBlockType.QUOTE -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.card)
                    .border(0.75.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "“${block.text.trim('“', '”', '"', ' ')}”",
                    color = palette.muted,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
        ArticleBlockType.CALLOUT -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.card)
                    .padding(10.dp)
            ) {
                Text(
                    text = block.title.ifBlank { langLabel.uppercase() },
                    color = palette.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
                Text(
                    text = block.text,
                    color = palette.muted,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            }
        }
        else -> {
            if (block.text.isBlank()) return
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.card)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(34.dp)
                        .background(palette.accent)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = langLabel.uppercase(),
                        color = palette.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = block.text,
                        color = palette.muted,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ParagraphFooterEnhancements(
    highlightHex: String?,
    inkColor: Color?,
    secondaryBlock: ArticleBlock?,
    secondaryLangLabel: String = "",
    prefs: ReaderPreferences,
    palette: ResolvedArticlePalette,
    onShareQuote: () -> Unit
) {
    if (inkColor != null) {
        val inkLabel = HighlightColor.entries.firstOrNull {
            it.hex.equals(highlightHex, ignoreCase = true)
        }?.label?.uppercase() ?: "HIGHLIGHTED"
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "✦ $inkLabel INK • SHARE AS CARD →",
            color = inkColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClick = onShareQuote)
        )
    }
    if (secondaryBlock != null) {
        Spacer(modifier = Modifier.height(8.dp))
        SecondaryArticleBlockView(
            block = secondaryBlock,
            langLabel = secondaryLangLabel.ifBlank { prefs.bilingualLanguage.label },
            palette = palette,
            prefs = prefs
        )
    }
}

@Composable
private fun MagicCardDialog(
    article: Article,
    theme: ReaderThemeMode,
    accent: Color,
    onShareQuote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val card: MagicCardData = remember(
        article.id,
        article.title,
        article.body,
        article.pullQuote,
        article.magicThesis,
        article.magicTakeaways
    ) {
        SmartEditorialEngine.generateMagicCard(article)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = theme.bgColor,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (card.isStudioAuthored) "✦ MAGIC CARD // STUDIO BRIEF" else "✦ MAGIC CARD // AUTO DISTILLED",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.2.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = theme.textColor)
                    }
                }

                Text(
                    text = card.articleTitle,
                    color = theme.textColor,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 25.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionPill(
                        label = "${card.wordCount} words",
                        active = false,
                        theme = theme,
                        accent = accent,
                        onClick = {}
                    )
                    OptionPill(
                        label = "${card.readMinutes} min",
                        active = false,
                        theme = theme,
                        accent = accent,
                        onClick = {}
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.cardColor)
                        .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CORE THESIS",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    )
                    Text(
                        text = "“${card.coreQuote}”",
                        color = theme.textColor,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(theme.bgColor)
                                .border(0.75.dp, theme.borderColor, RoundedCornerShape(8.dp))
                                .clickable { onShareQuote(card.coreQuote) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Share Quote Card",
                                color = accent,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Text(
                    text = "KEY TAKEAWAYS",
                    color = theme.mutedColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                card.takeaways.forEachIndexed { idx, line ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.cardColor.copy(alpha = 0.65f))
                            .padding(11.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "0${idx + 1}",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = line,
                            color = theme.textColor,
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

            }
        }
    }
}

@Composable
private fun BlockInspectorDialog(
    block: ArticleBlock,
    currentHighlightHex: String?,
    theme: ReaderThemeMode,
    accent: Color,
    onPickColor: (String?) -> Unit,
    onShareQuote: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = theme.bgColor,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, theme.borderColor),
            shadowElevation = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PASSAGE HIGHLIGHTER",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = theme.textColor)
                    }
                }

                Text(
                    text = block.text,
                    color = theme.mutedColor,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "HIGHLIGHT INK COLOR",
                    color = theme.mutedColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightColor.entries.forEach { ink ->
                        val inkCol = parseHexColor(ink.hex, accent)
                        val active = currentHighlightHex.equals(ink.hex, ignoreCase = true)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(inkCol.copy(alpha = if (active) 0.28f else 0.12f))
                                .border(
                                    if (active) 1.5.dp else 0.75.dp,
                                    inkCol,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onPickColor(ink.hex) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(inkCol)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ink.label,
                                color = theme.textColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentHighlightHex != null) {
                        OptionPill(
                            label = "Clear Ink",
                            active = false,
                            theme = theme,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = { onPickColor(null) }
                        )
                    }
                    OptionPill(
                        label = "Share Quote Card",
                        active = true,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = onShareQuote
                    )
                }

            }
        }
    }
}

@Composable
private fun BookmarkEditorDialog(
    bookmark: ReaderBookmark,
    theme: ReaderThemeMode,
    accent: Color,
    onSave: (String, String, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(bookmark.id) { mutableStateOf(bookmark.label) }
    var note by remember(bookmark.id) { mutableStateOf(bookmark.note) }
    var tagsText by remember(bookmark.id) { mutableStateOf(bookmark.tags.joinToString(", ")) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = theme.bgColor,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, theme.borderColor),
            shadowElevation = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "EDIT BOOKMARK",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = bookmark.passageText.ifBlank { "Reading position" },
                    color = theme.mutedColor,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Bookmark title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text("Tags, separated by commas") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionPill(
                        label = "Cancel",
                        active = false,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                    OptionPill(
                        label = "Save",
                        active = true,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSave(
                                label,
                                note,
                                tagsText.split(',').map { it.trim() }.filter { it.isNotBlank() }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightedSpanPopupDialog(
    span: TextHighlightSpan,
    theme: ReaderThemeMode,
    accent: Color,
    onChangeColor: (String) -> Unit,
    onSaveAnnotations: (String, List<String>) -> Unit,
    onRemove: () -> Unit,
    onSearchOnline: () -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember(span.id) { mutableStateOf(span.note) }
    var tagsText by remember(span.id) { mutableStateOf(span.tags.joinToString(", ")) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = theme.bgColor,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, parseHexColor(span.colorHex, accent)),
            shadowElevation = 22.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HIGHLIGHTED TEXT",
                        color = parseHexColor(span.colorHex, accent),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.2.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = theme.textColor)
                    }
                }

                Text(
                    text = "“${span.text}”",
                    color = theme.textColor,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "HIGHLIGHT COLOR",
                    color = theme.mutedColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text("Tags, separated by commas") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightColor.entries.forEach { ink ->
                        val inkCol = parseHexColor(ink.hex, accent)
                        val active = span.colorHex.equals(ink.hex, ignoreCase = true)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(inkCol.copy(alpha = if (active) 0.28f else 0.12f))
                                .border(if (active) 1.5.dp else 0.75.dp, inkCol, RoundedCornerShape(10.dp))
                                .clickable { onChangeColor(ink.hex) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(inkCol)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ink.label,
                                color = theme.textColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionPill(
                        label = "Web",
                        active = false,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = onSearchOnline
                    )
                    OptionPill(
                        label = "Save",
                        active = true,
                        theme = theme,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSaveAnnotations(
                                note,
                                tagsText.split(',').map { it.trim() }.filter { it.isNotBlank() }
                            )
                        }
                    )
                    OptionPill(
                        label = "Clear",
                        active = true,
                        theme = theme,
                        accent = Color(0xFFEF4444),
                        modifier = Modifier.weight(1f),
                        onClick = onRemove
                    )
                }
            }
        }
    }
}

private fun opticalImageColorFilter(theme: ReaderThemeMode): ColorFilter? {
    return when (theme) {
        ReaderThemeMode.EINK_BW -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0f) }
        )
        ReaderThemeMode.WARM_SEPIA -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.92f, 0.08f, 0.0f, 0f, 8f,
                    0.04f, 0.86f, 0.0f, 0f, 2f,
                    0.0f, 0.05f, 0.72f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReaderThemeMode.AMOLED_OBSIDIAN, ReaderThemeMode.COBALT_DUSK, ReaderThemeMode.CYBER_AMBER -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.88f, 0f, 0f, 0f, 0f,
                    0f, 0.88f, 0f, 0f, 0f,
                    0f, 0f, 0.90f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        else -> null
    }
}
