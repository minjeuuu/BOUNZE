package com.example.orng.online
import androidx.compose.foundation.layout.offset
import com.example.orng.ui.BounzeAnimatedCanvasPlayer
import com.example.orng.ui.studio.BounzeExpandableAboutArtistDialog
import androidx.compose.animation.animateContentSize
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.ui.BounzeMascotLoader
import com.example.orng.ui.OrngBackdrop
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

private val BounzeLime = Color(0xFFCCFF00)
private val BounzeSky = Color(0xFF7CD4FF)
private val BounzePink = Color(0xFFFF9DE2)
private val BounzeInkDark = Color(0xFF111114)


object BounzeTransparentLogoProcessor {

    private val bmpCache = ConcurrentHashMap<String, ImageBitmap>()
    private val rejectedCache = ConcurrentHashMap<String, Boolean>()

    suspend fun loadTransparentWordmark(rawUrl: String, forceWhiteInk: Boolean): ImageBitmap? = withContext(Dispatchers.IO) {
        val clean = ensureUncroppedLogoUrl(rawUrl)
        if (!clean.startsWith("http")) return@withContext null
        val cacheKey = "$clean|$forceWhiteInk"
        bmpCache[cacheKey]?.let { return@withContext it }
        if (rejectedCache.containsKey(cacheKey)) return@withContext null

        val candidateUrls = buildList {
            add(clean)
            if (clean.contains("upload.wikimedia.org/wikipedia/", ignoreCase = true) && clean.contains("/960px-")) {
                add(clean.replace("/960px-", "/500px-"))
            }
        }

        val processed = runCatching {
            var rawBmp: Bitmap? = null
            for (targetUrl in candidateUrls) {
                var conn: HttpURLConnection? = null
                rawBmp = try {
                    conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 6500
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "BOUNZE/1.3.0 (Android; https://github.com/minjeuuu/BOUNZE)")
                    }
                    if (conn.responseCode !in 200..299) null
                    else {
                        val opts = BitmapFactory.Options().apply {
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                        conn.inputStream.use { BitmapFactory.decodeStream(it, null, opts) }
                    }
                } finally {
                    conn?.disconnect()
                }
                if (rawBmp != null) break
            }
            val decoded = rawBmp ?: return@runCatching null

            try {
                if (forceWhiteInk) {
                    applySignatureInkWhitePass(decoded)
                } else {
                    val studioMatted = com.example.orng.ui.studio.BounzeUniversalLogoMattingEngine.matteAndRefineLogoBitmap(
                        source = decoded,
                        ensureLightInkForDarkBg = false
                    )
                    processLogoBitmap(studioMatted, false) ?: studioMatted
                }
            } finally {
                decoded.recycle()
            }
        }.getOrNull()

        if (processed != null) {
            if (bmpCache.size > 48) bmpCache.clear()
            val img = processed.asImageBitmap()
            bmpCache[cacheKey] = img
            img
        } else {
            if (rejectedCache.size > 96) rejectedCache.clear()
            rejectedCache[cacheKey] = true
            null
        }
    }

    /**
     * Turns a scanned signature (dark ink on white paper) OR transparent dark ink strokes
     * into crisp luminous white strokes on full transparency.
     */
    private fun applySignatureInkWhitePass(src: Bitmap): Bitmap {
        val sw = src.width.coerceAtLeast(1)
        val sh = src.height.coerceAtLeast(1)
        val maxDim = 1200
        val working = if (sw > maxDim || sh > maxDim) {
            val scale = maxDim.toFloat() / max(sw, sh).toFloat()
            Bitmap.createScaledBitmap(
                src,
                (sw * scale).toInt().coerceAtLeast(8),
                (sh * scale).toInt().coerceAtLeast(8),
                true
            )
        } else {
            src.copy(Bitmap.Config.ARGB_8888, true)
        }
        val w = working.width
        val h = working.height
        val px = IntArray(w * h)
        working.getPixels(px, 0, w, 0, 0, w, h)

        var transparentCount = 0
        var paperCount = 0
        for (p in px) {
            val a = (p ushr 24) and 0xFF
            if (a < 24) {
                transparentCount++
            } else {
                val r = ((p ushr 16) and 0xFF) / 255f
                val g = ((p ushr 8) and 0xFF) / 255f
                val b = (p and 0xFF) / 255f
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                if (lum >= 0.90f) paperCount++
            }
        }
        val isTransparentSource = transparentCount.toFloat() / px.size.coerceAtLeast(1) >= 0.25f
        val isWhitePaperScan = paperCount.toFloat() / px.size.coerceAtLeast(1) >= 0.50f

        for (i in px.indices) {
            val p = px[i]
            val inAlpha = ((p ushr 24) and 0xFF) / 255f
            if (inAlpha <= 0.02f) {
                px[i] = 0
                continue
            }
            val r = ((p ushr 16) and 0xFF) / 255f
            val g = ((p ushr 8) and 0xFF) / 255f
            val b = (p and 0xFF) / 255f
            val lum = 0.299f * r + 0.587f * g + 0.114f * b

            if (isWhitePaperScan && !isTransparentSource) {
                val darkness = (1f - lum).coerceIn(0f, 1f)
                val outAlpha = (darkness * inAlpha * 255f).toInt().coerceIn(0, 255)
                px[i] = if (outAlpha < 8) 0 else (outAlpha shl 24) or 0x00FFFFFF
            } else {
                // Already transparent PNG/SVG-PNG: tint strokes cleanly to pure white while preserving alpha
                val outAlpha = (inAlpha * 255f).toInt().coerceIn(0, 255)
                px[i] = (outAlpha shl 24) or 0x00FFFFFF
            }
        }
        working.setPixels(px, 0, w, 0, 0, w, h)
        return working
    }

    private fun processLogoBitmap(src: Bitmap, forceWhiteInk: Boolean): Bitmap? {
        val sw = src.width
        val sh = src.height
        // Reject only tiny broken icon fragments; keep crisp panoramic artist wordmarks & signatures
        if (sw < 64 || sh < 18) return null

        val maxDim = 1600
        val working = if (sw > maxDim || sh > maxDim) {
            val scale = maxDim.toFloat() / max(sw, sh).toFloat()
            Bitmap.createScaledBitmap(
                src,
                (sw * scale).toInt().coerceAtLeast(16),
                (sh * scale).toInt().coerceAtLeast(16),
                true
            )
        } else {
            src.copy(Bitmap.Config.ARGB_8888, true)
        }

        val w = working.width
        val h = working.height
        val px = IntArray(w * h)
        working.getPixels(px, 0, w, 0, 0, w, h)

        // Check whether the asset is naturally transparent OR has a clean uniform solid backdrop (white/black/flat)
        var borderTotal = 0
        var borderTransparent = 0
        var borderOpaque = 0
        var bgR = 0L; var bgG = 0L; var bgB = 0L
        val borderColors = ArrayList<Int>(200)
        fun sampleBorder(x: Int, y: Int) {
            borderTotal++
            val p = px[y * w + x]
            val a = (p ushr 24) and 0xFF
            if (a < 28) {
                borderTransparent++
            } else {
                borderOpaque++
                borderColors.add(p)
                bgR += (p shr 16) and 0xFF
                bgG += (p shr 8) and 0xFF
                bgB += p and 0xFF
            }
        }
        val stepX = (w / 48).coerceAtLeast(1)
        val stepY = (h / 48).coerceAtLeast(1)
        var sx = 0
        while (sx < w) {
            sampleBorder(sx, 0)
            sampleBorder(sx, h - 1)
            sx += stepX
        }
        var sy = 0
        while (sy < h) {
            sampleBorder(0, sy)
            sampleBorder(w - 1, sy)
            sy += stepY
        }

        val isNaturallyTransparent = borderTotal > 0 && (borderTransparent.toFloat() / borderTotal.toFloat()) >= 0.68f
        if (!isNaturallyTransparent) {
            // Only remove background when 88%+ of border pixels are a uniform flat color (e.g. solid white or black).
            // Never run crude cutouts on photographic banners or gradients!
            if (borderOpaque < 24) {
                working.recycle()
                return null
            }
            val meanR = (bgR / borderOpaque).toInt()
            val meanG = (bgG / borderOpaque).toInt()
            val meanB = (bgB / borderOpaque).toInt()
            var uniformCount = 0
            for (bp in borderColors) {
                val dr = kotlin.math.abs(((bp shr 16) and 0xFF) - meanR)
                val dg = kotlin.math.abs(((bp shr 8) and 0xFF) - meanG)
                val db = kotlin.math.abs((bp and 0xFF) - meanB)
                if (dr + dg + db <= 42) uniformCount++
            }
            if (uniformCount.toFloat() / borderOpaque.toFloat() < 0.88f) {
                working.recycle()
                return null
            }

            // 4-edge BFS flood-fill background removal with smooth anti-aliased edge feathering + color decontamination
            val visited = BooleanArray(w * h)
            val queue = IntArray(w * h)
            var qHead = 0
            var qTail = 0
            fun distToBg(p: Int): Int {
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                return kotlin.math.abs(r - meanR) + kotlin.math.abs(g - meanG) + kotlin.math.abs(b - meanB)
            }
            fun defringeEdgePixel(p: Int, dist: Int, innerTol: Int = 48, outerTol: Int = 92): Int {
                val t = ((dist - innerTol).toFloat() / (outerTol - innerTol).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val smoothAlpha = (t * t * (3f - 2f * t) * 255f).toInt().coerceIn(0, 255)
                val origA = (p ushr 24) and 0xFF
                val newA = minOf(origA, smoothAlpha)
                if (newA <= 4) return 0x00000000
                // Un-premultiply background color fringe so no white/black halo clings to letter edges
                val af = (newA / 255f).coerceAtLeast(0.18f)
                val pr = (p shr 16) and 0xFF
                val pg = (p shr 8) and 0xFF
                val pb = p and 0xFF
                val cleanR = (((pr - meanR * (1f - af)) / af).toInt()).coerceIn(0, 255)
                val cleanG = (((pg - meanG * (1f - af)) / af).toInt()).coerceIn(0, 255)
                val cleanB = (((pb - meanB * (1f - af)) / af).toInt()).coerceIn(0, 255)
                return (newA shl 24) or (cleanR shl 16) or (cleanG shl 8) or cleanB
            }
            fun enqueueIfBg(x: Int, y: Int) {
                val idx = y * w + x
                if (visited[idx]) return
                val p = px[idx]
                val a = (p ushr 24) and 0xFF
                if (a < 28 || distToBg(p) <= 92) {
                    visited[idx] = true
                    queue[qTail++] = idx
                }
            }
            for (x in 0 until w) {
                enqueueIfBg(x, 0)
                enqueueIfBg(x, h - 1)
            }
            for (y in 0 until h) {
                enqueueIfBg(0, y)
                enqueueIfBg(w - 1, y)
            }
            while (qHead < qTail) {
                val cur = queue[qHead++]
                val cx = cur % w
                val cy = cur / w
                val p = px[cur]
                val d = distToBg(p)
                if (d <= 48) {
                    px[cur] = 0x00000000
                    if (cx > 0) enqueueIfBg(cx - 1, cy)
                    if (cx + 1 < w) enqueueIfBg(cx + 1, cy)
                    if (cy > 0) enqueueIfBg(cx, cy - 1)
                    if (cy + 1 < h) enqueueIfBg(cx, cy + 1)
                } else {
                    px[cur] = defringeEdgePixel(p, d)
                }
            }

            // PASS 2: Interior Counter-Hole Removal (removes enclosed backdrop trapped inside letters like P, e, a, o, B, R, D, A, g, q, 0, 8)
            val holeVisited = BooleanArray(w * h)
            val holeQueue = IntArray(w * h)
            val compPixels = IntArray(w * h)
            val edgePixels = IntArray(w * h)
            val maxHoleArea = ((w.toLong() * h.toLong()) * 28L / 100L).toInt().coerceAtLeast(120)
            for (sy2 in 1 until h - 1) {
                val rowOff = sy2 * w
                for (sx2 in 1 until w - 1) {
                    val startIdx = rowOff + sx2
                    if (visited[startIdx] || holeVisited[startIdx]) continue
                    val sp = px[startIdx]
                    val sa = (sp ushr 24) and 0xFF
                    if (sa < 28 || distToBg(sp) > 52) continue

                    var hqHead = 0
                    var hqTail = 0
                    var compCount = 0
                    var edgeCount = 0
                    var inkPerimeterHits = 0
                    var totalPerimeterHits = 0

                    holeVisited[startIdx] = true
                    holeQueue[hqTail++] = startIdx

                    while (hqHead < hqTail) {
                        val cur = holeQueue[hqHead++]
                        compPixels[compCount++] = cur
                        val cx = cur % w
                        val cy = cur / w

                        val n0 = if (cx > 0) cur - 1 else -1
                        val n1 = if (cx + 1 < w) cur + 1 else -1
                        val n2 = if (cy > 0) cur - w else -1
                        val n3 = if (cy + 1 < h) cur + w else -1

                        for (nIdx in intArrayOf(n0, n1, n2, n3)) {
                            if (nIdx < 0 || visited[nIdx] || holeVisited[nIdx]) continue
                            val np = px[nIdx]
                            val na = (np ushr 24) and 0xFF
                            val nd = distToBg(np)
                            if (na >= 28 && nd <= 52) {
                                holeVisited[nIdx] = true
                                holeQueue[hqTail++] = nIdx
                            } else if (na >= 28) {
                                totalPerimeterHits++
                                if (nd > 74) {
                                    inkPerimeterHits++
                                }
                                if (nd in 53..96) {
                                    edgePixels[edgeCount++] = nIdx
                                }
                            }
                        }
                    }

                    // Valid enclosed letter counter-hole: bounded size + surrounded by contrasting ink strokes
                    val surroundedByInk = totalPerimeterHits >= 6 &&
                        (inkPerimeterHits.toFloat() / totalPerimeterHits.toFloat()) >= 0.42f
                    if (compCount in 3..maxHoleArea && surroundedByInk) {
                        for (i in 0 until compCount) {
                            px[compPixels[i]] = 0x00000000
                        }
                        for (i in 0 until edgeCount) {
                            val eIdx = edgePixels[i]
                            val ep = px[eIdx]
                            val ed = distToBg(ep)
                            px[eIdx] = defringeEdgePixel(ep, ed, innerTol = 52, outerTol = 96)
                        }
                        // Also feather immediate 1-px ink boundary around cleared hole to eliminate crisp staircases
                        for (i in 0 until compCount) {
                            val cur = compPixels[i]
                            val cx = cur % w
                            val cy = cur / w
                            val nbrs = intArrayOf(
                                if (cx > 0) cur - 1 else -1,
                                if (cx + 1 < w) cur + 1 else -1,
                                if (cy > 0) cur - w else -1,
                                if (cy + 1 < h) cur + w else -1
                            )
                            for (nb in nbrs) {
                                if (nb < 0) continue
                                val np = px[nb]
                                if (((np ushr 24) and 0xFF) > 0) {
                                    val nd = distToBg(np)
                                    if (nd <= 92) {
                                        px[nb] = defringeEdgePixel(np, nd, innerTol = 48, outerTol = 92)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            working.setPixels(px, 0, w, 0, 0, w, h)
        } else {
            // Even on pre-cut transparent PNGs, clear white/black background plugs accidentally left trapped inside dark/light letter holes (P, e, a, o, B, R)
            var opaqueCount = 0
            var opaqueLuma = 0L
            for (p in px) {
                val a = (p ushr 24) and 0xFF
                if (a >= 160) {
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF
                    opaqueLuma += (r * 3 + g * 6 + b) / 10
                    opaqueCount++
                }
            }
            val meanInkLuma = if (opaqueCount > 0) (opaqueLuma / opaqueCount).toInt() else 128
            // If logo strokes are clearly dark (mean < 95), enclosed pure-white islands are trapped white holes
            if (opaqueCount >= 180 && meanInkLuma < 95) {
                val plugVisited = BooleanArray(w * h)
                val plugQueue = IntArray(w * h)
                val plugComp = IntArray(w * h)
                val maxPlugArea = ((w.toLong() * h.toLong()) * 14L / 100L).toInt().coerceAtLeast(64)
                fun isNearWhitePlug(p: Int): Boolean {
                    val a = (p ushr 24) and 0xFF
                    if (a < 180) return false
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF
                    return r >= 232 && g >= 232 && b >= 232 && kotlin.math.abs(r - g) <= 16 && kotlin.math.abs(g - b) <= 16
                }
                for (y in 1 until h - 1) {
                    val rowOff = y * w
                    for (x in 1 until w - 1) {
                        val startIdx = rowOff + x
                        if (plugVisited[startIdx] || !isNearWhitePlug(px[startIdx])) continue
                        var hq = 0; var tq = 0; var cnt = 0
                        var touchesTransparent = false
                        var darkBorderHits = 0
                        var borderHits = 0
                        plugVisited[startIdx] = true
                        plugQueue[tq++] = startIdx
                        while (hq < tq) {
                            val cur = plugQueue[hq++]
                            plugComp[cnt++] = cur
                            val cx = cur % w; val cy = cur / w
                            val nbrs = intArrayOf(
                                if (cx > 0) cur - 1 else -1,
                                if (cx + 1 < w) cur + 1 else -1,
                                if (cy > 0) cur - w else -1,
                                if (cy + 1 < h) cur + w else -1
                            )
                            for (nb in nbrs) {
                                if (nb < 0) {
                                    touchesTransparent = true
                                    continue
                                }
                                if (plugVisited[nb]) continue
                                val np = px[nb]
                                val na = (np ushr 24) and 0xFF
                                if (na < 48) {
                                    touchesTransparent = true
                                } else if (isNearWhitePlug(np)) {
                                    plugVisited[nb] = true
                                    plugQueue[tq++] = nb
                                } else {
                                    borderHits++
                                    val nr = (np shr 16) and 0xFF
                                    val ng = (np shr 8) and 0xFF
                                    val nbVal = np and 0xFF
                                    if ((nr * 3 + ng * 6 + nbVal) / 10 < 120) darkBorderHits++
                                }
                            }
                        }
                        if (!touchesTransparent && cnt in 3..maxPlugArea && borderHits >= 6 && darkBorderHits.toFloat() / borderHits.toFloat() >= 0.65f) {
                            for (i in 0 until cnt) px[plugComp[i]] = 0x00000000
                        }
                    }
                }
                working.setPixels(px, 0, w, 0, 0, w, h)
            }
        }

        // Compute tight bounding box + average ink luminance so dark transparent logos auto-invert to pure white
        var minX = w; var minY = h; var maxX = 0; var maxY = 0
        var visibleCount = 0
        var lumaSum = 0L
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val p = px[rowOff + x]
                val a = (p ushr 24) and 0xFF
                if (a >= 36) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF
                    lumaSum += (r * 3 + g * 6 + b) / 10
                    visibleCount++
                }
            }
        }
        if (visibleCount < 220 || maxX <= minX || maxY <= minY) {
            working.recycle()
            return null
        }

        val cropW = (maxX - minX + 1).coerceAtLeast(1)
        val cropH = (maxY - minY + 1).coerceAtLeast(1)
        // Reject tiny square badges/favicons, bloated opaque blocks, OR tall/square emblems when we want a sleek horizontal text wordmark
        val fillRatio = visibleCount.toFloat() / (cropW.toFloat() * cropH.toFloat())
        val aspectRatio = cropW.toFloat() / cropH.toFloat()
        if (fillRatio > 0.86f || cropW < 140 || (!forceWhiteInk && aspectRatio < 1.45f)) {
            working.recycle()
            return null
        }

        val avgLuma = lumaSum / visibleCount.coerceAtLeast(1)
        if (forceWhiteInk || avgLuma < 86L) {
            for (i in px.indices) {
                val a = (px[i] ushr 24) and 0xFF
                if (a > 0) {
                    px[i] = (a shl 24) or 0x00FFFFFF
                }
            }
            working.setPixels(px, 0, w, 0, 0, w, h)
        }

        val pad = 4
        val cLeft = (minX - pad).coerceAtLeast(0)
        val cTop = (minY - pad).coerceAtLeast(0)
        val cW = (maxX - minX + 1 + pad * 2).coerceAtMost(w - cLeft).coerceAtLeast(1)
        val cH = (maxY - minY + 1 + pad * 2).coerceAtMost(h - cTop).coerceAtLeast(1)
        val cropped = runCatching { Bitmap.createBitmap(working, cLeft, cTop, cW, cH) }.getOrNull()
        working.recycle()
        return cropped
    }
}

private fun ensureUncroppedLogoUrl(raw: String): String {
    val clean = raw.trim().replace("http://", "https://")
    if (clean.isBlank()) return ""
    return when {
        clean.contains("upload.wikimedia.org/wikipedia/", ignoreCase = true) &&
            clean.substringBefore("?").endsWith(".svg", ignoreCase = true) ->
            BounzeNativeMusicSourceAddonsEngine.toRenderableWikimediaPngUrl(clean, widthPx = 960)
        clean.contains("wikia.nocookie.net", ignoreCase = true) ->
            clean.replace(Regex("/scale-to-width-down/\\d+"), "")
        else -> clean
    }
}

private fun formatDurationSec(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun formatTotalRuntime(tracks: List<YtMusicItem>): String {
    val totalSec = tracks.sumOf { it.durationSec.coerceAtLeast(0L) }
    if (totalSec <= 0L) return ""
    val mins = (totalSec / 60L).coerceAtLeast(1L)
    return if (mins >= 60L) {
        val h = mins / 60L
        val rem = mins % 60L
        if (rem > 0L) "$h hr $rem min" else "$h hr"
    } else {
        "$mins min"
    }
}

@Composable
private fun BounzeUncroppedWordmark(
    logoUrl: String,
    isWikimediaTint: Boolean,
    artistName: String,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val safeUrl = remember(logoUrl) { ensureUncroppedLogoUrl(logoUrl) }
    val processedLogo by produceState<ImageBitmap?>(initialValue = null, key1 = safeUrl, key2 = isWikimediaTint) {
        value = if (safeUrl.isNotBlank()) {
            BounzeTransparentLogoProcessor.loadTransparentWordmark(safeUrl, forceWhiteInk = isWikimediaTint)
        } else null
    }

    if (processedLogo != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            Image(
                bitmap = processedLogo!!,
                contentDescription = artistName,
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                modifier = Modifier
                    .widthIn(max = if (isTablet) 310.dp else 244.dp)
                    .heightIn(min = 36.dp, max = if (isTablet) 76.dp else 62.dp)
            )
        }
    } else {
        Text(
            text = artistName,
            color = Color.White,
            fontFamily = tokens.displayFont,
            fontSize = if (isTablet) 42.sp else 34.sp,
            lineHeight = if (isTablet) 46.sp else 38.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun BounzeThemedThumb(
    primaryUrl: String,
    fallbackUrl: String,
    size: Dp,
    cornerRadius: Dp = 10.dp,
    borderWidth: Dp = 1.2.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val resolved = primaryUrl.trim().takeIf { it.startsWith("http") }
        ?: fallbackUrl.trim().takeIf { it.startsWith("http") }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(tokens.palette.surface2)
            .border(borderWidth, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(cornerRadius))
    ) {
        if (resolved != null) {
            AsyncImage(
                model = resolved,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = tokens.palette.inkMuted,
                modifier = Modifier.size(size * 0.44f)
            )
        }
    }
}

@Composable
private fun BounzeNavCircleBtn(
    onClick: () -> Unit,
    fillColor: Color,
    content: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fillColor)
            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun BounzeSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.3).sp
            )
            if (onAction != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BounzeReleaseCard(
    album: YtAlbumItem,
    fallbackArt: String,
    width: Dp = 156.dp,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val artUrl = remember(album.thumbnailUrl, fallbackArt) {
        val raw = album.thumbnailUrl.ifBlank { fallbackArt }
        if (raw.startsWith("http")) YouTubeCatalogService.upgradeArtworkUrl(raw, 600) else ""
    }
    Column(
        modifier = Modifier
            .width(width)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
                .border(1.6.dp, tokens.palette.borderColor.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
        ) {
            if (artUrl.isNotBlank()) {
                AsyncImage(
                    model = artUrl,
                    contentDescription = album.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(40.dp).align(Alignment.Center)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = album.title,
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val meta = listOfNotNull(
            album.releaseType.takeIf { it.isNotBlank() },
            album.year.takeIf { it.isNotBlank() }
        ).joinToString(" / ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BounzeCompactTrackRow(
    track: YtMusicItem,
    fallbackArt: String,
    indexNumber: Int? = null,
    showArtwork: Boolean = true,
    secondaryText: String? = null,
    badgeLabel: String? = null,
    onPlay: () -> Unit,
    onMore: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPlay)
                .padding(horizontal = 20.dp, vertical = 9.dp)
        ) {
            if (indexNumber != null) {
                Text(
                    text = String.format(Locale.US, "%02d", indexNumber),
                    color = tokens.palette.inkMuted,
                    fontSize = 12.5.sp,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(26.dp)
                )
            }
            if (showArtwork) {
                BounzeThemedThumb(
                    primaryUrl = track.thumbnailUrl,
                    fallbackUrl = fallbackArt,
                    size = 50.dp,
                    cornerRadius = 10.dp
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = BounzeAlbumTracklistCompleter.cleanTitleForDisplay(track.title),
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeLabel.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(tokens.palette.accent)
                                .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                color = tokens.palette.onAccent,
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
                fun cleanMetaLabel(raw: String?): String {
                    val trimmed = raw.orEmpty()
                        .trim { it.isWhitespace() || it == ',' || it == '\u2022' || it == '\u00B7' || it == '|' || it == '-' }
                        .replace(Regex("\\s*,\\s*,+"), ", ")
                        .trim()
                    if (trimmed.isBlank()) return ""
                    val low = trimmed.lowercase(Locale.US)
                    if (low in setOf(
                            "top song", "top songs", "song", "songs", "video", "videos",
                            "youtube music", "official audio", "single", "album", "ep", "track", "unknown", "unknown artist"
                        )
                    ) return ""
                    if (Regex("^\\d[\\d.,]*\\s*[kmb]?\\s*(plays?|views?|listeners?)$").matches(low)) return ""
                    if (trimmed.all { !it.isLetterOrDigit() }) return ""
                    return trimmed
                }
                val sub = cleanMetaLabel(secondaryText)
                    .ifBlank { cleanMetaLabel(track.album) }
                    .ifBlank { cleanMetaLabel(track.artist) }
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        color = tokens.palette.inkMuted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val durStr = formatDurationSec(track.durationSec)
            if (durStr.isNotBlank()) {
                Text(
                    text = durStr,
                    color = tokens.palette.inkMuted,
                    fontSize = 11.5.sp,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMore)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(
            color = tokens.palette.borderColor.copy(alpha = 0.14f),
            thickness = 0.8.dp,
            modifier = Modifier.padding(start = if (showArtwork) 82.dp else 58.dp, end = 20.dp)
        )
    }
}

@Composable
fun BounzePerfectedArtistProfileScreen(
    artist: YtArtistItem,
    onBack: () -> Unit,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit,
    onOpenRelatedArtist: ((YtArtistItem) -> Unit)? = null,
    onOpenNowPlaying: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val ctx = LocalContext.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTablet = screenWidthDp >= 720

    var currentArtist by remember(artist.browseId, artist.name) { mutableStateOf(artist) }
    var details by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf<YtArtistDetails?>(null) }
    var loading by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(true) }
    var activeTab by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf("OVERVIEW") }
    var bioExpanded by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(false) }
    var showAboutArtistModal by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(false) }
    var catalogFilter by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf("") }
    var visualIdentity by remember(currentArtist.name) { mutableStateOf(BounzeRichMetadataAndArtEngine.ArtistVisualIdentity()) }
    var appleArtist by remember(currentArtist.name) { mutableStateOf<BounzeAppleEditorialCatalog.Artist?>(null) }
    var setlists by remember(currentArtist.name) { mutableStateOf<List<ConcertSetlistRecord>>(emptyList()) }

    val followPrefs = remember(ctx) { ctx.getSharedPreferences("bounze_followed_artists", Context.MODE_PRIVATE) }
    val followKey = remember(currentArtist.browseId, currentArtist.name) {
        currentArtist.browseId.takeIf { it.isNotBlank() } ?: currentArtist.name.lowercase(Locale.US)
    }
    var isFollowed by remember(followKey) { mutableStateOf(followPrefs.getBoolean(followKey, false)) }

    LaunchedEffect(currentArtist.browseId, currentArtist.name) {
        loading = true
        details = YouTubeCatalogService.fetchArtistDetails(currentArtist)
        loading = false
    }

    LaunchedEffect(currentArtist.name) {
        appleArtist = runCatching {
            BounzeAppleEditorialCatalog.artist(currentArtist.name)
        }.getOrNull()
    }

    LaunchedEffect(currentArtist.name, details?.albums?.firstOrNull()?.title, details?.topTracks?.size) {
        val topAlb = details?.albums?.firstOrNull()?.title
            ?: details?.singles?.firstOrNull()?.title
            ?: ""
        val seeds = buildSet {
            details?.albums.orEmpty().forEach { add(it.title) }
            details?.singles.orEmpty().forEach { add(it.title) }
            details?.topTracks.orEmpty().take(12).forEach { add(it.title) }
        }
        visualIdentity = runCatching {
            BounzeRichMetadataAndArtEngine.fetchArtistVisualIdentity(
                artistName = currentArtist.name,
                topAlbumTitle = topAlb,
                seedReleaseTitles = seeds
            )
        }.getOrDefault(BounzeRichMetadataAndArtEngine.ArtistVisualIdentity())
        setlists = runCatching {
            BounzeRichMetadataAndArtEngine.fetchArtistConcertSetlists(
                artistName = currentArtist.name,
                fallbackSongs = details?.topTracks?.map { it.title }.orEmpty()
            )
        }.getOrDefault(emptyList())
    }

    val resolvedArtist = details?.artist ?: currentArtist
    val artistBranding by produceState<ArtistBrandingAssets?>(initialValue = null, key1 = resolvedArtist.name) {
        value = runCatching {
            BounzeArtistLogoAndDossierEngine.resolveArtistBranding(resolvedArtist.name)
        }.getOrNull()
    }
    val officialBrandingLogo = artistBranding?.officialLogoUrl
    val authenticSignatureUrl = artistBranding?.authenticSignatureUrl

    val avatarUrl = remember(resolvedArtist.thumbnailUrl, appleArtist?.heroUrl) {
        val raw = appleArtist?.heroUrl?.takeIf { it.startsWith("http") } ?: resolvedArtist.thumbnailUrl
        YouTubeCatalogService.upgradeArtworkUrl(raw, 1080, portraitFocus = true)
    }
    val heroBannerUrl = remember(appleArtist?.heroUrl, visualIdentity.heroPortraitUrl, visualIdentity.fanartBannerUrl, details?.bannerUrl, avatarUrl) {
        val chosen = appleArtist?.heroUrl?.takeIf { it.startsWith("http") }
            ?: visualIdentity.heroPortraitUrl.takeIf { it.startsWith("http") }
            ?: visualIdentity.fanartBannerUrl.takeIf { it.startsWith("http") }
            ?: avatarUrl.takeIf { it.startsWith("http") }
            ?: details?.bannerUrl.orEmpty()
        YouTubeCatalogService.upgradeArtworkUrl(
            chosen,
            targetSizePx = 1600,
            portraitFocus = true
        )
    }
    val artistMotionUrl = remember(appleArtist?.motionUrl, appleArtist?.motionWideUrl, visualIdentity.animatedCanvasUrl, isTablet) {
        if (isTablet) {
            appleArtist?.motionWideUrl?.takeIf { it.startsWith("http") }
                ?: appleArtist?.motionUrl?.takeIf { it.startsWith("http") }
                ?: visualIdentity.animatedCanvasUrl.takeIf { it.startsWith("http") }
                ?: ""
        } else {
            appleArtist?.motionUrl?.takeIf { it.startsWith("http") }
                ?: appleArtist?.motionWideUrl?.takeIf { it.startsWith("http") }
                ?: visualIdentity.animatedCanvasUrl.takeIf { it.startsWith("http") }
                ?: ""
        }
    }

    OrngBackdrop(modifier = Modifier.fillMaxSize()) {
        if (loading && details == null) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    BounzeNavCircleBtn(onClick = onBack, fillColor = tokens.palette.surface) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink)
                    }
                }
                BounzeMascotLoader(
                    label = "LOADING ARTIST",
                    subLabel = currentArtist.name,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            return@OrngBackdrop
        }

        val data = details
        val topTracks = data?.topTracks.orEmpty()
        val archivalReleases = data?.archivalAndUnreleased.orEmpty()
        val unreleasedTracks = data?.unreleasedTracks.orEmpty()
        val allSongs = remember(data?.allSongs, topTracks, unreleasedTracks) {
            val base = data?.allSongs?.takeIf { it.isNotEmpty() } ?: topTracks
            base.distinctBy { it.videoId }
        }
        val combinedRawDiscog = remember(data?.albums, data?.singles, archivalReleases) {
            (data?.albums.orEmpty() + data?.singles.orEmpty() + archivalReleases)
                .distinctBy { "${it.browseId}|${it.releaseType.lowercase(Locale.US)}" }
                .sortedByDescending { it.releaseDateIso.ifBlank { "${it.year.take(4).padStart(4, '0')}-00-00" } }
        }
        val studioAlbums = remember(combinedRawDiscog) {
            combinedRawDiscog.filter {
                !it.releaseType.equals("EP", ignoreCase = true) &&
                    !it.releaseType.equals("Single", ignoreCase = true) &&
                    !it.releaseType.equals("Compilation", ignoreCase = true) &&
                    !it.releaseType.equals("Live", ignoreCase = true)
            }
        }
        val epsList = remember(combinedRawDiscog) {
            combinedRawDiscog.filter { it.releaseType.equals("EP", ignoreCase = true) }
        }
        val singles = remember(combinedRawDiscog) {
            combinedRawDiscog.filter { it.releaseType.equals("Single", ignoreCase = true) }
        }
        val compilationsAndLive = remember(combinedRawDiscog) {
            combinedRawDiscog.filter {
                it.releaseType.equals("Compilation", ignoreCase = true) ||
                    it.releaseType.equals("Live", ignoreCase = true)
            }
        }
        val allReleases = remember(studioAlbums, epsList, singles, compilationsAndLive) {
            (studioAlbums + epsList + singles + compilationsAndLive)
                .distinctBy { it.browseId }
                .sortedByDescending { it.year.take(4).toIntOrNull() ?: 0 }
        }
        val latestRelease = remember(allReleases) { allReleases.firstOrNull() }
        val videos = remember(data?.musicVideos, resolvedArtist.name) {
            OfficialVideoFilter.filterOfficialVideos(
                items = data?.musicVideos.orEmpty(),
                expectedArtist = resolvedArtist.name
            )
        }
        val related = data?.relatedArtists.orEmpty()
        val bioText = remember(appleArtist?.bio, visualIdentity.appleMusicBio, data?.description) {
            val editorialBio = BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(appleArtist?.bio.orEmpty())
            if (editorialBio.length >= 40) editorialBio
            else {
                val amBio = BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(visualIdentity.appleMusicBio)
                if (amBio.length >= 40) amBio
                else BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(data?.description.orEmpty())
            }
        }
        val artistOriginResolved = remember(appleArtist?.origin, visualIdentity.country) {
            appleArtist?.origin?.takeIf { it.isNotBlank() } ?: visualIdentity.country
        }

        val effectiveLogoUrl = appleArtist?.logoUrl?.takeIf { it.startsWith("http") }
            ?: visualIdentity.clearLogoUrl.takeIf { it.isNotBlank() }
            ?: officialBrandingLogo.orEmpty()
        val isWikiLogo = appleArtist?.logoUrl.isNullOrBlank() && visualIdentity.clearLogoUrl.isNotBlank() && visualIdentity.clearLogoIsWikimedia

        val filterNorm = catalogFilter.trim().lowercase(Locale.US)
        val filteredSongs = remember(allSongs, filterNorm) {
            if (filterNorm.isBlank()) allSongs
            else allSongs.filter {
                it.title.lowercase(Locale.US).contains(filterNorm) ||
                    it.album.lowercase(Locale.US).contains(filterNorm)
            }
        }
        val filteredReleases = remember(allReleases, filterNorm) {
            if (filterNorm.isBlank()) allReleases
            else allReleases.filter {
                it.title.lowercase(Locale.US).contains(filterNorm) ||
                    it.year.contains(filterNorm) ||
                    it.releaseType.lowercase(Locale.US).contains(filterNorm)
            }
        }

        val listState = rememberLazyListState()
        val headerCollapsed by remember {
            derivedStateOf {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 360
            }
        }

        val heroHeight = if (isTablet) 460.dp else 432.dp

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = navBarBottom + 150.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. FULL-BLEED HERO THAT MELTS SEAMLESSLY INTO BOUNZE'S BACKDROP
                item(key = "artist_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heroHeight)
                    ) {
                        if (heroBannerUrl.isNotBlank()) {
                            AsyncImage(
                                model = heroBannerUrl,
                                contentDescription = resolvedArtist.name,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(BounzeSky.copy(alpha = 0.45f), BounzePink.copy(alpha = 0.30f), tokens.palette.bg)
                                        )
                                    )
                            )
                        }

                        if (artistMotionUrl.startsWith("http")) {
                            BounzeAnimatedCanvasPlayer(
                                hlsUrl = artistMotionUrl,
                                isPlaying = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Dark readability vignette behind white artist logo + smooth bottom melt into tokens.palette.bg
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.00f to Color(0x66000000),
                                        0.30f to Color(0x28000000),
                                        0.56f to Color(0x99101218),
                                        0.78f to Color(0xCC101218),
                                        0.93f to tokens.palette.bg.copy(alpha = 0.96f),
                                        1.00f to tokens.palette.bg
                                    )
                                )
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            BounzeUncroppedWordmark(
                                logoUrl = effectiveLogoUrl,
                                isWikimediaTint = isWikiLogo,
                                artistName = resolvedArtist.name,
                                isTablet = isTablet
                            )

                            val sigUrlResolved = authenticSignatureUrl?.takeIf { it.startsWith("http") }
                                ?: visualIdentity.signatureUrl.takeIf { it.startsWith("http") }
                            if (!sigUrlResolved.isNullOrBlank()) {
                                val processedSig by produceState<ImageBitmap?>(initialValue = null, key1 = sigUrlResolved) {
                                    value = BounzeTransparentLogoProcessor.loadTransparentWordmark(
                                        rawUrl = ensureUncroppedLogoUrl(sigUrlResolved),
                                        forceWhiteInk = true
                                    )
                                }
                                processedSig?.let { sigBmp ->
                                    Image(
                                        bitmap = sigBmp,
                                        contentDescription = "${resolvedArtist.name} signature",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .width(142.dp)
                                            .height(36.dp)
                                            .padding(bottom = 6.dp)
                                    )
                                }
                            }

                            val metaPills = buildList {
                                if (allSongs.isNotEmpty()) add("${allSongs.size} SONGS")
                                if (studioAlbums.isNotEmpty()) add("${studioAlbums.size} ALBUMS")
                                if (epsList.isNotEmpty()) add("${epsList.size} EPs")
                                if (singles.isNotEmpty()) add("${singles.size} SINGLES")
                            }
                            if (metaPills.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                ) {
                                    metaPills.take(4).forEach { badge ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(tokens.palette.surface.copy(alpha = 0.92f))
                                                .border(1.2.dp, tokens.palette.borderColor, CircleShape)
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = badge,
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            // Editorial 3-button Artist Action Row dressed in active BOUNZE! theme
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                // Left: Shuffle 52dp circle
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(tokens.palette.surface)
                                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable(enabled = allSongs.isNotEmpty()) {
                                            val shuffled = allSongs.shuffled()
                                            shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                                        }
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
                                }

                                // Center: Iconic 70dp Play circle in active BOUNZE! accent
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .clip(CircleShape)
                                        .background(tokens.palette.accent)
                                        .border(2.6.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable(enabled = allSongs.isNotEmpty()) {
                                            allSongs.firstOrNull()?.let { onPlayTrack(it, allSongs) }
                                        }
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.onAccent, modifier = Modifier.size(38.dp))
                                }

                                // Right: About / Artist Dossier 52dp circle
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(tokens.palette.surface)
                                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable { showAboutArtistModal = true }
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = "About Artist", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }

                // 2. SLEEK BOUNZE TAB PILLS
                item(key = "artist_tabs") {
                    val tabs = buildList {
                        add("OVERVIEW" to "Overview")
                        add("SONGS" to "Songs (${allSongs.size})")
                        add("DISCOGRAPHY" to "Discography (${allReleases.size})")
                        if (videos.isNotEmpty()) add("VIDEOS" to "Videos (${videos.size})")
                        if (setlists.isNotEmpty()) add("SETLISTS" to "Setlists")
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(tabs) { (id, label) ->
                            val selected = activeTab == id
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) tokens.palette.accent else tokens.palette.surface)
                                    .border(
                                        width = if (selected) 1.8.dp else 1.2.dp,
                                        color = if (selected) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable { activeTab = id }
                                    .padding(horizontal = 15.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) BounzeInkDark else tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                when (activeTab) {
                    "OVERVIEW" -> {
                        // COMPACT LATEST RELEASE SPOTLIGHT
                        if (latestRelease != null) {
                            item(key = "latest_release") {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                                        .clickable { onOpenAlbum(latestRelease) }
                                        .padding(12.dp)
                                ) {
                                    BounzeThemedThumb(
                                        primaryUrl = YouTubeCatalogService.upgradeArtworkUrl(latestRelease.thumbnailUrl, 600),
                                        fallbackUrl = avatarUrl,
                                        size = 82.dp,
                                        cornerRadius = 12.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(BounzeLime)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "LATEST RELEASE",
                                                color = BounzeInkDark,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        Text(
                                            text = latestRelease.title,
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = listOfNotNull(
                                            latestRelease.releaseType.takeIf { it.isNotBlank() },
                                            latestRelease.year.takeIf { it.isNotBlank() },
                                            latestRelease.trackCountHint.takeIf { it > 1 }?.let { "$it songs" }
                                        ).joinToString(" / ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                color = tokens.palette.inkMuted,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = tokens.palette.inkMuted
                                    )
                                }
                            }
                        }

                        // TOP SONGS
                        if (topTracks.isNotEmpty()) {
                            item(key = "top_songs_hdr") {
                                Spacer(modifier = Modifier.height(22.dp))
                                BounzeSectionHeader(
                                    title = "Top Songs",
                                    actionLabel = if (allSongs.size > 6) "SEE ALL" else null,
                                    onAction = if (allSongs.size > 6) { { activeTab = "SONGS" } } else null
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            itemsIndexed(topTracks.take(6), key = { idx, t -> "top_${idx}_${t.videoId}" }) { _, tr ->
                                val safeTr = tr.copy(
                                    artist = tr.artist.trim { it in ", ·•-|" }.ifBlank { resolvedArtist.name }
                                )
                                BounzeCompactTrackRow(
                                    track = safeTr,
                                    fallbackArt = avatarUrl,
                                    onPlay = { onPlayTrack(safeTr, allSongs) },
                                    onMore = { onLongPressTrack(safeTr) }
                                )
                            }
                        }

                        // ALBUMS CAROUSEL
                        if (studioAlbums.isNotEmpty()) {
                            item(key = "albums_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                BounzeSectionHeader(
                                    title = "Albums",
                                    actionLabel = if (studioAlbums.size > 4) "SEE ALL" else null,
                                    onAction = { activeTab = "DISCOGRAPHY" }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(studioAlbums, key = { idx, alb -> "alb_${idx}_${alb.browseId}_${alb.title}" }) { _, alb ->
                                        BounzeReleaseCard(alb, avatarUrl) { onOpenAlbum(alb) }
                                    }
                                }
                            }
                        }

                        // EPs CAROUSEL
                        if (epsList.isNotEmpty()) {
                            item(key = "eps_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                BounzeSectionHeader(
                                    title = "EPs",
                                    actionLabel = if (epsList.size > 4) "SEE ALL" else null,
                                    onAction = { activeTab = "DISCOGRAPHY" }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(epsList, key = { idx, ep -> "ep_${idx}_${ep.browseId}_${ep.title}" }) { _, ep ->
                                        BounzeReleaseCard(ep, avatarUrl) { onOpenAlbum(ep) }
                                    }
                                }
                            }
                        }

                        // SINGLES CAROUSEL
                        if (singles.isNotEmpty()) {
                            item(key = "singles_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                BounzeSectionHeader(
                                    title = "Singles",
                                    actionLabel = if (singles.size > 4) "SEE ALL" else null,
                                    onAction = { activeTab = "DISCOGRAPHY" }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(singles, key = { idx, sng -> "sng_${idx}_${sng.browseId}_${sng.title}" }) { _, sng ->
                                        BounzeReleaseCard(sng, avatarUrl) { onOpenAlbum(sng) }
                                    }
                                }
                            }
                        }

                        // COMPILATIONS & LIVE CAROUSEL
                        if (compilationsAndLive.isNotEmpty()) {
                            item(key = "compilations_live_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                BounzeSectionHeader(
                                    title = "Live & Compilations",
                                    actionLabel = if (compilationsAndLive.size > 4) "SEE ALL" else null,
                                    onAction = { activeTab = "DISCOGRAPHY" }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(compilationsAndLive, key = { idx, cmp -> "cmp_${idx}_${cmp.browseId}_${cmp.title}" }) { _, cmp ->
                                        BounzeReleaseCard(cmp, avatarUrl) { onOpenAlbum(cmp) }
                                    }
                                }
                            }
                        }

                        // MUSIC VIDEOS CAROUSEL
                        if (videos.isNotEmpty()) {
                            item(key = "videos_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                BounzeSectionHeader(
                                    title = "Music Videos",
                                    actionLabel = if (videos.size > 3) "SEE ALL" else null,
                                    onAction = { activeTab = "VIDEOS" }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(videos.take(10), key = { idx, vid -> "vid_${idx}_${vid.videoId}" }) { _, vid ->
                                        Column(
                                            modifier = Modifier
                                                .width(228.dp)
                                                .clickable { onPlayVideo(vid) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                            ) {
                                                AsyncImage(
                                                    model = vid.thumbnailUrl.ifBlank { avatarUrl },
                                                    contentDescription = vid.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(8.dp)
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(BounzeLime)
                                                        .border(1.4.dp, BounzeInkDark, CircleShape)
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play video", tint = BounzeInkDark, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(7.dp))
                                            Text(
                                                text = vid.title,
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }



                        // EDITORIAL ARTIST PROFILE: Top Songs -> Albums -> EPs -> Singles -> Videos -> Similar Artists -> Expandable About Artist

                        // SIMILAR ARTISTS
                        if (related.isNotEmpty()) {
                            item(key = "related_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                BounzeSectionHeader(title = "Similar Artists")
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    itemsIndexed(related.take(12), key = { idx, rel -> "rel_${idx}_${rel.browseId}_${rel.name}" }) { _, rel ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(96.dp)
                                                .clickable {
                                                    if (onOpenRelatedArtist != null) onOpenRelatedArtist(rel)
                                                    else currentArtist = rel
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(92.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.palette.surface2)
                                                    .border(1.6.dp, tokens.palette.borderColor.copy(alpha = 0.50f), CircleShape)
                                            ) {
                                                val relArt = YouTubeCatalogService.upgradeArtworkUrl(rel.thumbnailUrl, 400, portraitFocus = true)
                                                if (relArt.isNotBlank()) {
                                                    AsyncImage(
                                                        model = relArt,
                                                        contentDescription = rel.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = rel.name,
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // APPLE MUSIC-STYLE EXPANDABLE NEO-BRUTALIST ABOUT CARD
                        if (bioText.isNotBlank()) {
                            item(key = "about_artist") {
                                Spacer(modifier = Modifier.height(24.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .padding(end = 3.dp, bottom = 3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 3.dp, y = 3.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(tokens.shadowColor)
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                            .animateContentSize()
                                            .clickable { bioExpanded = !bioExpanded }
                                            .padding(18.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "About ${resolvedArtist.name}",
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(BounzeSky)
                                                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(999.dp))
                                                        .clickable { showAboutArtistModal = true }
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = "PROFILE",
                                                        color = BounzeInkDark,
                                                        fontFamily = tokens.monoFont,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(if (bioExpanded) BounzeLime else tokens.palette.surface2)
                                                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(999.dp))
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = if (bioExpanded) "LESS" else "MORE",
                                                        color = if (bioExpanded) BounzeInkDark else tokens.palette.ink,
                                                        fontFamily = tokens.monoFont,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = bioText,
                                            color = tokens.palette.ink.copy(alpha = 0.84f),
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 14.sp,
                                            lineHeight = 21.5.sp,
                                            maxLines = if (bioExpanded) 60 else 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val metaPairs = buildList {
                                            if (artistOriginResolved.isNotBlank()) add("ORIGIN" to artistOriginResolved)
                                            if (visualIdentity.formedYear.isNotBlank()) add("FORMED" to visualIdentity.formedYear)
                                            if (visualIdentity.label.isNotBlank()) add("LABEL" to visualIdentity.label)
                                        }
                                        if (bioExpanded && metaPairs.isNotEmpty()) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                            ) {
                                                metaPairs.take(3).forEach { (k, v) ->
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(tokens.palette.surface2)
                                                            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                                    ) {
                                                        Text(k, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                                        Text(v, color = tokens.palette.ink, fontFamily = tokens.bodyFont, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                        if (visualIdentity.signatureUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = ensureUncroppedLogoUrl(visualIdentity.signatureUrl),
                                                contentDescription = "${resolvedArtist.name} signature",
                                                contentScale = ContentScale.Fit,
                                                alignment = Alignment.CenterStart,
                                                colorFilter = ColorFilter.tint(tokens.palette.ink),
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .widthIn(max = 170.dp)
                                                    .padding(top = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "SONGS" -> {
                        item(key = "songs_filter") {
                            BounzeFilterPill(
                                value = catalogFilter,
                                placeholder = "Filter ${allSongs.size} songs...",
                                onValueChange = { catalogFilter = it }
                            )
                        }
                        itemsIndexed(filteredSongs, key = { idx, t -> "all_${idx}_${t.videoId}" }) { idx, tr ->
                            BounzeCompactTrackRow(
                                track = tr,
                                fallbackArt = avatarUrl,
                                indexNumber = idx + 1,
                                onPlay = { onPlayTrack(tr, filteredSongs) },
                                onMore = { onLongPressTrack(tr) }
                            )
                        }
                    }

                    "DISCOGRAPHY" -> {
                        item(key = "discog_filter") {
                            BounzeFilterPill(
                                value = catalogFilter,
                                placeholder = "Filter albums, EPs, singles...",
                                onValueChange = { catalogFilter = it }
                            )
                        }
                        itemsIndexed(filteredReleases.chunked(if (isTablet) 4 else 2), key = { idx, chunk -> "row_${idx}_${chunk.firstOrNull()?.browseId.orEmpty()}" }) { _, rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            ) {
                                rowItems.forEach { rel ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        BounzeReleaseCard(
                                            album = rel,
                                            fallbackArt = avatarUrl,
                                            width = 240.dp,
                                            onClick = { onOpenAlbum(rel) }
                                        )
                                    }
                                }
                                repeat((if (isTablet) 4 else 2) - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    "VIDEOS" -> {
                        itemsIndexed(videos, key = { idx, vid -> "allvid_${idx}_${vid.videoId}" }) { _, vid ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayVideo(vid) }
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(124.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                ) {
                                    AsyncImage(
                                        model = vid.thumbnailUrl.ifBlank { avatarUrl },
                                        contentDescription = vid.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vid.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    val dur = formatDurationSec(vid.durationSec)
                                    if (dur.isNotBlank()) {
                                        Text(dur, color = tokens.palette.inkMuted, fontSize = 11.5.sp, fontFamily = tokens.monoFont)
                                    }
                                }
                            }
                        }
                    }

                    "SETLISTS" -> {
                        itemsIndexed(setlists, key = { idx, _ -> "setlist_$idx" }) { _, sl ->
                            val tourName = sl.tourName.orEmpty().ifBlank { "Live Setlist" }
                            val venue = sl.venueName.orEmpty()
                            val date = sl.eventDate.orEmpty()
                            val songs = sl.songs.orEmpty()
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.palette.surface)
                                    .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                Text(tourName, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black)
                                val sub = listOf(venue, date).filter { it.isNotBlank() }.joinToString(" / ")
                                if (sub.isNotBlank()) {
                                    Text(sub, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 11.5.sp)
                                }
                                if (songs.isNotEmpty()) {
                                    Text(
                                        text = songs.take(10).joinToString(" / "),
                                        color = tokens.palette.ink,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FLOATING EDITORIAL TOP BAR (translucent frosted buttons, smoothly reveals title + Play pill on scroll)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(if (headerCollapsed) tokens.palette.surface.copy(alpha = 0.96f) else Color.Transparent)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                BounzeNavCircleBtn(onClick = onBack, fillColor = tokens.palette.surface.copy(alpha = 0.90f)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink)
                }

                AnimatedVisibility(
                    visible = headerCollapsed,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = resolvedArtist.name,
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (headerCollapsed && allSongs.isNotEmpty()) {
                        BounzeNavCircleBtn(
                            onClick = { allSongs.firstOrNull()?.let { onPlayTrack(it, allSongs) } },
                            fillColor = tokens.palette.accent
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.onAccent, modifier = Modifier.size(22.dp))
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(if (isFollowed) tokens.palette.accent else tokens.palette.surface.copy(alpha = 0.92f))
                            .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                            .clickable {
                                isFollowed = !isFollowed
                                followPrefs.edit().putBoolean(followKey, isFollowed).apply()
                            }
                            .padding(horizontal = 13.dp)
                    ) {
                        Icon(
                            imageVector = if (isFollowed) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (isFollowed) tokens.palette.onAccent else tokens.palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isFollowed) "Following" else "Follow",
                            color = if (isFollowed) tokens.palette.onAccent else tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (showAboutArtistModal) {
                BounzeExpandableAboutArtistDialog(
                    artistName = resolvedArtist.name,
                    artistPhotoUrl = heroBannerUrl,
                    signatureUrl = authenticSignatureUrl.orEmpty().ifBlank { visualIdentity.signatureUrl },
                    biography = bioText,
                    originCountry = artistOriginResolved,
                    formedYear = visualIdentity.formedYear,
                    monthlyListeners = "${allSongs.size} SONGS / ${allReleases.size} RELEASES",
                    genres = listOfNotNull(visualIdentity.label.takeIf { it.isNotBlank() }),
                    onDismiss = { showAboutArtistModal = false }
                )
            }
        }
    }
}

@Composable
private fun BounzeFilterPill(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface)
            .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = tokens.palette.inkMuted, fontSize = 13.5.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = tokens.palette.ink, fontSize = 14.sp),
                cursorBrush = SolidColor(tokens.palette.ink),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear",
                tint = tokens.palette.ink,
                modifier = Modifier.size(18.dp).clickable { onValueChange("") }
            )
        }
    }
}

@Composable
fun BounzePerfectedAlbumDetailScreen(
    album: YtAlbumItem,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit = onBack,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onOpenArtist: (YtArtistItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTablet = screenWidthDp >= 780

    var activeAlbumState by remember(album.browseId, album.title) { mutableStateOf(album) }
    val albumHistoryStack = remember(album.browseId, album.title) { androidx.compose.runtime.mutableStateListOf<YtAlbumItem>() }
    val handleBack: () -> Unit = {
        if (albumHistoryStack.isNotEmpty()) {
            activeAlbumState = albumHistoryStack.removeAt(albumHistoryStack.lastIndex)
        } else {
            onBack()
        }
    }
    val openVersionOrSiblingAlbum: (YtAlbumItem) -> Unit = { nextAlb ->
        if (nextAlb.title != activeAlbumState.title || nextAlb.browseId != activeAlbumState.browseId) {
            albumHistoryStack.add(activeAlbumState)
            activeAlbumState = nextAlb
        }
    }

    var details by remember(activeAlbumState.browseId, activeAlbumState.title) { mutableStateOf<YtAlbumDetails?>(null) }
    var loading by remember(activeAlbumState.browseId, activeAlbumState.title) { mutableStateOf(true) }
    var notesExpanded by remember(activeAlbumState.browseId, activeAlbumState.title) { mutableStateOf(false) }
    var richExtras by remember(activeAlbumState.browseId, activeAlbumState.title) {
        mutableStateOf(BounzeRichMetadataAndArtEngine.AlbumRichExtras())
    }
    var appleEditorialAlbum by remember(activeAlbumState.browseId, activeAlbumState.title) {
        mutableStateOf<BounzeAppleEditorialCatalog.Album?>(null)
    }
    var otherVersions by remember(activeAlbumState.browseId, activeAlbumState.title) {
        mutableStateOf<List<YtAlbumItem>>(emptyList())
    }
    var moreByArtist by remember(activeAlbumState.browseId, activeAlbumState.title) {
        mutableStateOf<List<YtAlbumItem>>(emptyList())
    }

    LaunchedEffect(activeAlbumState.browseId, activeAlbumState.title) {
        loading = true
        details = YouTubeCatalogService.fetchAlbumDetails(activeAlbumState)
        loading = false
    }
    LaunchedEffect(activeAlbumState.artist, activeAlbumState.title) {
        richExtras = runCatching {
            BounzeRichMetadataAndArtEngine.fetchAlbumRichExtras(activeAlbumState.artist, activeAlbumState.title)
        }.getOrDefault(BounzeRichMetadataAndArtEngine.AlbumRichExtras())
        appleEditorialAlbum = runCatching {
            BounzeAppleEditorialCatalog.album(name = activeAlbumState.title, artist = activeAlbumState.artist)
        }.getOrNull()
        // Fetch "Other Versions" (Deluxe, Remastered, Expanded, Clean, Live, Bonus) + "More by Artist"
        val cleanBaseTitle = activeAlbumState.title
            .replace(Regex("""(?i)\s*[\(\[](?:deluxe|expanded|remaster\w*|special|bonus|explicit|clean|edition|version|live|acoustic|instrumental|complete|anniversary|tour|collector\w*)[^)\]]*[\)\]]"""), "")
            .replace(Regex("""(?i)\s*[-:]\s*(?:deluxe|expanded|remaster\w*|special|bonus|complete|ep|single).*$"""), "")
            .trim()
        val artistQuery = activeAlbumState.artist.trim()
        if (cleanBaseTitle.length >= 2 && artistQuery.isNotBlank()) {
            val searched = runCatching {
                YouTubeCatalogService.searchAlbums("$artistQuery $cleanBaseTitle", maxItems = 18)
            }.getOrDefault(emptyList()) + runCatching {
                BounzeArchivalDiscographyEngine.searchArchivalAlbumsAndTracks("$artistQuery $cleanBaseTitle").albums
            }.getOrDefault(emptyList())

            val normBase = cleanBaseTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9\\u3040-\\u9fff\\uac00-\\ud7af]"), "")
            val normCur = activeAlbumState.title.lowercase(Locale.US).trim()
            val versions = mutableListOf<YtAlbumItem>()
            val siblings = mutableListOf<YtAlbumItem>()
            val seen = mutableSetOf<String>()
            searched.forEach { cand ->
                val cTitleNorm = cand.title.lowercase(Locale.US).trim()
                if (cTitleNorm == normCur && cand.browseId == activeAlbumState.browseId) return@forEach
                val dedupKey = "${cTitleNorm}|${cand.year}"
                if (!seen.add(dedupKey)) return@forEach
                val cBase = cTitleNorm.replace(Regex("[^a-z0-9\\u3040-\\u9fff\\uac00-\\ud7af]"), "")
                val sameArtist = cand.artist.isBlank() ||
                    cand.artist.contains(artistQuery, ignoreCase = true) ||
                    artistQuery.contains(cand.artist, ignoreCase = true)
                if (!sameArtist) return@forEach
                if (normBase.length >= 3 && (cBase.contains(normBase) || normBase.contains(cBase)) && cTitleNorm != normCur) {
                    versions.add(cand)
                } else if (cTitleNorm != normCur) {
                    siblings.add(cand)
                }
            }
            otherVersions = versions.take(10)
            moreByArtist = siblings.take(12)
        }
    }

    val resolvedAlbum = details?.album ?: activeAlbumState
    val sharpItunesCover by produceState(initialValue = "", key1 = resolvedAlbum.artist, key2 = resolvedAlbum.title) {
        value = runCatching {
            BounzeRichMetadataAndArtEngine.fetchSharpAlbumCoverUrl(resolvedAlbum.artist, resolvedAlbum.title)
        }.getOrDefault("")
    }
    val unifiedAlbumCanvasUrl by produceState(initialValue = "", key1 = resolvedAlbum.artist, key2 = resolvedAlbum.title) {
        value = runCatching {
            BounzeUnifiedCanvasAndSignatureEngine.resolveAlbumCanvas(resolvedAlbum.title, resolvedAlbum.artist)?.url.orEmpty()
        }.getOrDefault("")
    }
    val albumCover = remember(resolvedAlbum.thumbnailUrl, sharpItunesCover, appleEditorialAlbum?.coverUrl) {
        val appleHi = appleEditorialAlbum?.coverUrl.orEmpty()
        val baseHd = YouTubeCatalogService.upgradeArtworkUrl(resolvedAlbum.thumbnailUrl, 1400)
        when {
            appleHi.startsWith("http") -> appleHi
            sharpItunesCover.startsWith("http") -> sharpItunesCover
            else -> baseHd
        }
    }
    val activeMotionCoverUrl = remember(richExtras.animatedCoverUrl, appleEditorialAlbum?.motionUrl, unifiedAlbumCanvasUrl) {
        appleEditorialAlbum?.motionUrl?.takeIf { it.startsWith("http") }
            ?: unifiedAlbumCanvasUrl.takeIf { it.startsWith("http") }
            ?: richExtras.animatedCoverUrl.takeIf { it.startsWith("http") }.orEmpty()
    }

    OrngBackdrop(modifier = Modifier.fillMaxSize()) {
        if (loading && details == null) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    BounzeNavCircleBtn(onClick = onBack, fillColor = tokens.palette.surface) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink)
                    }
                }
                BounzeMascotLoader(
                    label = "LOADING ALBUM",
                    subLabel = album.title,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            return@OrngBackdrop
        }

        val tracks = details?.tracks.orEmpty()
        val classifiedVideos = remember(details?.musicVideos, resolvedAlbum.artist, tracks) {
            OfficialVideoFilter.filterAlbumOfficialVideoSuite(
                items = details?.musicVideos.orEmpty(),
                expectedArtist = resolvedAlbum.artist,
                albumTrackTitles = tracks.map { it.title }
            )
        }
        val videos = remember(classifiedVideos) { classifiedVideos.map { it.item } }
        val editorialNotes = remember(appleEditorialAlbum?.notes, richExtras.editorialNote, details?.description) {
            val appleNote = BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(appleEditorialAlbum?.notes.orEmpty())
            val official = BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(richExtras.editorialNote)
            val fallback = BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(details?.description.orEmpty())
            when {
                appleNote.length >= 25 -> appleNote
                official.length >= 35 -> official
                fallback.length >= 35 -> fallback
                else -> ""
            }
        }
        val recordLabel = "".trim()
        val genreText = "".trim()
        val releaseYear = resolvedAlbum.year.ifBlank { "".take(4) }
        val runtimeStr = remember(tracks) { formatTotalRuntime(tracks) }

        val listState = rememberLazyListState()
        val topBarVisible by remember {
            derivedStateOf {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 320
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = navBarBottom + 150.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. BOUNZE-THEMED APPLE MUSIC ALBUM HERO
                item(key = "album_hero") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = statusTop + 60.dp, bottom = 18.dp, start = 20.dp, end = 20.dp)
                    ) {
                        val coverSize = if (isTablet) 310.dp else 276.dp
                        Box(
                            modifier = Modifier
                                .size(coverSize + 5.dp)
                                .padding(end = 5.dp, bottom = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 5.dp, y = 5.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(tokens.shadowColor)
                            )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(tokens.palette.surface2)
                                .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(20.dp))
                        ) {
                            if (albumCover.isNotBlank()) {
                                AsyncImage(
                                    model = albumCover,
                                    contentDescription = resolvedAlbum.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = tokens.palette.inkMuted,
                                    modifier = Modifier.size(64.dp).align(Alignment.Center)
                                )
                            }
                            if (activeMotionCoverUrl.startsWith("http")) {
                                BounzeAnimatedCanvasPlayer(
                                    hlsUrl = activeMotionCoverUrl,
                                    isPlaying = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = resolvedAlbum.title,
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = if (isTablet) 28.sp else 23.sp,
                            lineHeight = if (isTablet) 33.sp else 28.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.palette.surface)
                                .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.55f), CircleShape)
                                .clickable {
                                    onOpenArtist(
                                        YtArtistItem(
                                            browseId = "",
                                            name = resolvedAlbum.artist,
                                            thumbnailUrl = albumCover
                                        )
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = resolvedAlbum.artist,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val metaLine = buildList {
                            if (genreText.isNotBlank()) add(genreText.uppercase(Locale.US))
                            else add(resolvedAlbum.releaseType.uppercase(Locale.US))
                            if (releaseYear.isNotBlank()) add(releaseYear)
                            add("LOSSLESS")
                        }.joinToString(" | ")

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = metaLine,
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Editorial Release Action Row: [Shuffle 50dp] [PLAY accent pill] [Info/Videos 50dp]
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.borderColor, CircleShape)
                                    .clickable(enabled = tracks.isNotEmpty()) {
                                        val shuffled = tracks.shuffled()
                                        shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                                    }
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = tokens.palette.ink, modifier = Modifier.size(21.dp))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.accent)
                                    .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .clickable(enabled = tracks.isNotEmpty()) {
                                        tracks.firstOrNull()?.let { onPlayTrack(it, tracks) }
                                    }
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.onAccent, modifier = Modifier.size(24.dp))
                                Text("PLAY", color = tokens.palette.onAccent, fontFamily = tokens.monoFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.borderColor, CircleShape)
                                    .clickable {
                                        val firstVid = videos.firstOrNull()
                                        if (firstVid != null) onPlayVideo(firstVid) else notesExpanded = !notesExpanded
                                    }
                            ) {
                                Icon(
                                    imageVector = if (videos.isNotEmpty()) Icons.Rounded.OndemandVideo else Icons.Rounded.Info,
                                    contentDescription = "Videos or Notes",
                                    tint = tokens.palette.ink,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        if (editorialNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = editorialNotes,
                                color = tokens.palette.inkMuted,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                maxLines = if (notesExpanded) 30 else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.surface)
                                    .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .clickable { notesExpanded = !notesExpanded }
                                    .padding(12.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.22f), thickness = 1.dp)
                }

                // 2. NUMBERED TRACKLIST (Always displays Artist Name cleanly below each track title | NEVER repeats the Album Name!)
                itemsIndexed(tracks, key = { idx, tr -> "alb_tr_${idx}_${tr.videoId}" }) { idx, tr ->
                    val trackArtistDisplay = tr.artist
                        .replace(" - Topic", "", ignoreCase = true)
                        .trim { it.isWhitespace() || it == ',' || it == '\u2022' || it == '\u00B7' || it == '|' || it == '-' }
                        .ifBlank { resolvedAlbum.artist }
                    BounzeCompactTrackRow(
                        track = tr.copy(artist = trackArtistDisplay),
                        fallbackArt = albumCover,
                        indexNumber = idx + 1,
                        showArtwork = false,
                        secondaryText = trackArtistDisplay,
                        badgeLabel = if (BounzeAlbumTracklistCompleter.isCdOnlyTrack(tr)) "CD ONLY" else null,
                        onPlay = { onPlayTrack(tr.copy(artist = trackArtistDisplay), tracks) },
                        onMore = { onLongPressTrack(tr.copy(artist = trackArtistDisplay)) }
                    )
                }

                // 3. ALBUM FOOTER
                item(key = "album_footer") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        val summary = listOfNotNull(
                            releaseYear.takeIf { it.isNotBlank() },
                            if (tracks.isNotEmpty()) "${tracks.size} ${if (tracks.size == 1) "song" else "songs"}" else null,
                            runtimeStr.takeIf { it.isNotBlank() }
                        ).joinToString(" | ")
                        if (summary.isNotBlank()) {
                            Text(summary, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 11.5.sp)
                        }
                        if (recordLabel.isNotBlank()) {
                            Text(recordLabel, color = tokens.palette.inkMuted.copy(alpha = 0.78f), fontSize = 11.5.sp)
                        }
                    }
                }

                // 4. OTHER VERSIONS (Deluxe, Expanded, Remastered, Clean, Live, Bonus Editions)
                if (otherVersions.isNotEmpty()) {
                    item(key = "album_other_versions") {
                        Spacer(modifier = Modifier.height(6.dp))
                        BounzeSectionHeader(title = "Other Versions")
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(otherVersions, key = { idx, ver -> "oth_ver_${idx}_${ver.browseId}_${ver.title}" }) { _, ver ->
                                BounzeReleaseCard(
                                    album = ver,
                                    fallbackArt = albumCover,
                                    width = 152.dp,
                                    onClick = { openVersionOrSiblingAlbum(ver) }
                                )
                            }
                        }
                    }
                }

                // 5. MORE BY ARTIST
                if (moreByArtist.isNotEmpty()) {
                    item(key = "album_more_by_artist") {
                        Spacer(modifier = Modifier.height(16.dp))
                        BounzeSectionHeader(title = "More by ${resolvedAlbum.artist}")
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(moreByArtist, key = { idx, sib -> "more_art_${idx}_${sib.browseId}_${sib.title}" }) { _, sib ->
                                BounzeReleaseCard(
                                    album = sib,
                                    fallbackArt = albumCover,
                                    width = 152.dp,
                                    onClick = { openVersionOrSiblingAlbum(sib) }
                                )
                            }
                        }
                    }
                }

                // 6. MUSIC VIDEOS
                if (videos.isNotEmpty()) {
                    item(key = "album_videos") {
                        Spacer(modifier = Modifier.height(6.dp))
                        BounzeSectionHeader(title = "Music Videos")
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(videos.take(10), key = { idx, vid -> "alb_vid_${idx}_${vid.videoId}" }) { _, vid ->
                                Column(
                                    modifier = Modifier
                                        .width(228.dp)
                                        .clickable { onPlayVideo(vid) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    ) {
                                        AsyncImage(
                                            model = vid.thumbnailUrl.ifBlank { albumCover },
                                            contentDescription = vid.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(BounzeLime)
                                                .border(1.4.dp, BounzeInkDark, CircleShape)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play video", tint = BounzeInkDark, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(7.dp))
                                    Text(
                                        text = vid.title,
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FLOATING BOUNZE TOP BAR
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(if (topBarVisible) tokens.palette.surface.copy(alpha = 0.95f) else Color.Transparent)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                BounzeNavCircleBtn(onClick = handleBack, fillColor = BounzeLime) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = BounzeInkDark)
                }
                AnimatedVisibility(
                    visible = topBarVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = resolvedAlbum.title,
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (topBarVisible && tracks.isNotEmpty()) {
                    BounzeNavCircleBtn(
                        onClick = { tracks.firstOrNull()?.let { onPlayTrack(it, tracks) } },
                        fillColor = BounzeLime
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = BounzeInkDark, modifier = Modifier.size(22.dp))
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }
        }
    }
}
