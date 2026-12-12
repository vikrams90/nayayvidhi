package com.foliopress.magazine

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foliopress.magazine.ui.screens.KindleReaderScreen
import com.foliopress.magazine.ui.screens.NewsstandScreen
import com.foliopress.magazine.ui.theme.FolioColors
import com.foliopress.magazine.ui.theme.FolioPressTheme
import com.foliopress.magazine.viewmodel.AppScreen
import com.foliopress.magazine.viewmodel.MagazineViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MagazineViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val exportReaderBackup = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) viewModel.exportReaderData(uri)
            }
            val importReaderBackup = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) viewModel.importReaderData(uri)
            }

            val useLightIcons = when (state.screen) {
                is AppScreen.Newsstand -> true
                is AppScreen.Reader -> state.readerPrefs.theme.isDark
            }

            val view = LocalView.current
            LaunchedEffect(useLightIcons) {
                val controller = WindowCompat.getInsetsController(this@MainActivity.window, view)
                controller.isAppearanceLightStatusBars = !useLightIcons
                controller.isAppearanceLightNavigationBars = !useLightIcons
            }

            LaunchedEffect(state.toastMessage) {
                if (state.toastMessage != null) {
                    delay(2800)
                    viewModel.clearToast()
                }
            }

            // Automatically sync editions when returning to the app foreground
            val lifecycleOwner = LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshFromBackend(silent = true)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            BackHandler(enabled = state.screen is AppScreen.Reader) {
                viewModel.closeReader()
            }

            FolioPressTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = state.screen,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "FolioScreenTransition"
                    ) { screen ->
                        when (screen) {
                            is AppScreen.Newsstand -> {
                                NewsstandScreen(
                                    issues = state.issues,
                                    isSyncing = state.isSyncing,
                                    backendOnline = state.backendOnline,
                                    searchQuery = state.searchQuery,
                                    viewStyle = state.readerPrefs.newsstandViewStyle,
                                    sortOrder = state.readerPrefs.newsstandSortOrder,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onRefreshSync = { viewModel.refreshFromBackend(silent = false) },
                                    onViewStyleChange = viewModel::setNewsstandViewStyle,
                                    onSortOrderChange = viewModel::setNewsstandSortOrder,
                                    onOpenMagazine = { issueId -> viewModel.openReader(issueId) },
                                    onOpenBookmark = viewModel::openBookmark
                                )
                            }

                            is AppScreen.Reader -> {
                                val issue = state.issues.find { it.id == screen.issueId }
                                if (issue == null) {
                                    LaunchedEffect(Unit) { viewModel.closeReader() }
                                } else {
                                    KindleReaderScreen(
                                        issue = issue,
                                        initialArticleIndex = screen.articleIndex,
                                        initialBookmark = screen.initialBookmark,
                                        prefs = state.readerPrefs,
                                        onClose = viewModel::closeReader,
                                        onThemeChange = viewModel::setReaderTheme,
                                        onPageEffectChange = viewModel::setPageEffect,
                                        onLayoutChange = viewModel::setReaderLayout,
                                        onFontChange = viewModel::setReaderFont,
                                        onFontSizeDelta = viewModel::adjustFontSize,
                                        onLeadingChange = viewModel::setReaderLeading,
                                        onToggleDropCap = viewModel::toggleDropCap,
                                        onToggleJustified = viewModel::toggleJustified,
                                        onToggleBilingual = viewModel::toggleBilingual,
                                        onBilingualLangChange = viewModel::setBilingualLanguage,
                                        onActiveHighlightColorChange = viewModel::setActiveHighlightColor,
                                        onSetBlockHighlight = { artId, blkIdx, hex ->
                                            viewModel.setBlockHighlight(issue.id, artId, blkIdx, hex)
                                        },
                                        onAddTextHighlight = { artId, blkIdx, snippet, hex ->
                                            viewModel.addTextHighlight(issue.id, artId, blkIdx, snippet, hex)
                                        },
                                        onUpdateTextHighlightColor = { artId, hlId, hex ->
                                            viewModel.updateTextHighlightColor(issue.id, artId, hlId, hex)
                                        },
                                        onUpdateTextHighlightAnnotations = { artId, hlId, note, tags ->
                                            viewModel.updateTextHighlightAnnotations(issue.id, artId, hlId, note, tags)
                                        },
                                        onRemoveTextHighlightPortion = { artId, blockIndex, snippet ->
                                            viewModel.removeTextHighlightPortion(issue.id, artId, blockIndex, snippet)
                                        },
                                        onRemoveTextHighlight = { artId, hlId ->
                                            viewModel.removeTextHighlight(issue.id, artId, hlId)
                                        },
                                        onToggleHighlight = { artId, blkIdx ->
                                            viewModel.toggleHighlight(issue.id, artId, blkIdx)
                                        },
                                        onAddBookmark = { bookmark ->
                                            viewModel.addBookmark(issue.id, bookmark)
                                        },
                                        onRemoveBookmark = { bookmarkId ->
                                            viewModel.removeBookmark(issue.id, bookmarkId)
                                        },
                                        onUpdateBookmark = { bookmarkId, label, note, tags ->
                                            viewModel.updateBookmark(issue.id, bookmarkId, label, note, tags)
                                        },
                                        onExportReaderData = {
                                            exportReaderBackup.launch("folio-reader-backup.json")
                                        },
                                        onImportReaderData = {
                                            importReaderBackup.launch(arrayOf("application/json", "text/*"))
                                        },
                                        onShareQuoteCard = { artTitle, author, quote ->
                                            scope.launch {
                                                val png = viewModel.generateQuoteCard(issue, artTitle, author, quote)
                                                if (png != null && png.exists()) {
                                                    val uri = FileProvider.getUriForFile(
                                                        this@MainActivity,
                                                        "${packageName}.fileprovider",
                                                        png
                                                    )
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "image/png"
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    startActivity(Intent.createChooser(shareIntent, "Share Editorial Quote Card"))
                                                } else {
                                                    viewModel.showToast("Could not create Quote Card")
                                                }
                                            }
                                        },
                                        onProgressUpdate = { artIdx, frac ->
                                            viewModel.updateReadingProgress(issue.id, artIdx, frac)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Non-blocking Editorial Toast Pill
                    AnimatedVisibility(
                        visible = state.toastMessage != null,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 22.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Surface(
                            color = FolioColors.Ink,
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = state.toastMessage.orEmpty(),
                                    color = FolioColors.Paper,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
