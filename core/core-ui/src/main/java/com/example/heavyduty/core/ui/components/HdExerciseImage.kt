package com.example.heavyduty.core.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import coil3.compose.AsyncImage
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.heavyduty.core.common.R
import com.example.heavyduty.core.domain.model.Exercise
import com.example.heavyduty.core.domain.model.displayName

/** Test tag of the icon drawn when an exercise has no media or its media failed to load. */
const val EXERCISE_MEDIA_FALLBACK_TAG = "exercise_media_fallback"

/** Where the catalog's images and animations come from; the dataset's terms require the credit. */
const val EXERCISE_MEDIA_CREDIT_URL = "https://gymvisual.com/"

/** Whether the exercise shows catalog media (© Gym visual), and so must carry the credit. */
val Exercise.hasCatalogMedia: Boolean
    get() = !isCustom && (gifUrl.isNotBlank() || imageUrl.isNotBlank())

/**
 * The one way the app draws catalog media (images and GIFs, © Gym visual): the picture at
 * [url], or a placeholder icon when there is none or it can't be loaded (offline, host down).
 * Callers own the frame (size, shape, background); this fills it.
 *
 * @param animated play a GIF instead of showing its first frame.
 * @param placeholderMemoryCacheKey an already-loaded image to show while [url] loads.
 * @param fallbackIconSize a fixed size for the placeholder icon; unspecified, it fills the
 *   frame inside [fallbackPadding].
 */
@Composable
fun HdExerciseMedia(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    animated: Boolean = false,
    placeholderMemoryCacheKey: String? = null,
    fallbackTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    fallbackPadding: Dp = 0.dp,
    fallbackIconSize: Dp = Dp.Unspecified
) {
    val context = LocalContext.current
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (url.isBlank() || failed) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = contentDescription,
                tint = fallbackTint,
                modifier = Modifier
                    .then(if (fallbackIconSize.isSpecified) Modifier.size(fallbackIconSize) else Modifier.fillMaxSize())
                    .padding(fallbackPadding)
                    .testTag(EXERCISE_MEDIA_FALLBACK_TAG)
            )
        } else {
            val request = remember(url, animated, placeholderMemoryCacheKey) {
                ImageRequest.Builder(context)
                    .data(url)
                    .placeholderMemoryCacheKey(placeholderMemoryCacheKey)
                    .apply {
                        if (animated) {
                            decoderFactory(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) AnimatedImageDecoder.Factory() else GifDecoder.Factory()
                            )
                            crossfade(true)
                        }
                    }
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * The credit the catalog media must carry wherever it is shown large:
 * "© Gym visual — gymvisual.com", with the site as a link.
 */
@Composable
fun HdExerciseMediaCredit(modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start) {
    val credit = stringResource(R.string.exercise_media_credit)
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(credit, linkColor) {
        buildAnnotatedString {
            append(credit)
            append(" ")
            withLink(LinkAnnotation.Url(EXERCISE_MEDIA_CREDIT_URL, TextLinkStyles(SpanStyle(color = linkColor)))) {
                append("gymvisual.com")
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
        modifier = modifier
    )
}

/**
 * Square exercise thumbnail: the still image when there is one, else the first frame of the
 * demo GIF, else a placeholder icon. The catalog images are drawn on white, so the tile keeps
 * a white background to avoid a dark frame around the figure.
 */
@Composable
fun HdExerciseThumbnail(exercise: Exercise?, size: Dp, modifier: Modifier = Modifier) {
    val url = exercise?.imageUrl?.ifBlank { exercise.gifUrl }.orEmpty()
    HdExerciseMedia(
        url = url,
        contentDescription = exercise?.displayName,
        fallbackPadding = size / 5,
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.small)
            .background(if (url.isNotBlank()) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest)
    )
}

/** The exercise's animated demo (GIF), falling back to the still image. */
@Composable
fun HdExerciseAnimation(exercise: Exercise, modifier: Modifier = Modifier) {
    HdExerciseMedia(
        url = exercise.gifUrl.ifBlank { exercise.imageUrl },
        contentDescription = exercise.displayName,
        animated = true,
        fallbackTint = Color.Gray,
        fallbackIconSize = 48.dp,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White)
    )
}
