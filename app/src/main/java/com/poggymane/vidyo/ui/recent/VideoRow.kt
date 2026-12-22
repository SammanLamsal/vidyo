package com.poggymane.vidyo.ui.recent

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.poggymane.vidyo.R
import com.poggymane.vidyo.data.progress.WatchStatus
import com.poggymane.vidyo.data.thumbnail.VideoThumbnailLoader
import com.poggymane.vidyo.ui.components.LongPressMenuBox
import com.poggymane.vidyo.ui.components.LongPressMenuItem

@Composable
fun VideoRow(
    item: VideoItem,
    hasVideosAbove: Boolean,
    thumbnailLoader: VideoThumbnailLoader,
    onClick: () -> Unit,
    onToggleWatched: () -> Unit,
    onMarkAllAboveWatched: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleWatchedLabel = if (item.watchStatus == WatchStatus.Watched) {
        stringResource(R.string.mark_as_unwatched)
    } else {
        stringResource(R.string.mark_as_watched)
    }
    val markAllAboveLabel = stringResource(R.string.mark_all_above_as_watched)
    val menuItems = buildList {
        add(LongPressMenuItem(toggleWatchedLabel, onToggleWatched))
        if (hasVideosAbove) {
            add(LongPressMenuItem(markAllAboveLabel, onMarkAllAboveWatched))
        }
    }

    LongPressMenuBox(onClick = onClick, menuItems = menuItems, modifier = modifier) {
        VideoSummary(item = item, thumbnailLoader = thumbnailLoader)
    }
}

@Composable
private fun VideoSummary(item: VideoItem, thumbnailLoader: VideoThumbnailLoader) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        VideoThumbnail(
            uri = item.video.uri,
            watchStatus = item.watchStatus,
            thumbnailLoader = thumbnailLoader,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = item.video.displayName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            WatchStatusLabel(status = item.watchStatus)
        }
    }
}

@Composable
private fun VideoThumbnail(
    uri: String,
    watchStatus: WatchStatus,
    thumbnailLoader: VideoThumbnailLoader,
) {
    val thumbnail by produceState(initialValue = thumbnailLoader.cached(uri), uri) {
        value = thumbnailLoader.load(uri)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(THUMBNAIL_WIDTH)
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val bitmap = thumbnail
        if (bitmap != null) {
            Image(
                bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (watchStatus is WatchStatus.InProgress) {
            LinearProgressIndicator(
                progress = { watchStatus.watchedFraction },
                gapSize = 0.dp,
                drawStopIndicator = {},
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp),
            )
        }
    }
}

@Composable
private fun WatchStatusLabel(status: WatchStatus) {
    when (status) {
        WatchStatus.Unwatched -> Unit
        is WatchStatus.InProgress -> Text(
            text = stringResource(R.string.watch_status_remaining, status.remainingPercent),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WatchStatus.Watched -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(R.string.watch_status_watched),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private val THUMBNAIL_WIDTH = 112.dp
