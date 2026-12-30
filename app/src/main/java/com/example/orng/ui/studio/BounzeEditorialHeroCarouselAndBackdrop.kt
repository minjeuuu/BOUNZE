package com.example.orng.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens

/**
 * Editorial Hero Carousel & Full-Bleed Color-Graded Artist/Album Hero Backdrop
 * built in BOUNZE!'s high-contrast Neo-Editorial Brutalism language.
 */
data class BounzeHeroCarouselSlide(
    val id: String,
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String,
    val accentHex: Long = 0xFFCCFF00,
)

@Composable
fun BounzeEditorialHeroCarousel(
    slides: List<BounzeHeroCarouselSlide>,
    onSelectSlide: (BounzeHeroCarouselSlide) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    if (slides.isEmpty()) return

    LazyRow(
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        itemsIndexed(slides, key = { _, s -> s.id }) { _, slide ->
            val accent = Color(slide.accentHex)
            Box(
                modifier = Modifier
                    .width(276.dp)
                    .height(164.dp)
                    .padding(end = 4.dp, bottom = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent)
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(20.dp)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF121520))
                        .border(2.4.dp, Color(0xFF111114), RoundedCornerShape(20.dp))
                        .clickable { onSelectSlide(slide) },
                ) {
                    if (slide.artworkUrl.isNotBlank()) {
                        AsyncImage(
                            model = slide.artworkUrl,
                            contentDescription = slide.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x33090B10),
                                        Color(0x99090B10),
                                        Color(0xEE090B10),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent)
                                .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = slide.eyebrow.uppercase(),
                                color = Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = slide.title,
                                    color = Color.White,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = slide.subtitle,
                                    color = Color(0xFFD6DBE8),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .border(1.8.dp, Color(0xFF111114), CircleShape),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = Color(0xFF111114), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Bleed Color-Graded Editorial Hero Backdrop for Artist & Album Headers with guaranteed
 * WCAG AA+ bottom scrim readability for white wordmarks and metadata tags.
 */
@Composable
fun BounzeEditorialHeroBackdrop(
    imageUrl: String?,
    tintColor: Color,
    heightDp: Int = 290,
    modifier: Modifier = Modifier,
    overlayContent: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(tintColor),
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x44080A0F),
                        0.45f to tintColor.copy(alpha = 0.25f),
                        0.78f to Color(0xCC0A0C12),
                        1.0f to Color(0xFF0A0C12),
                    ),
                ),
        )
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier = Modifier.fillMaxSize().padding(16.dp),
        ) {
            overlayContent()
        }
    }
}
