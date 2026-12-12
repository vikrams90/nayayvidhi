package com.foliopress.magazine.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.ReaderBookmark

private data class BookmarkLibraryEntry(
    val issue: Issue,
    val bookmark: ReaderBookmark
)

@Composable
fun BookmarkLibraryDialog(
    issues: List<Issue>,
    onOpenBookmark: (String, ReaderBookmark) -> Unit,
    onDismiss: () -> Unit
) {
    val entries = remember(issues) {
        issues.flatMap { issue ->
            issue.bookmarks.map { BookmarkLibraryEntry(issue, it) }
        }.sortedByDescending { it.bookmark.createdAt }
    }
    val issueOptions = remember(entries) { entries.map { it.issue }.distinctBy { it.id } }
    val tagOptions = remember(entries) {
        entries.flatMap { it.bookmark.tags }.distinct().sortedBy { it.lowercase() }
    }
    var query by remember { mutableStateOf("") }
    var selectedIssueId by remember { mutableStateOf<String?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var issueMenuExpanded by remember { mutableStateOf(false) }
    var tagMenuExpanded by remember { mutableStateOf(false) }

    val normalizedQuery = query.trim().lowercase()
    val filteredEntries = remember(entries, normalizedQuery, selectedIssueId, selectedTag) {
        entries.filter { entry ->
            val bookmark = entry.bookmark
            val article = entry.issue.articles.firstOrNull { it.id == bookmark.articleId }
            val matchesIssue = selectedIssueId == null || entry.issue.id == selectedIssueId
            val matchesTag = selectedTag == null || bookmark.tags.any { it.equals(selectedTag, true) }
            val matchesQuery = normalizedQuery.isBlank() ||
                listOf(
                    entry.issue.title,
                    entry.issue.number,
                    article?.title.orEmpty(),
                    bookmark.label,
                    bookmark.note,
                    bookmark.passageText,
                    bookmark.tags.joinToString(" ")
                ).any { it.lowercase().contains(normalizedQuery) }
            matchesIssue && matchesTag && matchesQuery
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF101219),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "SAVED BOOKMARKS",
                            color = Color(0xFFF5F3EE),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${filteredEntries.size} of ${entries.size}",
                            color = Color(0xFF8C92A3),
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close bookmarks",
                            tint = Color(0xFFF5F3EE)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A1D28))
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                ) {
                    if (query.isBlank()) {
                        Text("Search titles, passages, notes, or tags", color = Color(0xFF8C92A3), fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color(0xFFF5F3EE), fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        TextButton(onClick = { issueMenuExpanded = true }) {
                            Text(
                                selectedIssueId?.let { id ->
                                    issueOptions.firstOrNull { it.id == id }?.let { "Issue ${it.number}" }
                                } ?: "All issues",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = issueMenuExpanded,
                            onDismissRequest = { issueMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All issues") },
                                onClick = {
                                    selectedIssueId = null
                                    issueMenuExpanded = false
                                }
                            )
                            issueOptions.forEach { issue ->
                                DropdownMenuItem(
                                    text = { Text("${issue.number} • ${issue.title}") },
                                    onClick = {
                                        selectedIssueId = issue.id
                                        issueMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Box {
                        TextButton(onClick = { tagMenuExpanded = true }) {
                            Text(selectedTag ?: "All tags", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(
                            expanded = tagMenuExpanded,
                            onDismissRequest = { tagMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All tags") },
                                onClick = {
                                    selectedTag = null
                                    tagMenuExpanded = false
                                }
                            )
                            tagOptions.forEach { tag ->
                                DropdownMenuItem(
                                    text = { Text(tag) },
                                    onClick = {
                                        selectedTag = tag
                                        tagMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (filteredEntries.isEmpty()) {
                    Text(
                        text = if (entries.isEmpty()) {
                            "Bookmarks you save while reading will appear here."
                        } else {
                            "No bookmarks match these filters."
                        },
                        color = Color(0xFF8C92A3),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 22.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredEntries, key = { "${it.issue.id}:${it.bookmark.id}" }) { entry ->
                            val bookmark = entry.bookmark
                            val article = entry.issue.articles.firstOrNull { it.id == bookmark.articleId }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1A1D28))
                                    .clickable {
                                        onOpenBookmark(entry.issue.id, bookmark)
                                        onDismiss()
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = bookmark.label.ifBlank {
                                        article?.title ?: "Saved reading position"
                                    },
                                    color = Color(0xFFF5F3EE),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.issue.number} • ${entry.issue.title} • ${article?.title ?: "Article"}",
                                    color = Color(0xFF8C92A3),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = bookmark.passageText.ifBlank {
                                        "Reading position • ${(bookmark.progress * 100).toInt()}%"
                                    },
                                    color = Color(0xFFE0DED8),
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (bookmark.note.isNotBlank()) {
                                    Text(
                                        text = bookmark.note,
                                        color = Color(0xFF8C92A3),
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (bookmark.tags.isNotEmpty()) {
                                    Text(
                                        text = bookmark.tags.joinToString("  •  "),
                                        color = Color(0xFFF59E0B),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.size(2.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Done")
                }
            }
        }
    }
}
