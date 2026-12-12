package com.foliopress.magazine.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.NewsstandSortOrder
import com.foliopress.magazine.model.NewsstandViewStyle
import com.foliopress.magazine.model.ReaderBookmark
import com.foliopress.magazine.ui.components.MagazineCoverView
import com.foliopress.magazine.ui.theme.FolioColors
import com.foliopress.magazine.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private val GalleryBg = Color(0xFF0A0B0F)
private val GallerySurface = Color(0xFF13151D)
private val GalleryElevated = Color(0xFF1A1D28)
private val GalleryBorder = Color(0xFF242836)
private val GalleryText = Color(0xFFF5F3EE)
private val GalleryMuted = Color(0xFF8C92A3)

@Composable
fun NewsstandScreen(
    issues: List<Issue>,
    isSyncing: Boolean,
    backendOnline: Boolean,
    searchQuery: String,
    viewStyle: NewsstandViewStyle,
    sortOrder: NewsstandSortOrder,
    onSearchChange: (String) -> Unit,
    onRefreshSync: () -> Unit,
    onViewStyleChange: (NewsstandViewStyle) -> Unit,
    onSortOrderChange: (NewsstandSortOrder) -> Unit,
    onOpenMagazine: (String) -> Unit,
    onOpenBookmark: (String, ReaderBookmark) -> Unit
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var showBookmarkLibrary by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var selectedAuthor by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember { mutableStateOf<String?>(null) }

    val authorOptions = remember(issues) {
        metadataOptions(issues.flatMap { issue -> issue.articles.map { it.author } })
    }
    val categoryOptions = remember(issues) {
        metadataOptions(issues.flatMap { issue -> issue.articles.map { it.category } })
    }
    val dateOptions = remember(issues) {
        metadataOptions(issues.flatMap { issue ->
            listOf(issue.date) + issue.articles.map { it.date }
        }.mapNotNull(::dateFilterValue))
    }

    val visibleIssues = remember(
        issues, searchQuery, sortOrder, selectedAuthor, selectedCategory, selectedDate
    ) {
        val q = searchQuery.trim().lowercase()
        val searchedIssues = if (q.isEmpty()) issues else issues.filter { issue ->
            issue.title.lowercase().contains(q) ||
                issue.number.lowercase().contains(q) ||
                issue.articles.any { it.title.lowercase().contains(q) }
        }
        val filtered = searchedIssues.filter { issue ->
            val matchingArticles = issue.articles.filter { article ->
                (selectedAuthor == null ||
                    article.author.trim().equals(selectedAuthor, ignoreCase = true)) &&
                    (selectedCategory == null ||
                        article.category.trim().equals(selectedCategory, ignoreCase = true))
            }
            val articleFiltersMatch =
                (selectedAuthor == null && selectedCategory == null) || matchingArticles.isNotEmpty()
            val dateMatches = selectedDate == null ||
                dateFilterValue(issue.date).equals(selectedDate, ignoreCase = true) ||
                matchingArticles.any {
                    dateFilterValue(it.date).equals(selectedDate, ignoreCase = true)
                }
            articleFiltersMatch && dateMatches
        }
        when (sortOrder) {
            NewsstandSortOrder.NEWEST -> filtered.sortedWith { a, b ->
                val na = a.number.toIntOrNull()
                val nb = b.number.toIntOrNull()
                when {
                    na != null && nb != null -> nb.compareTo(na)
                    else -> b.number.compareTo(a.number)
                }
            }
            NewsstandSortOrder.ISSUE_ASC -> filtered.sortedWith { a, b ->
                val na = a.number.toIntOrNull()
                val nb = b.number.toIntOrNull()
                when {
                    na != null && nb != null -> na.compareTo(nb)
                    else -> a.number.compareTo(b.number)
                }
            }
            NewsstandSortOrder.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
        }
    }
    val continueIssue = remember(issues) { selectLatestUnfinishedIssue(issues) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GalleryBg)
    ) {
        val heroAccent = visibleIssues.firstOrNull()?.let { parseHexColor(it.accentHex) } ?: FolioColors.Accent
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(heroAccent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(420f, 180f),
                        radius = 860f
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Obsidian Masthead — ONLINE/OFFLINE + Refresh + Search
            Surface(
                color = GalleryBg.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "FOLIO // PRESS",
                                color = GalleryText,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onRefreshSync)
                                    .padding(vertical = 2.dp)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(9.dp),
                                        strokeWidth = 1.5.dp,
                                        color = FolioColors.Accent
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (backendOnline) Color(0xFF34D399) else Color(0xFFF59E0B))
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isSyncing -> "AUTO-SYNCING..."
                                        backendOnline -> "AUTO-SYNC ON"
                                        else -> "OFFLINE"
                                    },
                                    color = when {
                                        isSyncing -> FolioColors.Accent
                                        backendOnline -> Color(0xFF34D399)
                                        else -> GalleryMuted
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.4.sp
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            IconButton(
                                onClick = { showBookmarkLibrary = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (showBookmarkLibrary) GalleryElevated else GallerySurface)
                                    .border(
                                        0.75.dp,
                                        if (showBookmarkLibrary) GalleryText.copy(alpha = 0.4f) else GalleryBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .semantics {
                                        contentDescription = "Open saved bookmarks"
                                        role = Role.Button
                                    }
                            ) {
                                Canvas(modifier = Modifier.size(19.dp)) {
                                    val bookmarkShape = Path().apply {
                                        moveTo(size.width * 0.25f, size.height * 0.12f)
                                        lineTo(size.width * 0.75f, size.height * 0.12f)
                                        lineTo(size.width * 0.75f, size.height * 0.9f)
                                        lineTo(size.width * 0.5f, size.height * 0.68f)
                                        lineTo(size.width * 0.25f, size.height * 0.9f)
                                        close()
                                    }
                                    if (showBookmarkLibrary) {
                                        drawPath(bookmarkShape, GalleryText)
                                    } else {
                                        drawPath(bookmarkShape, GalleryText, style = Stroke(width = 1.8f))
                                    }
                                }
                            }

                            IconButton(
                                onClick = { showSearchBar = !showSearchBar },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (showSearchBar) GalleryElevated else GallerySurface)
                                    .border(
                                        0.75.dp,
                                        if (showSearchBar) GalleryText.copy(alpha = 0.4f) else GalleryBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                            ) {
                                Icon(
                                    imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = GalleryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSearchBar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GallerySurface)
                                .border(0.75.dp, GalleryBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = GalleryMuted,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search magazine titles...",
                                        color = GalleryMuted.copy(alpha = 0.7f),
                                        fontSize = 13.5.sp
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchChange,
                                    singleLine = true,
                                    cursorBrush = SolidColor(FolioColors.Accent),
                                    textStyle = TextStyle(color = GalleryText, fontSize = 13.5.sp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear",
                                        tint = GalleryMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Sort Menu & 4-Mode View Switcher Control Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(GallerySurface)
                                    .border(0.75.dp, GalleryBorder, RoundedCornerShape(9.dp))
                                    .clickable { sortMenuExpanded = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Sort: ${sortOrder.label} ▾",
                                    color = GalleryText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                                containerColor = GallerySurface
                            ) {
                                NewsstandSortOrder.entries.forEach { order ->
                                    val selected = order == sortOrder
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (selected) "✓  ${order.label}" else "    ${order.label}",
                                                color = if (selected) GalleryText else GalleryMuted,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            sortMenuExpanded = false
                                            onSortOrderChange(order)
                                        }
                                    )
                                }
                            }
                        }

                        // View Style Switcher: 3D / Single / Grid / List
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(GallerySurface)
                                .border(0.75.dp, GalleryBorder, RoundedCornerShape(10.dp))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            NewsstandViewStyle.entries.forEach { style ->
                                val active = style == viewStyle
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) GalleryText else Color.Transparent)
                                        .clickable { onViewStyleChange(style) }
                                        .padding(horizontal = 7.dp, vertical = 5.dp)
                                ) {
                                    ViewStyleMiniGlyph(
                                        style = style,
                                        tint = if (active) GalleryBg else GalleryMuted
                                    )
                                    Text(
                                        text = style.label,
                                        color = if (active) GalleryBg else GalleryMuted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NewsstandFilterMenu(
                            label = "Author",
                            selectedValue = selectedAuthor,
                            options = authorOptions,
                            allLabel = "All authors",
                            onSelected = { selectedAuthor = it }
                        )
                        NewsstandFilterMenu(
                            label = "Category",
                            selectedValue = selectedCategory,
                            options = categoryOptions,
                            allLabel = "All categories",
                            onSelected = { selectedCategory = it }
                        )
                        NewsstandFilterMenu(
                            label = "Date",
                            selectedValue = selectedDate,
                            options = dateOptions,
                            allLabel = "All dates",
                            onSelected = { selectedDate = it }
                        )
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = GalleryBorder)
                }
            }

            ContinueReadingCard(
                issue = continueIssue,
                onOpenMagazine = { issue -> onOpenMagazine(issue.id) }
            )

            // Single Non-Duplicated Magazine Library in Active View Mode
            if (visibleIssues.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(GallerySurface)
                            .border(0.75.dp, GalleryBorder, RoundedCornerShape(20.dp))
                            .padding(24.dp)
                    ) {
                        Text(
                            text = when {
                                !backendOnline -> "OFFLINE • NO DOWNLOADED MAGAZINES"
                                searchQuery.isNotBlank() ||
                                    selectedAuthor != null ||
                                    selectedCategory != null ||
                                    selectedDate != null -> "NO MATCHES FOUND"
                                else -> "NO EDITIONS AVAILABLE"
                            },
                            color = FolioColors.Accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = when {
                                !backendOnline -> "Waiting for Wi-Fi or mobile data — editions sync automatically in the background."
                                searchQuery.isNotBlank() &&
                                    (selectedAuthor != null || selectedCategory != null || selectedDate != null) ->
                                    "No magazines match \"$searchQuery\" and the selected filters."
                                searchQuery.isNotBlank() -> "No magazines match \"$searchQuery\"."
                                selectedAuthor != null || selectedCategory != null || selectedDate != null ->
                                    "No magazines match the selected filters."
                                else -> "Publish an edition from Web Studio — it will appear here automatically."
                            },
                            color = GalleryMuted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 14.5.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )
                        if (!backendOnline && searchQuery.isBlank()) {
                            Button(
                                onClick = onRefreshSync,
                                colors = ButtonDefaults.buttonColors(containerColor = GalleryText, contentColor = GalleryBg),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Check Now", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (viewStyle) {
                        NewsstandViewStyle.STORE_3D -> {
                            Storefront3DMagazineBrowser(
                                issues = visibleIssues,
                                onOpenMagazine = onOpenMagazine
                            )
                        }
                        NewsstandViewStyle.SINGLE_COVER -> {
                            SingleFullCoverShowcase(
                                issues = visibleIssues,
                                onOpenMagazine = onOpenMagazine
                            )
                        }
                        NewsstandViewStyle.GRID -> {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val columns = when {
                                    maxWidth >= 960.dp -> 4
                                    maxWidth >= 600.dp -> 3
                                    else -> 2
                                }
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(columns),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 36.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(24.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(visibleIssues, key = { it.id }) { issue ->
                                        MagazineCoverHeadlineItem(
                                            issue = issue,
                                            onOpenMagazine = { onOpenMagazine(issue.id) }
                                        )
                                    }
                                }
                            }
                        }
                        NewsstandViewStyle.LIST -> {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(visibleIssues, key = { it.id }) { issue ->
                                    MagazineListRowItem(
                                        issue = issue,
                                        onOpenMagazine = { onOpenMagazine(issue.id) }
                                    )
                                }
                            }
                        }
                    }

                    if (showBookmarkLibrary) {
                        BookmarkLibraryDialog(
                            issues = issues,
                            onOpenBookmark = onOpenBookmark,
                            onDismiss = { showBookmarkLibrary = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsstandFilterMenu(
    label: String,
    selectedValue: String?,
    options: List<String>,
    allLabel: String,
    onSelected: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (selectedValue == null) GallerySurface else GalleryElevated)
                .border(0.75.dp, if (selectedValue == null) GalleryBorder else FolioColors.Accent, RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .semantics {
                    contentDescription = "$label filter, ${selectedValue ?: allLabel}"
                    role = Role.Button
                }
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label: ${selectedValue ?: "All"} ▾",
                color = if (selectedValue == null) GalleryText else FolioColors.Accent,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = GallerySurface
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (selectedValue == null) "✓  $allLabel" else allLabel,
                        color = if (selectedValue == null) GalleryText else GalleryMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                },
                onClick = {
                    expanded = false
                    onSelected(null)
                }
            )
            options.forEach { option ->
                val selected = option.equals(selectedValue, ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (selected) "✓  $option" else option,
                            color = if (selected) GalleryText else GalleryMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

internal fun selectLatestUnfinishedIssue(issues: List<Issue>): Issue? =
    issues.asSequence()
        .filter { issue ->
            val lastArticleIndex = issue.articles.lastIndex
            if (lastArticleIndex < 0) return@filter false

            val started = issue.lastReadArticleIndex > 0 || issue.lastReadProgress > 0f
            val currentArticleIndex = issue.lastReadArticleIndex.coerceIn(0, lastArticleIndex)
            val finished = currentArticleIndex == lastArticleIndex && issue.lastReadProgress >= 0.95f
            started && !finished
        }
        .maxWithOrNull(Comparator { first, second ->
            val firstNumber = first.number.toIntOrNull()
            val secondNumber = second.number.toIntOrNull()
            if (firstNumber != null && secondNumber != null) {
                firstNumber.compareTo(secondNumber)
            } else {
                first.number.compareTo(second.number, ignoreCase = true)
            }
        })

@Composable
private fun ContinueReadingCard(
    issue: Issue?,
    onOpenMagazine: (Issue) -> Unit
) {
    val accent = issue?.let { parseHexColor(it.accentHex) } ?: FolioColors.Accent
    val articleIndex = issue?.let {
        it.lastReadArticleIndex.coerceIn(0, (it.articles.size - 1).coerceAtLeast(0))
    } ?: 0
    val progress = issue?.let {
        when {
            it.lastReadProgress > 0f -> it.lastReadProgress.coerceIn(0f, 1f)
            it.articles.size > 1 -> articleIndex.toFloat() / it.articles.size
            else -> 0f
        }
    } ?: 0f
    val articleLabel = issue?.articles?.getOrNull(articleIndex)?.title
    val accessibilityLabel = if (issue == null) {
        "Continue reading. No saved reading progress yet."
    } else {
        "Continue reading ${issue.title}" +
            (articleLabel?.let { ", at $it" } ?: "") +
            ", ${progress.times(100).toInt()} percent"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(GallerySurface)
            .border(1.dp, accent.copy(alpha = if (issue == null) 0.35f else 0.8f), RoundedCornerShape(14.dp))
            .then(
                if (issue != null) {
                    Modifier
                        .clickable { onOpenMagazine(issue) }
                        .semantics {
                            contentDescription = accessibilityLabel
                            role = Role.Button
                        }
                } else {
                    Modifier.semantics { contentDescription = accessibilityLabel }
                }
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▶",
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CONTINUE READING",
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = issue?.title ?: "No saved reading progress yet",
                color = GalleryText,
                fontFamily = FontFamily.Serif,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    issue == null -> "Open an issue and your place will be saved here."
                    articleLabel != null -> "Issue ${issue.number} • $articleLabel"
                    else -> "Issue ${issue?.number.orEmpty()} • Saved reading position"
                },
                color = GalleryMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (issue != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(GalleryBg)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceAtLeast(0.04f))
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accent)
                        )
                    }
                }
            }
        }
        if (issue != null) {
            Text(
                text = "OPEN",
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private val dateYearPattern = Regex("""\b(?:19|20)\d{2}\b""")

private fun dateFilterValue(date: String): String? {
    val value = date.trim()
    if (value.isEmpty()) return null
    return dateYearPattern.find(value)?.value ?: value
}

private fun metadataOptions(values: List<String>): List<String> =
    values.asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }
        .toList()

@Composable
private fun ViewStyleMiniGlyph(
    style: NewsstandViewStyle,
    tint: Color
) {
    Canvas(modifier = Modifier.size(11.dp)) {
        val w = size.width
        val h = size.height
        when (style) {
            NewsstandViewStyle.STORE_3D -> {
                val cube = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(w * 0.94f, h * 0.24f)
                    lineTo(w * 0.94f, h * 0.76f)
                    lineTo(w * 0.5f, h)
                    lineTo(w * 0.06f, h * 0.76f)
                    lineTo(w * 0.06f, h * 0.24f)
                    close()
                }
                drawPath(cube, color = tint, style = Stroke(width = 1.4f))
                drawLine(tint, Offset(w * 0.5f, h * 0.48f), Offset(w * 0.5f, h), strokeWidth = 1.2f)
                drawLine(tint, Offset(w * 0.06f, h * 0.24f), Offset(w * 0.5f, h * 0.48f), strokeWidth = 1.2f)
                drawLine(tint, Offset(w * 0.94f, h * 0.24f), Offset(w * 0.5f, h * 0.48f), strokeWidth = 1.2f)
            }
            NewsstandViewStyle.SINGLE_COVER -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, 0f),
                    size = Size(w * 0.64f, h),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = Stroke(width = 1.5f)
                )
            }
            NewsstandViewStyle.GRID -> {
                val cell = w * 0.40f
                drawRoundRect(color = tint, topLeft = Offset(0f, 0f), size = Size(cell, cell), cornerRadius = CornerRadius(1.5f, 1.5f))
                drawRoundRect(color = tint, topLeft = Offset(w * 0.56f, 0f), size = Size(cell, cell), cornerRadius = CornerRadius(1.5f, 1.5f))
                drawRoundRect(color = tint, topLeft = Offset(0f, h * 0.56f), size = Size(cell, cell), cornerRadius = CornerRadius(1.5f, 1.5f))
                drawRoundRect(color = tint, topLeft = Offset(w * 0.56f, h * 0.56f), size = Size(cell, cell), cornerRadius = CornerRadius(1.5f, 1.5f))
            }
            NewsstandViewStyle.LIST -> {
                drawRoundRect(color = tint, topLeft = Offset(0f, h * 0.1f), size = Size(w, h * 0.18f), cornerRadius = CornerRadius(1f, 1f))
                drawRoundRect(color = tint, topLeft = Offset(0f, h * 0.44f), size = Size(w, h * 0.18f), cornerRadius = CornerRadius(1f, 1f))
                drawRoundRect(color = tint, topLeft = Offset(0f, h * 0.78f), size = Size(w, h * 0.18f), cornerRadius = CornerRadius(1f, 1f))
            }
        }
    }
}

/**
 * Clean Architectural 3D Storefront View:
 * Max-screen 3D Coverflow magazine volumes resting on a perspective obsidian-walnut & brass shelf,
 * with visible stacked paper page edges and smooth depth foreshortening (zero lights/label clutter).
 */
@Composable
private fun Storefront3DMagazineBrowser(
    issues: List<Issue>,
    onOpenMagazine: (String) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { issues.size })
    val scope = rememberCoroutineScope()
    val currentIssue = issues.getOrNull(pagerState.currentPage) ?: issues.first()
    val activeAccent = parseHexColor(currentIssue.accentHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF07080C), Color(0xFF0C0E15), Color(0xFF06070A))
                )
            )
    ) {
        // Subtle ambient gallery wall depth & accent halo behind center volume
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(activeAccent.copy(alpha = 0.22f), Color.Transparent),
                        radius = 740f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(top = 6.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val maxCoverW = minOf(maxWidth * 0.78f, (maxHeight - 44.dp) * (3f / 4.15f))
                    .coerceAtLeast(180.dp)
                val maxCoverH = maxCoverW * (4.15f / 3f)
                val padH = ((maxWidth - maxCoverW) / 2f).coerceAtLeast(24.dp)

                // Perspective Walnut + Champagne Brass Display Shelf beneath the covers
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(78.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val topInset = w * 0.06f
                    val shelfTopY = h * 0.14f
                    val lipTopY = h * 0.56f
                    val lipBotY = h * 0.65f

                    val topPlane = Path().apply {
                        moveTo(topInset, shelfTopY)
                        lineTo(w - topInset, shelfTopY)
                        lineTo(w, lipTopY)
                        lineTo(0f, lipTopY)
                        close()
                    }
                    drawPath(
                        path = topPlane,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF13151E), Color(0xFF211E26), Color(0xFF29221F)),
                            startY = shelfTopY,
                            endY = lipTopY
                        )
                    )

                    // Contact shadow beneath centered magazine volume
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.35f),
                            radius = w * 0.28f
                        ),
                        topLeft = Offset(w * 0.22f, shelfTopY + 2f),
                        size = Size(w * 0.56f, (lipTopY - shelfTopY) * 0.78f)
                    )

                    // Subtle accent glow on the shelf surface
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(activeAccent.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(w * 0.5f, lipTopY - 4f),
                            radius = w * 0.36f
                        ),
                        topLeft = Offset(w * 0.14f, shelfTopY),
                        size = Size(w * 0.72f, lipTopY - shelfTopY)
                    )

                    // Brushed Brass Front Trim Lip
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color(0xFF4F4336),
                            0.35f to Color(0xFFAD8F64),
                            0.50f to Color(0xFFE0C59A),
                            0.65f to Color(0xFFAD8F64),
                            1.0f to Color(0xFF4F4336)
                        ),
                        topLeft = Offset(0f, lipTopY),
                        size = Size(w, lipBotY - lipTopY)
                    )

                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent),
                            startY = lipBotY,
                            endY = h
                        ),
                        topLeft = Offset(0f, lipBotY),
                        size = Size(w, h - lipBotY)
                    )
                }

                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = padH),
                    pageSpacing = (-28).dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 32.dp)
                ) { idx ->
                    val issue = issues[idx]
                    val signedOffset = (pagerState.currentPage - idx) + pagerState.currentPageOffsetFraction
                    val absOffset = signedOffset.absoluteValue.coerceIn(0f, 1.4f)
                    val isCentered = absOffset < 0.25f

                    val scale = (1.0f - absOffset * 0.22f).coerceIn(0.60f, 1.0f)
                    val rotY = (signedOffset * -38f).coerceIn(-54f, 54f)
                    val shiftY = absOffset * 22f
                    val coverAlpha = (1f - absOffset * 0.32f).coerceIn(0.36f, 1f)
                    val pageThicknessDp = (absOffset.coerceIn(0f, 1f) * 9f).dp

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(10f - absOffset)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                rotationY = rotY
                                rotationX = 5f
                                translationY = shiftY
                                alpha = coverAlpha
                                cameraDistance = maxOf(8f, 9f * density)
                                transformOrigin = TransformOrigin(0.5f, 0.72f)
                            }
                            .clickable {
                                if (isCentered) {
                                    onOpenMagazine(issue.id)
                                } else {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .width(maxCoverW + pageThicknessDp)
                                .shadow(
                                    elevation = if (isCentered) 28.dp else 10.dp,
                                    shape = RoundedCornerShape(10.dp),
                                    ambientColor = if (isCentered) activeAccent else Color.Black,
                                    spotColor = if (isCentered) activeAccent else Color.Black
                                )
                        ) {
                            if (signedOffset < -0.06f) {
                                MagazinePaperEdgeStrip(width = pageThicknessDp, height = maxCoverH * 0.96f)
                            }

                            Box(modifier = Modifier.width(maxCoverW)) {
                                MagazineCoverView(
                                    issue = issue,
                                    compact = false,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 14.dp, bottomEnd = 14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = if (isCentered) 0.10f else 0.04f),
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = absOffset * 0.24f)
                                                ),
                                                start = Offset(0f, 0f),
                                                end = Offset(580f, 760f)
                                            )
                                        )
                                )
                            }

                            if (signedOffset > 0.06f) {
                                MagazinePaperEdgeStrip(width = pageThicknessDp, height = maxCoverH * 0.96f)
                            }
                        }
                    }
                }
            }

            // Minimal Headline Plaque
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable { onOpenMagazine(currentIssue.id) }
            ) {
                Text(
                    text = currentIssue.title,
                    color = GalleryText,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    lineHeight = 25.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tactile Spine Quick-Jump Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                issues.forEachIndexed { i, item ->
                    val selected = i == pagerState.currentPage
                    val itemAccent = parseHexColor(item.accentHex)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(34.dp)
                            .height(if (selected) 38.dp else 30.dp)
                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(if (selected) GalleryElevated else GallerySurface)
                            .border(
                                width = if (selected) 1.2.dp else 0.75.dp,
                                color = if (selected) itemAccent else GalleryBorder,
                                shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
                            )
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(i) }
                            }
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(itemAccent)
                        )
                        Text(
                            text = item.number,
                            color = if (selected) GalleryText else GalleryMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 9.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MagazinePaperEdgeStrip(
    width: Dp,
    height: Dp
) {
    if (width <= 0.5.dp) return
    Canvas(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFFE7E1D3))
    ) {
        val lines = 5
        val step = size.width / lines
        for (i in 1 until lines) {
            drawLine(
                color = Color(0xFFB5AE9E),
                start = Offset(i * step, 0f),
                end = Offset(i * step, size.height),
                strokeWidth = 0.8f
            )
        }
    }
}

@Composable
private fun SingleFullCoverShowcase(
    issues: List<Issue>,
    onOpenMagazine: (String) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { issues.size })
    val activeAccent = issues.getOrNull(pagerState.currentPage)?.let { parseHexColor(it.accentHex) } ?: FolioColors.Accent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(activeAccent.copy(alpha = 0.22f), Color.Transparent),
                        radius = 700f
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val coverWidth = minOf(maxWidth - 28.dp, (maxHeight - 74.dp) * (3f / 4.15f))
                .coerceAtLeast(180.dp)

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 14.dp),
                pageSpacing = 14.dp,
                modifier = Modifier.fillMaxSize()
            ) { idx ->
                val issue = issues[idx]
                val offset = ((pagerState.currentPage - idx) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                val scale = 1f - (offset * 0.08f)
                val alphaVal = 1f - (offset * 0.35f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            alpha = alphaVal
                            rotationY = ((pagerState.currentPage - idx) + pagerState.currentPageOffsetFraction) * -8f
                            cameraDistance = 16f * density
                        }
                        .clickable { onOpenMagazine(issue.id) }
                ) {
                    MagazineCoverView(
                        issue = issue,
                        compact = false,
                        modifier = Modifier.width(coverWidth)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = issue.title,
                        color = GalleryText,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        lineHeight = 25.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GallerySurface)
                .border(0.75.dp, GalleryBorder, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            issues.forEachIndexed { i, _ ->
                val active = i == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (active) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) activeAccent else GalleryMuted.copy(alpha = 0.4f))
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${pagerState.currentPage + 1} / ${issues.size}",
                color = GalleryMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun MagazineCoverHeadlineItem(
    issue: Issue,
    onOpenMagazine: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenMagazine)
    ) {
        MagazineCoverView(
            issue = issue,
            compact = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = issue.title,
            color = GalleryText,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
            lineHeight = 20.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MagazineListRowItem(
    issue: Issue,
    onOpenMagazine: () -> Unit
) {
    val accent = parseHexColor(issue.accentHex)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GallerySurface)
            .border(0.75.dp, GalleryBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenMagazine)
            .padding(12.dp)
    ) {
        MagazineCoverView(
            issue = issue,
            compact = true,
            modifier = Modifier.width(72.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ISSUE ${issue.number}",
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = issue.title,
                color = GalleryText,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 17.5.sp,
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (issue.lastReadProgress > 0.05f) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(GalleryBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(issue.lastReadProgress.coerceIn(0.05f, 1f))
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                    )
                }
            }
        }
    }
}
