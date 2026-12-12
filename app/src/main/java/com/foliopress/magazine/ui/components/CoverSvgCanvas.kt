package com.foliopress.magazine.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser

private data class ParsedSvgDoc(
    val minX: Float,
    val minY: Float,
    val width: Float,
    val height: Float,
    val elements: List<SvgElement>
)

private sealed interface SvgElement {
    val fillRaw: String?
    val strokeRaw: String?
    val strokeWidth: Float?
    val opacity: Float
    val fillOpacity: Float
    val strokeOpacity: Float
    val strokeCap: StrokeCap

    data class SvgPath(
        val d: String,
        override val fillRaw: String?,
        override val strokeRaw: String?,
        override val strokeWidth: Float?,
        override val opacity: Float,
        override val fillOpacity: Float,
        override val strokeOpacity: Float,
        override val strokeCap: StrokeCap
    ) : SvgElement

    data class SvgCircle(
        val cx: Float,
        val cy: Float,
        val r: Float,
        override val fillRaw: String?,
        override val strokeRaw: String?,
        override val strokeWidth: Float?,
        override val opacity: Float,
        override val fillOpacity: Float,
        override val strokeOpacity: Float,
        override val strokeCap: StrokeCap
    ) : SvgElement

    data class SvgRect(
        val x: Float,
        val y: Float,
        val w: Float,
        val h: Float,
        val rx: Float,
        override val fillRaw: String?,
        override val strokeRaw: String?,
        override val strokeWidth: Float?,
        override val opacity: Float,
        override val fillOpacity: Float,
        override val strokeOpacity: Float,
        override val strokeCap: StrokeCap
    ) : SvgElement

    data class SvgEllipse(
        val cx: Float,
        val cy: Float,
        val rx: Float,
        val ry: Float,
        override val fillRaw: String?,
        override val strokeRaw: String?,
        override val strokeWidth: Float?,
        override val opacity: Float,
        override val fillOpacity: Float,
        override val strokeOpacity: Float,
        override val strokeCap: StrokeCap
    ) : SvgElement

    data class SvgLine(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        override val strokeRaw: String?,
        override val strokeWidth: Float?,
        override val opacity: Float,
        override val strokeOpacity: Float,
        override val strokeCap: StrokeCap
    ) : SvgElement {
        override val fillRaw: String? = "none"
        override val fillOpacity: Float = 0f
    }

    data class SvgPoly(
        val points: List<Offset>,
        val closed: Boolean,
        override val fillRaw: String?,
        override val strokeRaw: String?,
        override val strokeWidth: Float?,
        override val opacity: Float,
        override val fillOpacity: Float,
        override val strokeOpacity: Float,
        override val strokeCap: StrokeCap
    ) : SvgElement
}

private val svgTagRegex = Regex("""<(path|circle|rect|ellipse|line|polygon|polyline)\b([^>]*)/?>""", RegexOption.IGNORE_CASE)
private val svgAttrRegex = Regex("""([a-zA-Z_:][\w:.-]*)\s*=\s*(?:"([^"]*)"|'([^']*)')""")

private fun parseSvgAttrs(raw: String): Map<String, String> {
    val map = HashMap<String, String>()
    for (m in svgAttrRegex.findAll(raw)) {
        val key = m.groupValues[1].lowercase()
        val valStr = m.groupValues[2].ifEmpty { m.groupValues[3] }
        map[key] = valStr.trim()
    }
    return map
}

private fun parseSvgDoc(markup: String): ParsedSvgDoc {
    var minX = 0f
    var minY = 0f
    var vbW = 200f
    var vbH = 200f

    val rootMatch = Regex("""<svg\b([^>]*)>""", RegexOption.IGNORE_CASE).find(markup)
    if (rootMatch != null) {
        val rootAttrs = parseSvgAttrs(rootMatch.groupValues[1])
        val vb = rootAttrs["viewbox"]?.split(Regex("""[\s,]+"""))?.mapNotNull { it.toFloatOrNull() }
        if (vb != null && vb.size == 4 && vb[2] > 0f && vb[3] > 0f) {
            minX = vb[0]
            minY = vb[1]
            vbW = vb[2]
            vbH = vb[3]
        } else {
            val w = rootAttrs["width"]?.replace("px", "", true)?.toFloatOrNull()
            val h = rootAttrs["height"]?.replace("px", "", true)?.toFloatOrNull()
            if (w != null && h != null && w > 0f && h > 0f) {
                vbW = w
                vbH = h
            }
        }
    }

    val elems = mutableListOf<SvgElement>()
    for (match in svgTagRegex.findAll(markup)) {
        val tag = match.groupValues[1].lowercase()
        val a = parseSvgAttrs(match.groupValues[2])
        val fillRaw = a["fill"]
        val strokeRaw = a["stroke"]
        val strokeW = a["stroke-width"]?.replace("px", "", true)?.toFloatOrNull()
        val opacity = a["opacity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        val fillOp = a["fill-opacity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        val strokeOp = a["stroke-opacity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        val cap = when (a["stroke-linecap"]?.lowercase()) {
            "round" -> StrokeCap.Round
            "square" -> StrokeCap.Square
            else -> StrokeCap.Butt
        }

        when (tag) {
            "path" -> {
                val d = a["d"].orEmpty()
                if (d.isNotBlank()) {
                    elems.add(SvgElement.SvgPath(d, fillRaw, strokeRaw, strokeW, opacity, fillOp, strokeOp, cap))
                }
            }
            "circle" -> {
                val cx = a["cx"]?.toFloatOrNull() ?: 0f
                val cy = a["cy"]?.toFloatOrNull() ?: 0f
                val r = a["r"]?.toFloatOrNull() ?: 0f
                if (r > 0f) {
                    elems.add(SvgElement.SvgCircle(cx, cy, r, fillRaw, strokeRaw, strokeW, opacity, fillOp, strokeOp, cap))
                }
            }
            "rect" -> {
                val x = a["x"]?.toFloatOrNull() ?: 0f
                val y = a["y"]?.toFloatOrNull() ?: 0f
                val w = a["width"]?.toFloatOrNull() ?: 0f
                val h = a["height"]?.toFloatOrNull() ?: 0f
                val rx = a["rx"]?.toFloatOrNull() ?: a["ry"]?.toFloatOrNull() ?: 0f
                if (w > 0f && h > 0f) {
                    elems.add(SvgElement.SvgRect(x, y, w, h, rx, fillRaw, strokeRaw, strokeW, opacity, fillOp, strokeOp, cap))
                }
            }
            "ellipse" -> {
                val cx = a["cx"]?.toFloatOrNull() ?: 0f
                val cy = a["cy"]?.toFloatOrNull() ?: 0f
                val rx = a["rx"]?.toFloatOrNull() ?: 0f
                val ry = a["ry"]?.toFloatOrNull() ?: 0f
                if (rx > 0f && ry > 0f) {
                    elems.add(SvgElement.SvgEllipse(cx, cy, rx, ry, fillRaw, strokeRaw, strokeW, opacity, fillOp, strokeOp, cap))
                }
            }
            "line" -> {
                val x1 = a["x1"]?.toFloatOrNull() ?: 0f
                val y1 = a["y1"]?.toFloatOrNull() ?: 0f
                val x2 = a["x2"]?.toFloatOrNull() ?: 0f
                val y2 = a["y2"]?.toFloatOrNull() ?: 0f
                elems.add(SvgElement.SvgLine(x1, y1, x2, y2, strokeRaw, strokeW, opacity, strokeOp, cap))
            }
            "polygon", "polyline" -> {
                val nums = a["points"]?.trim()?.split(Regex("""[\s,]+"""))?.mapNotNull { it.toFloatOrNull() }.orEmpty()
                val pts = buildList {
                    var i = 0
                    while (i + 1 < nums.size) {
                        add(Offset(nums[i], nums[i + 1]))
                        i += 2
                    }
                }
                if (pts.size >= 2) {
                    elems.add(
                        SvgElement.SvgPoly(
                            points = pts,
                            closed = (tag == "polygon"),
                            fillRaw = if (tag == "polyline") (fillRaw ?: "none") else fillRaw,
                            strokeRaw = strokeRaw,
                            strokeWidth = strokeW,
                            opacity = opacity,
                            fillOpacity = fillOp,
                            strokeOpacity = strokeOp,
                            strokeCap = cap
                        )
                    )
                }
            }
        }
    }

    return ParsedSvgDoc(minX, minY, vbW, vbH, elems)
}

private fun resolveSvgColor(raw: String?, defaultColor: Color?, accent: Color, lineColor: Color): Color? {
    val clean = raw?.trim()?.lowercase() ?: return defaultColor
    if (clean.isEmpty() || clean == "none" || clean == "transparent") return null
    if (clean == "currentcolor") return lineColor
    if (clean == "accent" || clean == "var(--accent)") return accent
    if (clean == "white") return Color.White
    if (clean == "black") return Color.Black
    return runCatching {
        val normalized = if (clean.startsWith("#") && clean.length == 4) {
            val r = clean[1]; val g = clean[2]; val b = clean[3]
            "#$r$r$g$g$b$b"
        } else clean
        Color(android.graphics.Color.parseColor(normalized))
    }.getOrNull() ?: defaultColor
}

/**
 * Native Compose renderer for Admin-edited Cover SVGs (<svg viewBox>, path, circle, rect, ellipse, line, polygon, polyline).
 */
@Composable
fun CoverSvgCanvas(
    svgMarkup: String,
    accent: Color,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val doc = remember(svgMarkup) { parseSvgDoc(svgMarkup) }
    val compiledPaths = remember(doc) {
        doc.elements.mapIndexedNotNull { idx, elem ->
            when (elem) {
                is SvgElement.SvgPath -> {
                    val p = runCatching { PathParser.createPathFromPathData(elem.d).asComposePath() }.getOrNull()
                    if (p != null) idx to p else null
                }
                is SvgElement.SvgPoly -> {
                    val p = Path().apply {
                        moveTo(elem.points[0].x, elem.points[0].y)
                        for (i in 1 until elem.points.size) lineTo(elem.points[i].x, elem.points[i].y)
                        if (elem.closed) close()
                    }
                    idx to p
                }
                else -> null
            }
        }.toMap()
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        if (doc.width <= 0f || doc.height <= 0f || doc.elements.isEmpty()) return@Canvas
        val scale = minOf(size.width / doc.width, size.height / doc.height)
        val dx = (size.width - doc.width * scale) / 2f - doc.minX * scale
        val dy = (size.height - doc.height * scale) / 2f - doc.minY * scale

        withTransform({
            translate(dx, dy)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            doc.elements.forEachIndexed { idx, el ->
                // Per SVG spec, default fill is black/currentColor unless stroke-only or explicitly "none"
                val defaultFill = if (el.strokeRaw != null && el.fillRaw == null) null else lineColor
                val fillCol = resolveSvgColor(el.fillRaw, defaultFill, accent, lineColor)
                    ?.let { it.copy(alpha = (it.alpha * el.opacity * el.fillOpacity).coerceIn(0f, 1f)) }
                val strokeCol = resolveSvgColor(el.strokeRaw, null, accent, lineColor)
                    ?.let { it.copy(alpha = (it.alpha * el.opacity * el.strokeOpacity).coerceIn(0f, 1f)) }
                val strokeW = (el.strokeWidth ?: 1.5f).coerceAtLeast(0.4f)

                drawSvgElement(el, compiledPaths[idx], fillCol, strokeCol, strokeW)
            }
        }
    }
}

private fun DrawScope.drawSvgElement(
    el: SvgElement,
    path: Path?,
    fillCol: Color?,
    strokeCol: Color?,
    strokeW: Float
) {
    when (el) {
        is SvgElement.SvgPath, is SvgElement.SvgPoly -> {
            if (path == null) return
            if (fillCol != null) drawPath(path, color = fillCol, style = Fill)
            if (strokeCol != null) drawPath(path, color = strokeCol, style = Stroke(width = strokeW, cap = el.strokeCap))
        }
        is SvgElement.SvgCircle -> {
            val center = Offset(el.cx, el.cy)
            if (fillCol != null) drawCircle(color = fillCol, radius = el.r, center = center, style = Fill)
            if (strokeCol != null) drawCircle(color = strokeCol, radius = el.r, center = center, style = Stroke(width = strokeW))
        }
        is SvgElement.SvgRect -> {
            val tl = Offset(el.x, el.y)
            val sz = Size(el.w, el.h)
            val cr = CornerRadius(el.rx, el.rx)
            if (fillCol != null) drawRoundRect(color = fillCol, topLeft = tl, size = sz, cornerRadius = cr, style = Fill)
            if (strokeCol != null) drawRoundRect(color = strokeCol, topLeft = tl, size = sz, cornerRadius = cr, style = Stroke(width = strokeW))
        }
        is SvgElement.SvgEllipse -> {
            val tl = Offset(el.cx - el.rx, el.cy - el.ry)
            val sz = Size(el.rx * 2f, el.ry * 2f)
            if (fillCol != null) drawOval(color = fillCol, topLeft = tl, size = sz, style = Fill)
            if (strokeCol != null) drawOval(color = strokeCol, topLeft = tl, size = sz, style = Stroke(width = strokeW))
        }
        is SvgElement.SvgLine -> {
            val col = strokeCol ?: return
            drawLine(color = col, start = Offset(el.x1, el.y1), end = Offset(el.x2, el.y2), strokeWidth = strokeW, cap = el.strokeCap)
        }
    }
}
