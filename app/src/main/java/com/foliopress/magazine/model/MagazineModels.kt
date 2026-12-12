package com.foliopress.magazine.model

import androidx.compose.ui.graphics.Color

enum class IssueType {
    DIGITAL,
    PDF
}

enum class CoverStyle(val label: String, val tagline: String) {
    SWISS("Swiss Minimalist", "Off-White Grid"),
    CLASSIC("Classic Print", "Warm Cream Serif"),
    NOCTURNE("Nocturne Dark", "AMOLED Ink"),
    EDITORIAL("Bold Editorial", "Full-Bleed Accent"),
    HOLO_GLASS("Futurist Wire", "Obsidian + Neon Hairline")
}

enum class ArticleBackgroundStyle(
    val label: String,
    val bgHex: Long?,
    val textHex: Long?,
    val mutedHex: Long?,
    val isDark: Boolean?
) {
    DEFAULT("Follow Theme", null, null, null, null),
    OBSIDIAN_NOIR("Obsidian Noir", 0xFF0E1016, 0xFFF3F4F6, 0xFF9CA3AF, true),
    WARM_PARCHMENT("Warm Parchment", 0xFFF6EFE0, 0xFF281F16, 0xFF6B5A48, false),
    MIDNIGHT_GRADIENT("Midnight Aura", 0xFF0A1020, 0xFFE5ECF6, 0xFF8EA1BD, true),
    EMERALD_SLATE("Emerald Slate", 0xFF0B1915, 0xFFE6F4EE, 0xFF86B09F, true),
    CUSTOM_COLOR("Custom Color", null, null, null, null)
}

enum class ArticleFrameStyle(val label: String) {
    NONE("No Frame"),
    CLASSIC_HAIRLINE("Hairline"),
    DOUBLE_PRINT("Double Print"),
    CORNER_BRACKETS("HUD Brackets"),
    GLOW_BORDER("Luminous Glow")
}

enum class ArticleBlockType(val label: String) {
    PARAGRAPH("Paragraph"),
    HEADING("Heading"),
    QUOTE("Pull Quote"),
    INLINE_IMAGE("Image"),
    VIDEO("Video"),
    CALLOUT("Callout"),
    DIVIDER("Divider")
}

enum class MediaFrameStyle(val label: String) {
    CLEAN("Clean"),
    EDITORIAL_BORDER("Framed"),
    POLAROID("Print Card"),
    CINEMA_GLOW("Cinema")
}

data class ArticleBlock(
    val id: String = "",
    val type: ArticleBlockType = ArticleBlockType.PARAGRAPH,
    val text: String = "",
    val title: String = "",
    val mediaUrl: String = "",
    val caption: String = "",
    val mediaFrame: MediaFrameStyle = MediaFrameStyle.CLEAN,
    val secondaryText: String = "",
    val secondaryTitle: String = ""
)

enum class ReaderThemeMode(
    val id: String,
    val label: String,
    val shortLabel: String,
    val bgHex: Long,
    val textHex: Long,
    val mutedHex: Long,
    val borderHex: Long,
    val cardHex: Long,
    val defaultAccentHex: Long,
    val isDark: Boolean
) {
    EINK_BW(
        id = "eink",
        label = "E-Ink B&W",
        shortLabel = "E-Ink",
        bgHex = 0xFFF5F5F3,
        textHex = 0xFF111111,
        mutedHex = 0xFF525252,
        borderHex = 0xFFD6D6D2,
        cardHex = 0xFFEAEAE6,
        defaultAccentHex = 0xFF111111,
        isDark = false
    ),
    EDITORIAL_COLOR(
        id = "color",
        label = "Editorial Color",
        shortLabel = "Color",
        bgHex = 0xFFFFFFFF,
        textHex = 0xFF161616,
        mutedHex = 0xFF5F5B54,
        borderHex = 0xFFE5E2DC,
        cardHex = 0xFFF6F4EF,
        defaultAccentHex = 0xFFB83A2D,
        isDark = false
    ),
    WARM_SEPIA(
        id = "sepia",
        label = "Warm Sepia",
        shortLabel = "Sepia",
        bgHex = 0xFFF3E9D2,
        textHex = 0xFF3A2E21,
        mutedHex = 0xFF6E5D4B,
        borderHex = 0xFFDFD1B4,
        cardHex = 0xFFE8DCBE,
        defaultAccentHex = 0xFF8C4A27,
        isDark = false
    ),
    SAGE_PAPER(
        id = "sage",
        label = "Sage E-Paper",
        shortLabel = "Sage",
        bgHex = 0xFFE8EFE8,
        textHex = 0xFF18241B,
        mutedHex = 0xFF4B6050,
        borderHex = 0xFFCAD8CC,
        cardHex = 0xFFDCE6DD,
        defaultAccentHex = 0xFF1E5B3E,
        isDark = false
    ),
    COBALT_DUSK(
        id = "cobalt",
        label = "Cobalt Dusk",
        shortLabel = "Cobalt",
        bgHex = 0xFF0E1624,
        textHex = 0xFFE5ECF6,
        mutedHex = 0xFF8EA1BD,
        borderHex = 0xFF21314A,
        cardHex = 0xFF162235,
        defaultAccentHex = 0xFF60A5FA,
        isDark = true
    ),
    CYBER_AMBER(
        id = "amber",
        label = "Phosphor Amber",
        shortLabel = "Amber",
        bgHex = 0xFF090806,
        textHex = 0xFFFBBF24,
        mutedHex = 0xFFB48327,
        borderHex = 0xFF2B2212,
        cardHex = 0xFF14110B,
        defaultAccentHex = 0xFFF59E0B,
        isDark = true
    ),
    AMOLED_OBSIDIAN(
        id = "amoled",
        label = "AMOLED Black",
        shortLabel = "AMOLED",
        bgHex = 0xFF000000,
        textHex = 0xFFE4E4E7,
        mutedHex = 0xFF8E8E98,
        borderHex = 0xFF242429,
        cardHex = 0xFF111114,
        defaultAccentHex = 0xFFFFFFFF,
        isDark = true
    );

    val bgColor: Color get() = Color(bgHex)
    val textColor: Color get() = Color(textHex)
    val mutedColor: Color get() = Color(mutedHex)
    val borderColor: Color get() = Color(borderHex)
    val cardColor: Color get() = Color(cardHex)
    val defaultAccentColor: Color get() = Color(defaultAccentHex)
}

enum class PageTurnEffect(val label: String, val shortLabel: String) {
    CURL_3D("3D Page Curl", "3D Curl"),
    BOOK_FLIP("3D Spine Flip", "Spine Flip"),
    EINK_FLASH("E-Ink Refresh", "E-Ink"),
    SCROLL("Continuous Scroll", "Scroll")
}

enum class ReaderLayoutMode(val label: String) {
    SMART_AUTO("Smart Auto"),
    SINGLE_COLUMN("1-Col Focus"),
    MAGAZINE_SPREAD("2-Col Spread")
}

enum class ReaderFontChoice(val label: String) {
    SERIF("Editorial Serif"),
    SANS("Clean Sans"),
    MONO("Mono Press")
}

enum class ReaderLeading(val label: String, val multiplier: Float) {
    COMPACT("Compact", 1.48f),
    COMFORT("Comfort", 1.72f),
    AIRY("Airy", 1.98f)
}

enum class HighlightColor(val hex: String, val label: String) {
    AMBER("#F59E0B", "Amber"),
    MINT("#10B981", "Mint"),
    ROSE("#EC4899", "Rose"),
    COBALT("#3B82F6", "Cobalt")
}

enum class BilingualLanguage(val code: String, val label: String) {
    EN("en", "English"),
    HI("hi", "Hindi")
}

data class TextHighlightSpan(
    val id: String = "",
    val articleId: String = "",
    val blockIndex: Int = -1,
    val text: String = "",
    val colorHex: String = HighlightColor.AMBER.hex,
    val note: String = "",
    val tags: List<String> = emptyList()
)

data class ReaderBookmark(
    val id: String = "",
    val articleId: String = "",
    val articleIndex: Int = 0,
    val blockIndex: Int = -1,
    val passageText: String = "",
    val label: String = "",
    val note: String = "",
    val tags: List<String> = emptyList(),
    val progress: Float = 0f,
    val pageIndex: Int = -1,
    val pageCount: Int = 0,
    val createdAt: Long = 0L
)

internal fun ReaderBookmark.normalized(): ReaderBookmark =
    copy(label = label.orEmpty(), note = note.orEmpty(), tags = tags.orEmpty())

internal fun ReaderBookmark.matchesSameLocation(other: ReaderBookmark): Boolean {
    if (articleId != other.articleId) return false
    return when {
        passageText.isNotBlank() || other.passageText.isNotBlank() ->
            passageText.isNotBlank() &&
                other.passageText.isNotBlank() &&
                blockIndex == other.blockIndex &&
                passageText.equals(other.passageText, ignoreCase = true)
        pageIndex >= 0 || other.pageIndex >= 0 ->
            pageIndex >= 0 && pageIndex == other.pageIndex
        else -> kotlin.math.abs(progress - other.progress) < 0.01f
    }
}

data class Article(
    val id: String,
    val category: String,
    val title: String,
    val deck: String,
    val author: String,
    val date: String,
    val imagePath: String = "",
    val caption: String = "",
    val pullQuote: String = "",
    val body: String = "",
    val backgroundStyle: ArticleBackgroundStyle = ArticleBackgroundStyle.DEFAULT,
    val customBackgroundHex: String = "#12131A",
    val backgroundImagePath: String = "",
    val bgScrimAlpha: Float = 0.78f,
    val frameStyle: ArticleFrameStyle = ArticleFrameStyle.NONE,
    val accentHex: String = "",
    val fontChoice: ReaderFontChoice? = null,
    val dropCapEnabled: Boolean? = null,
    val secondaryLangLabel: String = "",
    val secondaryTitle: String = "",
    val secondaryBody: String = "",
    val magicThesis: String = "",
    val magicTakeaways: List<String> = emptyList(),
    val blocks: List<ArticleBlock> = emptyList()
) {
    fun hasBilingualContent(): Boolean =
        secondaryTitle.isNotBlank() ||
            secondaryBody.isNotBlank() ||
            blocks.any { it.secondaryText.isNotBlank() || it.secondaryTitle.isNotBlank() }
}

data class Issue(
    val id: String,
    val number: String,
    val type: IssueType,
    val title: String,
    val subtitle: String,
    val date: String,
    val coverStyle: CoverStyle = CoverStyle.SWISS,
    val accentHex: String = "#B83A2D",
    val coverImagePath: String = "",
    val coverSvg: String = "",
    val featuredQuote: String = "",
    val featuredQuoteAuthor: String = "",
    val pdfFilePath: String = "",
    val pdfFileName: String = "",
    val pdfPageCount: Int = 0,
    val articles: List<Article> = emptyList(),
    val lastReadArticleIndex: Int = 0,
    val lastReadProgress: Float = 0f,
    val highlightedBlocks: Map<String, List<Int>> = emptyMap(),
    val blockHighlightColors: Map<String, Map<Int, String>> = emptyMap(),
    val textHighlights: Map<String, List<TextHighlightSpan>> = emptyMap(),
    val bookmarks: List<ReaderBookmark> = emptyList()
)

data class ReaderPreferences(
    val theme: ReaderThemeMode = ReaderThemeMode.EINK_BW,
    val pageEffect: PageTurnEffect = PageTurnEffect.CURL_3D,
    val layoutMode: ReaderLayoutMode = ReaderLayoutMode.SMART_AUTO,
    val fontChoice: ReaderFontChoice = ReaderFontChoice.SERIF,
    val fontSizeSp: Int = 18,
    val leading: ReaderLeading = ReaderLeading.COMFORT,
    val dropCapEnabled: Boolean = true,
    val justifiedText: Boolean = false,
    val bilingualEnabled: Boolean = false,
    val bilingualLanguage: BilingualLanguage = BilingualLanguage.HI,
    val activeHighlightColor: HighlightColor = HighlightColor.AMBER,
    val newsstandViewStyle: NewsstandViewStyle = NewsstandViewStyle.STORE_3D,
    val newsstandSortOrder: NewsstandSortOrder = NewsstandSortOrder.NEWEST
)

enum class NewsstandViewStyle(val label: String) {
    STORE_3D("3D"),
    SINGLE_COVER("Single"),
    GRID("Grid"),
    LIST("List")
}

enum class NewsstandSortOrder(val label: String) {
    NEWEST("Newest"),
    ISSUE_ASC("Issue #"),
    TITLE_AZ("A–Z")
}

enum class NewsstandFilter(val label: String) {
    ALL("All"),
    DIGITAL("Digital"),
    PDF("PDF")
}
