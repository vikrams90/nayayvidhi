package com.foliopress.magazine.ui.components

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.magazine.model.CoverStyle
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.IssueType
import com.foliopress.magazine.ui.theme.parseHexColor
import java.io.File

@Composable
fun rememberLocalImageBitmap(path: String): ImageBitmap? {
    val context = LocalContext.current
    var loaded by remember(path) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(path) {
        if (path.isBlank()) {
            loaded = null
            return@LaunchedEffect
        }
        loaded = withContext(Dispatchers.IO) {
            runCatching {
                val targetFile: File = if (path.startsWith("http://") || path.startsWith("https://")) {
                    val cacheDir = File(context.cacheDir, "remote_media").apply { mkdirs() }
                    val key = MessageDigest.getInstance("SHA-256")
                        .digest(path.toByteArray())
                        .joinToString("") { "%02x".format(it) }
                        .take(24)
                    val cached = File(cacheDir, "img_$key.bin")
                    if (!cached.exists() || cached.length() == 0L) {
                        val tmp = File(cacheDir, "img_$key.tmp")
                        val conn = (URL(path).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 5000
                            readTimeout = 15000
                            instanceFollowRedirects = true
                            requestMethod = "GET"
                        }
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { input ->
                                FileOutputStream(tmp).use { out -> input.copyTo(out) }
                            }
                            if (tmp.length() > 0L) {
                                tmp.renameTo(cached)
                            } else {
                                tmp.delete()
                            }
                        }
                        conn.disconnect()
                    }
                    cached
                } else {
                    File(path)
                }

                if (!targetFile.exists() || targetFile.length() == 0L) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(targetFile.absolutePath, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 1600) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                }
                val bmp = BitmapFactory.decodeFile(targetFile.absolutePath, opts)
                if (bmp == null && (path.startsWith("http://") || path.startsWith("https://"))) {
                    targetFile.delete()
                }
                bmp?.asImageBitmap()
            }.getOrNull()
        }
    }
    return loaded
}

@Composable
fun rememberVideoThumbnailBitmap(pathOrUrl: String): ImageBitmap? {
    var thumb by remember(pathOrUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(pathOrUrl) {
        if (pathOrUrl.isBlank()) {
            thumb = null
            return@LaunchedEffect
        }
        thumb = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
                    retriever.setDataSource(pathOrUrl, emptyMap())
                } else {
                    val file = File(pathOrUrl)
                    if (!file.exists()) return@withContext null
                    retriever.setDataSource(file.absolutePath)
                }
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?.asImageBitmap()
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }
    return thumb
}

/**
 * Tactile 3D Magazine Cover with realistic spine crease lighting,
 * stacked paper page-edge thickness on the fore-edge, diagonal specular sheen,
 * and procedural geometric art fallback.
 */
@Composable
fun MagazineCoverView(
    issue: Issue,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = parseHexColor(issue.accentHex)
    val style = issue.coverStyle
    val isPdf = issue.type == IssueType.PDF

    val (bgColor, fgColor, mutedColor, borderColor) = when (style) {
        CoverStyle.SWISS -> CoverPalette(
            bg = Color(0xFFF4F1EA),
            fg = Color(0xFF121212),
            muted = Color(0xFF55524C),
            border = Color(0x26000000)
        )
        CoverStyle.CLASSIC -> CoverPalette(
            bg = Color(0xFFEFE6D5),
            fg = Color(0xFF221A12),
            muted = Color(0xFF5C4D3C),
            border = Color(0x33221A12)
        )
        CoverStyle.NOCTURNE -> CoverPalette(
            bg = Color(0xFF0D0D0F),
            fg = Color(0xFFF5F5F7),
            muted = Color(0xFFA1A1AA),
            border = Color(0x28FFFFFF)
        )
        CoverStyle.EDITORIAL -> CoverPalette(
            bg = accent,
            fg = Color.White,
            muted = Color(0xD9FFFFFF),
            border = Color(0x40FFFFFF)
        )
        CoverStyle.HOLO_GLASS -> CoverPalette(
            bg = Color(0xFF070B14),
            fg = Color(0xFFE2E8F0),
            muted = Color(0xFF94A3B8),
            border = accent.copy(alpha = 0.45f)
        )
    }

    val coverShape = RoundedCornerShape(
        topStart = 4.dp,
        bottomStart = 4.dp,
        topEnd = 14.dp,
        bottomEnd = 14.dp
    )

    val bitmap = rememberLocalImageBitmap(issue.coverImagePath)

    // Outer container adds subtle 3D stacked paper page edges on the right fore-edge
    Box(
        modifier = modifier.aspectRatio(3f / 4.15f)
    ) {
        // Page stack back layer 2
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 4.dp, bottom = 4.dp, start = 6.dp)
                .clip(coverShape)
                .background(Color(0xFFDAD5C9))
        )
        // Page stack back layer 1
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 2.dp, bottom = 2.dp, start = 3.dp, end = 3.dp)
                .clip(coverShape)
                .background(Color(0xFFEBE7DD))
        )

        // Front Physical Cover
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 6.dp)
                .shadow(
                    elevation = if (compact) 12.dp else 22.dp,
                    shape = coverShape,
                    ambientColor = accent.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.55f)
                )
                .clip(coverShape)
                .background(bgColor)
                .border(0.75.dp, borderColor, coverShape)
        ) {
            if (style == CoverStyle.HOLO_GLASS) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(240f, 320f),
                                radius = 650f
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (compact) 14.dp else 18.dp,
                        end = if (compact) 12.dp else 16.dp,
                        top = if (compact) 12.dp else 16.dp,
                        bottom = if (compact) 12.dp else 16.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Masthead Strip
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FOLIO // PRESS",
                            color = fgColor,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 10.5.sp else 14.sp,
                            letterSpacing = (-0.3).sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (style == CoverStyle.EDITORIAL) Color.Black.copy(alpha = 0.28f) else accent)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${if (isPdf) "PDF" else "NO."} ${issue.number}",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (compact) 8.sp else 9.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(thickness = 0.75.dp, color = borderColor)
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = issue.date,
                            color = mutedColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (compact) 7.5.sp else 8.5.sp,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = if (isPdf) "${issue.pdfPageCount.coerceAtLeast(1)} PAGES" else "${issue.articles.size} ESSAYS",
                            color = mutedColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (compact) 7.5.sp else 8.5.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                // Center Visual Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = if (compact) 8.dp else 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.75.dp, borderColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        val swissFilter = if (style == CoverStyle.SWISS) {
                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                        } else null
                        Image(
                            bitmap = bitmap,
                            contentDescription = issue.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            colorFilter = swissFilter
                        )
                    } else if (issue.coverSvg.isNotBlank()) {
                        CoverSvgCanvas(
                            svgMarkup = issue.coverSvg,
                            accent = if (style == CoverStyle.EDITORIAL) Color.White else accent,
                            lineColor = fgColor
                        )
                    } else {
                        ProceduralEditorialArtwork(
                            issueNumber = issue.number,
                            style = style,
                            accent = if (style == CoverStyle.EDITORIAL) Color.White else accent,
                            lineColor = fgColor,
                            compact = compact
                        )
                    }
                }

                // Bottom Headline & Deck
                Column {
                    HorizontalDivider(thickness = 0.75.dp, color = borderColor)
                    Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))
                    Text(
                        text = issue.title.ifBlank { "Untitled Issue" },
                        color = fgColor,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 13.sp else 18.sp,
                        lineHeight = if (compact) 15.sp else 21.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = issue.subtitle,
                        color = mutedColor,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = if (compact) 9.sp else 11.sp,
                        lineHeight = if (compact) 11.sp else 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Tactile 3D Spine Crease & Specular Sheen Overlay
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(if (compact) 16.dp else 24.dp)
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.White.copy(alpha = 0.28f),
                            0.16f to Color.White.copy(alpha = 0.05f),
                            0.36f to Color.Black.copy(alpha = 0.30f),
                            0.50f to Color.White.copy(alpha = 0.16f),
                            0.74f to Color.Black.copy(alpha = 0.04f),
                            1.0f to Color.Transparent
                        )
                    )
            )

            // Subtle Diagonal Glossy Magazine Sheen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.09f),
                            0.35f to Color.Transparent,
                            0.75f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.08f)
                        )
                    )
            )
        }
    }
}

private data class CoverPalette(
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val border: Color
)

@Composable
private fun ProceduralEditorialArtwork(
    issueNumber: String,
    style: CoverStyle,
    accent: Color,
    lineColor: Color,
    compact: Boolean
) {
    val seed = issueNumber.hashCode()
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minDim = minOf(w, h)

            val gridPaintColor = lineColor.copy(alpha = 0.12f)
            drawLine(gridPaintColor, Offset(cx, 0f), Offset(cx, h), strokeWidth = 1f)
            drawLine(gridPaintColor, Offset(0f, cy), Offset(w, cy), strokeWidth = 1f)

            when (kotlin.math.abs(seed) % 3) {
                0 -> {
                    drawCircle(
                        color = accent,
                        radius = minDim * 0.34f,
                        center = Offset(cx, cy),
                        style = Stroke(width = if (compact) 3f else 4.5f)
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = 0.4f),
                        radius = minDim * 0.22f,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                    )
                    drawCircle(
                        color = accent,
                        radius = minDim * 0.06f,
                        center = Offset(cx, cy)
                    )
                }
                1 -> {
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = minDim * 0.28f,
                        center = Offset(cx, cy - minDim * 0.06f)
                    )
                    drawCircle(
                        color = accent,
                        radius = minDim * 0.28f,
                        center = Offset(cx, cy - minDim * 0.06f),
                        style = Stroke(width = if (compact) 2.5f else 3.5f)
                    )
                    drawLine(
                        color = lineColor.copy(alpha = 0.65f),
                        start = Offset(w * 0.14f, cy + minDim * 0.18f),
                        end = Offset(w * 0.86f, cy + minDim * 0.18f),
                        strokeWidth = 2f
                    )
                }
                else -> {
                    drawRect(
                        color = accent,
                        topLeft = Offset(cx - minDim * 0.22f, cy - minDim * 0.26f),
                        size = androidx.compose.ui.geometry.Size(minDim * 0.44f, minDim * 0.52f),
                        style = Stroke(width = if (compact) 3f else 4f)
                    )
                    drawLine(
                        color = lineColor.copy(alpha = 0.5f),
                        start = Offset(cx - minDim * 0.3f, cy + minDim * 0.3f),
                        end = Offset(cx + minDim * 0.3f, cy - minDim * 0.3f),
                        strokeWidth = 2f
                    )
                }
            }
        }
        Text(
            text = "ANTHOLOGY $issueNumber",
            color = lineColor.copy(alpha = if (style == CoverStyle.HOLO_GLASS) 0.75f else 0.55f),
            fontFamily = FontFamily.Monospace,
            fontSize = if (compact) 7.5.sp else 9.sp,
            letterSpacing = 2.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (compact) 6.dp else 10.dp)
        )
    }
}
