package com.poggymane.vidyo.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.poggymane.vidyo.R
import kotlin.math.roundToInt

/** Feedback for the gestures in [PlayerGestureState], drawn over the video. */
@Composable
fun GestureIndicators(gestureState: PlayerGestureState, controlsVisible: Boolean, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        FadingIndicator(value = gestureState.doubleTapSeek, modifier = Modifier.fillMaxSize()) { seek ->
            DoubleTapSeekIndicator(seek)
        }
        FadingIndicator(
            value = gestureState.activeHoldSpeed,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp),
        ) { speed ->
            SpeedIndicator(speed)
        }
        // While the controls are open, the seek bar shows the swipe instead, and the play button is in the way.
        FadingIndicator(
            value = gestureState.swipeSeek.takeUnless { controlsVisible },
            modifier = Modifier.align(Alignment.Center),
        ) { seek ->
            SwipeSeekIndicator(seek)
        }
        FadingIndicator(
            value = gestureState.levelAdjustment,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(start = 32.dp),
        ) { adjustment ->
            LevelIndicator(adjustment)
        }
    }
}

/** Shows [content] while [value] is set, and keeps the last value on screen while fading out. */
@Composable
private fun <T : Any> FadingIndicator(
    value: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = value,
        // Only appearing and disappearing fade; changes to a shown value update it in place.
        contentKey = { it != null },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier,
        label = "FadingIndicator",
    ) { shownValue ->
        if (shownValue != null) content(shownValue)
    }
}

@Composable
private fun DoubleTapSeekIndicator(seek: DoubleTapSeek) {
    val isForward = seek.direction == SeekDirection.Forward
    // The edge facing the middle of the screen is rounded, the outer edge stays flat.
    val shape = if (isForward) {
        RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50)
    } else {
        RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(DOUBLE_TAP_AREA_WIDTH_FRACTION)
                .background(Color.White.copy(alpha = DOUBLE_TAP_AREA_ALPHA), shape),
        ) {
            Icon(
                imageVector = if (isForward) Icons.Filled.FastForward else Icons.Filled.FastRewind,
                contentDescription = stringResource(if (isForward) R.string.player_fast_forward else R.string.player_rewind),
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(R.string.seconds_value, seek.seconds),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun SpeedIndicator(speed: Float) {
    IndicatorPill {
        Icon(
            imageVector = Icons.Filled.FastForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Text(text = formatSpeed(speed), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SwipeSeekIndicator(seek: SwipeSeek) {
    IndicatorPill {
        Text(
            text = stringResource(
                R.string.player_swipe_seek,
                formatPlaybackTime(seek.targetSeconds),
                formatSeekOffset(seek.offsetSeconds),
            ),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun LevelIndicator(adjustment: LevelAdjustment) {
    val (icon, description) = when (adjustment.kind) {
        LevelKind.Volume -> {
            val icon = if (adjustment.fraction > 0f) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff
            icon to stringResource(R.string.player_volume)
        }
        LevelKind.Brightness -> Icons.Filled.BrightnessMedium to stringResource(R.string.player_brightness)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .background(Color.Black.copy(alpha = PILL_ALPHA), CircleShape)
            .padding(horizontal = 8.dp, vertical = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.percent_value, (adjustment.fraction * 100).roundToInt()),
            style = MaterialTheme.typography.labelLarge,
        )
        VerticalLevelBar(fraction = adjustment.fraction)
        Icon(imageVector = icon, contentDescription = description)
    }
}

/** Material 3 has no vertical progress indicator, so this fills a track from the bottom up. */
@Composable
private fun VerticalLevelBar(fraction: Float) {
    val color = LocalContentColor.current
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .size(width = 6.dp, height = 120.dp)
            .background(color.copy(alpha = LEVEL_TRACK_ALPHA), CircleShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(fraction)
                .background(color, CircleShape),
        )
    }
}

@Composable
private fun IndicatorPill(content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .background(Color.Black.copy(alpha = PILL_ALPHA), CircleShape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        content = content,
    )
}

private const val DOUBLE_TAP_AREA_WIDTH_FRACTION = 0.35f
private const val DOUBLE_TAP_AREA_ALPHA = 0.15f
private const val PILL_ALPHA = 0.6f
private const val LEVEL_TRACK_ALPHA = 0.3f
