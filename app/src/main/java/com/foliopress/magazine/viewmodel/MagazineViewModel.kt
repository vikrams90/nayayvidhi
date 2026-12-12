package com.foliopress.magazine.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foliopress.magazine.data.MagazineRepository
import com.foliopress.magazine.model.BilingualLanguage
import com.foliopress.magazine.model.HighlightColor
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.NewsstandSortOrder
import com.foliopress.magazine.model.NewsstandViewStyle
import com.foliopress.magazine.model.PageTurnEffect
import com.foliopress.magazine.model.ReaderFontChoice
import com.foliopress.magazine.model.ReaderLayoutMode
import com.foliopress.magazine.model.ReaderLeading
import com.foliopress.magazine.model.ReaderPreferences
import com.foliopress.magazine.model.ReaderBookmark
import com.foliopress.magazine.model.matchesSameLocation
import com.foliopress.magazine.model.ReaderThemeMode
import com.foliopress.magazine.model.TextHighlightSpan
import com.foliopress.magazine.network.FolioApiClient
import com.foliopress.magazine.network.SyncSignalEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID

sealed interface AppScreen {
    data object Newsstand : AppScreen
    data class Reader(
        val issueId: String,
        val articleIndex: Int = 0,
        val initialBookmark: ReaderBookmark? = null
    ) : AppScreen
}

data class MagazineUiState(
    val issues: List<Issue> = emptyList(),
    val isSyncing: Boolean = false,
    val backendOnline: Boolean = false,
    val searchQuery: String = "",
    val screen: AppScreen = AppScreen.Newsstand,
    val readerPrefs: ReaderPreferences = ReaderPreferences(),
    val toastMessage: String? = null
)

class MagazineViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MagazineRepository(application.applicationContext)
    private val apiClient = FolioApiClient(application.applicationContext)
    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private val syncCoalescer = SyncSignalCoalescer()

    @Volatile
    private var sseRetrySignal = CompletableDeferred<Unit>()

    private val _uiState = MutableStateFlow(MagazineUiState())
    val uiState: StateFlow<MagazineUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val savedOffline = repo.loadSavedOfflineIssues()
            val loadedPrefs = repo.loadReaderPreferences()
            _uiState.update {
                it.copy(
                    issues = sortIssues(savedOffline),
                    readerPrefs = loadedPrefs
                )
            }
            refreshFromBackend(silent = true)
        }

        registerAutoNetworkSync()
        startSyncSignalListener()
    }

    private fun wakeSyncListener() {
        val current = sseRetrySignal
        if (!current.isCompleted) {
            current.complete(Unit)
        }
    }

    private fun registerAutoNetworkSync() {
        val cm = connectivityManager ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                wakeSyncListener()
                checkSignalAndSyncIfChanged(silent = true)
            }

            override fun onLost(network: Network) {
                viewModelScope.launch(Dispatchers.IO) {
                    val reachable = apiClient.checkHealth(timeoutMs = 700)
                    if (!reachable) {
                        val savedOffline = sortIssues(repo.loadSavedOfflineIssues())
                        _uiState.update {
                            it.copy(issues = savedOffline, backendOnline = false)
                        }
                    }
                }
            }
        }
        networkCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    /**
     * Event-driven SSE push listener: stays idle with zero polling until backend
     * emits a publish/delete signal, then triggers a single coalesced sync.
     */
    private fun startSyncSignalListener() {
        viewModelScope.launch(Dispatchers.IO) {
            var backoffMs = 2000L
            while (isActive) {
                var gotConnected = false
                apiClient.listenForSyncSignals(
                    shouldContinue = { isActive },
                    onConnected = { online ->
                        gotConnected = online
                        if (online) backoffMs = 2000L
                        _uiState.update { it.copy(backendOnline = online) }
                    },
                    onSignal = { signal ->
                        val announceTitle = if (signal.event == "sync") signal.title else ""
                        triggerCoalescedSync(
                            signalVersion = signal.version,
                            silent = true,
                            force = false,
                            newEditionTitle = announceTitle
                        )
                    }
                )

                if (!isActive) break
                val waiter = CompletableDeferred<Unit>()
                sseRetrySignal = waiter
                val waitDuration = if (gotConnected) 1500L else backoffMs
                backoffMs = (backoffMs * 2).coerceAtMost(30_000L)

                viewModelScope.launch {
                    delay(waitDuration)
                    if (!waiter.isCompleted) waiter.complete(Unit)
                }
                waiter.await()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        wakeSyncListener()
    }

    private fun sortIssues(list: List<Issue>): List<Issue> {
        return list.sortedWith { a, b ->
            val na = a.number.toIntOrNull()
            val nb = b.number.toIntOrNull()
            when {
                na != null && nb != null -> na.compareTo(nb)
                else -> a.number.compareTo(b.number)
            }
        }
    }

    // --- Event-Driven Coalesced Backend Sync & Offline Caching ---

    fun refreshFromBackend(silent: Boolean = false) {
        if (!silent) {
            wakeSyncListener()
            triggerCoalescedSync(signalVersion = null, silent = false, force = true)
        } else {
            checkSignalAndSyncIfChanged(silent = true)
        }
    }

    private fun checkSignalAndSyncIfChanged(silent: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val status = apiClient.fetchSyncStatus(autoDiscover = _uiState.value.issues.isEmpty())
            val completedVer = syncCoalescer.currentCompletedVersion()
            if (status != null) {
                _uiState.update { it.copy(backendOnline = true) }
                if (status.version > completedVer || _uiState.value.issues.isEmpty()) {
                    triggerCoalescedSync(
                        signalVersion = status.version,
                        silent = silent,
                        force = _uiState.value.issues.isEmpty()
                    )
                }
            } else if (_uiState.value.issues.isEmpty()) {
                triggerCoalescedSync(signalVersion = null, silent = silent, force = true)
            } else {
                val reachable = apiClient.checkHealth(timeoutMs = 700)
                if (!reachable) {
                    _uiState.update { it.copy(backendOnline = false) }
                }
            }
        }
    }

    private fun triggerCoalescedSync(
        signalVersion: Long?,
        silent: Boolean,
        force: Boolean,
        newEditionTitle: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            syncCoalescer.enqueue(signalVersion = signalVersion, force = force) { targetVersion ->
                performSingleSyncPass(
                    expectedVersion = targetVersion,
                    silent = silent,
                    newEditionTitle = newEditionTitle
                )
            }
        }
    }

    private suspend fun performSingleSyncPass(
        expectedVersion: Long,
        silent: Boolean,
        newEditionTitle: String
    ): Long? {
        if (!silent) {
            _uiState.update { it.copy(isSyncing = true) }
        }
        val remoteStatus = apiClient.fetchSyncStatus(autoDiscover = false)
        val remote = apiClient.fetchIssues(autoDiscover = true)

        if (remote != null) {
            val resolvedVersion = maxOf(expectedVersion, remoteStatus?.version ?: 0L, 1L)
            val stateMap = repo.loadReadingStateMap()
            val merged = remote.map { rem -> repo.mergeIssueReadingState(rem, stateMap) }
            val sorted = sortIssues(merged)
            val msg = when {
                !silent -> "Online — ${sorted.size} edition(s) synced"
                newEditionTitle.isNotBlank() -> "New edition synced: $newEditionTitle"
                else -> _uiState.value.toastMessage
            }
            _uiState.update {
                it.copy(
                    issues = sorted,
                    backendOnline = true,
                    isSyncing = false,
                    toastMessage = msg
                )
            }
            val cachedOffline = repo.syncAllIssuesForOffline(sorted, apiClient)
            _uiState.update { state ->
                if (state.backendOnline) state.copy(issues = sortIssues(cachedOffline)) else state
            }
            return resolvedVersion
        } else {
            val savedOffline = sortIssues(repo.loadSavedOfflineIssues())
            _uiState.update {
                it.copy(
                    issues = savedOffline,
                    backendOnline = false,
                    isSyncing = false,
                    toastMessage = if (silent) it.toastMessage else {
                        if (savedOffline.isEmpty()) "Offline — connect to Wi-Fi to auto-sync"
                        else "Offline — showing ${savedOffline.size} downloaded edition(s)"
                    }
                )
            }
            return null
        }
    }

    // --- Navigation ---

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openReader(issueId: String, articleIndex: Int? = null) {
        val issue = _uiState.value.issues.find { it.id == issueId } ?: return
        val startIdx = articleIndex ?: issue.lastReadArticleIndex.coerceIn(0, maxOf(0, issue.articles.lastIndex))
        _uiState.update { it.copy(screen = AppScreen.Reader(issueId, startIdx)) }
    }

    fun openBookmark(issueId: String, bookmark: ReaderBookmark) {
        val issue = _uiState.value.issues.find { it.id == issueId } ?: return
        val articleIndex = issue.articles.indexOfFirst { it.id == bookmark.articleId }
            .takeIf { it >= 0 }
            ?: bookmark.articleIndex.coerceIn(0, maxOf(0, issue.articles.lastIndex))
        _uiState.update {
            it.copy(screen = AppScreen.Reader(issueId, articleIndex, bookmark))
        }
    }

    fun closeReader() {
        _uiState.update { it.copy(screen = AppScreen.Newsstand) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    // --- Local Phone Preferences, Bilingual & Highlighter ---

    private fun updatePrefs(transform: (ReaderPreferences) -> ReaderPreferences) {
        _uiState.update { state ->
            val next = transform(state.readerPrefs)
            viewModelScope.launch(Dispatchers.IO) { repo.saveReaderPreferences(next) }
            state.copy(readerPrefs = next)
        }
    }

    fun setReaderTheme(theme: ReaderThemeMode) = updatePrefs { it.copy(theme = theme) }
    fun setPageEffect(effect: PageTurnEffect) = updatePrefs { it.copy(pageEffect = effect) }
    fun setReaderLayout(layout: ReaderLayoutMode) = updatePrefs { it.copy(layoutMode = layout) }
    fun setReaderFont(font: ReaderFontChoice) = updatePrefs { it.copy(fontChoice = font) }
    fun setReaderLeading(leading: ReaderLeading) = updatePrefs { it.copy(leading = leading) }
    fun toggleDropCap() = updatePrefs { it.copy(dropCapEnabled = !it.dropCapEnabled) }
    fun toggleJustified() = updatePrefs { it.copy(justifiedText = !it.justifiedText) }
    fun toggleBilingual() = updatePrefs { it.copy(bilingualEnabled = !it.bilingualEnabled) }
    fun setBilingualLanguage(lang: BilingualLanguage) = updatePrefs { it.copy(bilingualLanguage = lang) }
    fun setActiveHighlightColor(color: HighlightColor) = updatePrefs { it.copy(activeHighlightColor = color) }
    fun setNewsstandViewStyle(style: NewsstandViewStyle) = updatePrefs { it.copy(newsstandViewStyle = style) }
    fun setNewsstandSortOrder(sort: NewsstandSortOrder) = updatePrefs { it.copy(newsstandSortOrder = sort) }

    fun adjustFontSize(delta: Int) = updatePrefs {
        it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(14, 28))
    }

    fun setBlockHighlight(issueId: String, articleId: String, blockIndex: Int, colorHex: String?) {
        var actionMsg = "Highlight removed"
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    val existing = issue.highlightedBlocks[articleId].orEmpty().toMutableList()
                    val colorMap = issue.blockHighlightColors[articleId].orEmpty().toMutableMap()
                    if (colorHex == null) {
                        existing.remove(blockIndex)
                        colorMap.remove(blockIndex)
                    } else {
                        if (!existing.contains(blockIndex)) existing.add(blockIndex)
                        colorMap[blockIndex] = colorHex
                        actionMsg = "Highlighted"
                    }
                    val nextHl = issue.highlightedBlocks.toMutableMap().apply { put(articleId, existing) }
                    val nextColors = issue.blockHighlightColors.toMutableMap().apply { put(articleId, colorMap) }
                    issue.copy(
                        highlightedBlocks = nextHl,
                        blockHighlightColors = nextColors
                    ).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated, toastMessage = actionMsg)
        }
        persistIssueReadingState(updatedIssue)
    }

    private fun persistIssueReadingState(issue: Issue?) {
        val target = issue ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveIssueReadingState(
                issueId = target.id,
                articleIndex = target.lastReadArticleIndex,
                progress = target.lastReadProgress,
                highlightedBlocks = target.highlightedBlocks,
                blockHighlightColors = target.blockHighlightColors,
                textHighlights = target.textHighlights,
                bookmarks = target.bookmarks
            )
            repo.updateSavedIssueCopyIfPresent(target)
        }
    }

    fun addTextHighlight(
        issueId: String,
        articleId: String,
        blockIndex: Int,
        snippet: String,
        colorHex: String
    ) {
        val clean = snippet.trim()
        if (clean.isBlank()) return
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    val list = issue.textHighlights[articleId].orEmpty()
                        .filterNot {
                            it.blockIndex == blockIndex && it.text.equals(clean, ignoreCase = true)
                        }
                        .toMutableList()
                    list.add(
                        TextHighlightSpan(
                            id = "th-${System.nanoTime()}",
                            articleId = articleId,
                            blockIndex = blockIndex,
                            text = clean,
                            colorHex = colorHex
                        )
                    )
                    val nextMap = issue.textHighlights.toMutableMap().apply { put(articleId, list) }
                    issue.copy(textHighlights = nextMap).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated, toastMessage = "Selection highlighted")
        }
        persistIssueReadingState(updatedIssue)
    }

    fun updateTextHighlightColor(
        issueId: String,
        articleId: String,
        highlightId: String,
        newColorHex: String
    ) {
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    val list = issue.textHighlights[articleId].orEmpty().map { span ->
                        if (span.id == highlightId) span.copy(colorHex = newColorHex) else span
                    }
                    val nextMap = issue.textHighlights.toMutableMap().apply { put(articleId, list) }
                    issue.copy(textHighlights = nextMap).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated, toastMessage = "Highlight color updated")
        }
        persistIssueReadingState(updatedIssue)
    }

    fun updateTextHighlightAnnotations(
        issueId: String,
        articleId: String,
        highlightId: String,
        note: String,
        tags: List<String>
    ) {
        val cleanTags = tags.map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    val spans = issue.textHighlights[articleId].orEmpty().map { span ->
                        if (span.id == highlightId) span.copy(note = note.trim(), tags = cleanTags) else span
                    }
                    issue.copy(
                        textHighlights = issue.textHighlights.toMutableMap().apply { put(articleId, spans) }
                    ).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated, toastMessage = "Highlight note saved")
        }
        persistIssueReadingState(updatedIssue)
    }

    fun addBookmark(issueId: String, bookmark: ReaderBookmark) {
        var updatedIssue: Issue? = null
        var added = false
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    val exists = issue.bookmarks.any { it.matchesSameLocation(bookmark) }
                    if (exists) {
                        issue
                    } else {
                        added = true
                        issue.copy(
                            bookmarks = issue.bookmarks + bookmark.copy(
                                id = bookmark.id.ifBlank { "bm-${UUID.randomUUID()}" },
                                articleIndex = bookmark.articleIndex.coerceIn(0, maxOf(0, issue.articles.lastIndex)),
                                progress = bookmark.progress.coerceIn(0f, 1f),
                                createdAt = bookmark.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                            )
                        ).also { updatedIssue = it }
                    }
                } else {
                    issue
                }
            }
            state.copy(
                issues = updated,
                toastMessage = if (added) "Bookmark saved" else "This passage is already bookmarked"
            )
        }
        persistIssueReadingState(updatedIssue)
    }

    fun removeBookmark(issueId: String, bookmarkId: String) {
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    issue.copy(bookmarks = issue.bookmarks.filterNot { it.id == bookmarkId })
                        .also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated, toastMessage = "Bookmark removed")
        }
        persistIssueReadingState(updatedIssue)
    }

    fun updateBookmark(
        issueId: String,
        bookmarkId: String,
        label: String,
        note: String,
        tags: List<String>
    ) {
        val cleanTags = tags.map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    issue.copy(
                        bookmarks = issue.bookmarks.map { bookmark ->
                            if (bookmark.id == bookmarkId) {
                                bookmark.copy(
                                    label = label.trim(),
                                    note = note.trim(),
                                    tags = cleanTags
                                )
                            } else {
                                bookmark
                            }
                        }
                    ).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated, toastMessage = "Bookmark updated")
        }
        persistIssueReadingState(updatedIssue)
    }

    fun removeTextHighlightPortion(
        issueId: String,
        articleId: String,
        blockIndex: Int,
        snippet: String
    ) {
        val clean = snippet.trim()
        if (clean.isBlank()) return
        var removedCount = 0
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    val existing = issue.textHighlights[articleId].orEmpty()
                    val nextList = buildList {
                        existing.forEach { span ->
                            if (span.blockIndex != blockIndex) {
                                add(span)
                                return@forEach
                            }
                            when {
                                span.text.equals(clean, ignoreCase = true) ||
                                    clean.contains(span.text, ignoreCase = true) -> {
                                    removedCount++
                                }
                                span.text.contains(clean, ignoreCase = true) -> {
                                    removedCount++
                                    val idx = span.text.indexOf(clean, ignoreCase = true)
                                    val prefix = span.text.substring(0, idx).trim()
                                    val suffix = span.text.substring(idx + clean.length).trim()
                                    if (prefix.length >= 2) {
                                        add(span.copy(id = "th-${System.nanoTime()}-a", text = prefix))
                                    }
                                    if (suffix.length >= 2) {
                                        add(span.copy(id = "th-${System.nanoTime()}-b", text = suffix))
                                    }
                                }
                                else -> add(span)
                            }
                        }
                    }
                    val nextMap = issue.textHighlights.toMutableMap().apply {
                        if (nextList.isEmpty()) remove(articleId) else put(articleId, nextList)
                    }
                    issue.copy(textHighlights = nextMap).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(
                issues = updated,
                toastMessage = if (removedCount > 0) "Highlight removed" else "No matching highlight"
            )
        }
        persistIssueReadingState(updatedIssue)
    }

    fun removeTextHighlight(issueId: String, articleId: String, highlightId: String) {
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    val list = issue.textHighlights[articleId].orEmpty().filterNot { it.id == highlightId }
                    val nextMap = issue.textHighlights.toMutableMap().apply {
                        if (list.isEmpty()) remove(articleId) else put(articleId, list)
                    }
                    issue.copy(textHighlights = nextMap).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated, toastMessage = "Highlight removed")
        }
        persistIssueReadingState(updatedIssue)
    }

    fun toggleHighlight(issueId: String, articleId: String, blockIndex: Int) {
        val currentIssue = _uiState.value.issues.find { it.id == issueId } ?: return
        val currentlyHighlighted = currentIssue.highlightedBlocks[articleId].orEmpty().contains(blockIndex)
        val activeHex = _uiState.value.readerPrefs.activeHighlightColor.hex
        setBlockHighlight(
            issueId = issueId,
            articleId = articleId,
            blockIndex = blockIndex,
            colorHex = if (currentlyHighlighted) null else activeHex
        )
    }

    fun updateReadingProgress(issueId: String, articleIndex: Int, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        val existing = _uiState.value.issues.find { it.id == issueId } ?: return
        if (existing.lastReadArticleIndex == articleIndex &&
            kotlin.math.abs(existing.lastReadProgress - clamped) < 0.04f
        ) {
            return
        }
        var updatedIssue: Issue? = null
        _uiState.update { state ->
            val updated = state.issues.map { issue ->
                if (issue.id == issueId) {
                    issue.copy(
                        lastReadArticleIndex = articleIndex,
                        lastReadProgress = clamped
                    ).also { updatedIssue = it }
                } else {
                    issue
                }
            }
            state.copy(issues = updated)
        }
        persistIssueReadingState(updatedIssue)
    }

    fun exportReaderData(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val output = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                    ?: throw IOException("Could not open the selected file for writing.")
                output.bufferedWriter(Charsets.UTF_8).use { it.write(repo.exportReaderData()) }
                _uiState.update { it.copy(toastMessage = "Reader backup exported") }
            } catch (error: Exception) {
                _uiState.update { it.copy(toastMessage = "Backup export failed: ${error.message ?: "unknown error"}") }
            }
        }
    }

    fun importReaderData(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val input = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?: throw IOException("Could not open the selected backup.")
                val json = input.use { stream ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_READER_BACKUP_BYTES) {
                            throw IOException("Reader backup exceeds the 10 MB limit.")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.toString(Charsets.UTF_8.name())
                }
                val preferences = repo.importReaderData(json)
                val restoredStates = repo.loadReadingStateMap()
                _uiState.update { state ->
                    state.copy(
                        readerPrefs = preferences,
                        issues = state.issues.map { repo.mergeIssueReadingState(it, restoredStates) },
                        toastMessage = "Reader backup imported and merged"
                    )
                }
                _uiState.value.issues.forEach(repo::updateSavedIssueCopyIfPresent)
            } catch (error: Exception) {
                _uiState.update { it.copy(toastMessage = "Backup import failed: ${error.message ?: "unknown error"}") }
            }
        }
    }

    companion object {
        private const val MAX_READER_BACKUP_BYTES = 10 * 1024 * 1024
    }

    suspend fun generateQuoteCard(
        issue: Issue,
        articleTitle: String,
        author: String,
        quoteText: String
    ): File? = withContext(Dispatchers.IO) {
        repo.renderQuoteCardPng(
            issueTitle = issue.title,
            issueNumber = issue.number,
            articleTitle = articleTitle,
            author = author,
            quoteText = quoteText,
            accentHex = issue.accentHex
        )
    }
}
