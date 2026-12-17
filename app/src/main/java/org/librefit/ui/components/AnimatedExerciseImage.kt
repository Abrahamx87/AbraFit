/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import org.librefit.R

/**
 * AbraFit: plays the exercise images (start → end position) in a loop with a crossfade,
 * so they look like a simple animation.
 */
@Composable
fun AnimatedExerciseImage(
    images: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    frameMillis: Long = 1100,
    fadeMillis: Int = 550,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var index by remember(images) { mutableIntStateOf(0) }

    LaunchedEffect(images, animate) {
        while (animate && images.size > 1) {
            delay(frameMillis)
            index = (index + 1) % images.size
        }
    }

    // Subtle push-in on the end position so the movement reads better
    val scale by animateFloatAsState(
        targetValue = if (index % 2 == 1) 1.05f else 1f,
        animationSpec = tween(frameMillis.toInt(), easing = FastOutSlowInEasing),
        label = "exercise_scale"
    )

    Box(modifier = modifier) {
        Crossfade(
            targetState = images.getOrNull(index),
            animationSpec = tween(fadeMillis),
            label = "exercise_animation"
        ) { model ->
            AsyncImage(
                model = model?.let { "file:///android_asset/$it" },
                fallback = painterResource(R.drawable.no_image),
                contentDescription = contentDescription,
                contentScale = contentScale,
                filterQuality = FilterQuality.High,
                colorFilter = if (model == null) ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant) else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { scaleX = scale; scaleY = scale }
            )
        }
    }
}
