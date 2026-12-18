package com.poggymane.vidyo.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poggymane.vidyo.R
import com.poggymane.vidyo.data.preferences.PlayerGestureSettings
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import com.poggymane.vidyo.data.preferences.VerticalSwipeAction
import com.poggymane.vidyo.ui.player.formatSpeed
import kotlin.math.roundToInt

@Composable
fun PlayerSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: PlayerSettingsViewModel = viewModel(factory = PlayerSettingsViewModel.Factory),
) {
    val gestureSettings by viewModel.gestureSettings.collectAsStateWithLifecycle()

    SettingsPage(title = stringResource(R.string.settings_player), onNavigateBack = onNavigateBack) {
        gestureSettings?.let { settings ->
            PlayerGestureSettingsSection(
                settings = settings,
                onDoubleTapSeekChange = viewModel::setDoubleTapSeekSeconds,
                onHoldToSpeedUpEnabledChange = viewModel::setHoldToSpeedUpEnabled,
                onHoldSpeedChange = viewModel::setHoldSpeed,
                onSwipeToSeekEnabledChange = viewModel::setSwipeToSeekEnabled,
                onSwipeSeekDistanceChange = viewModel::setSwipeSeekSecondsPerScreenWidth,
                onVerticalSwipeActionChange = viewModel::setVerticalSwipeAction,
            )
        }
    }
}

@Composable
private fun PlayerGestureSettingsSection(
    settings: PlayerGestureSettings,
    onDoubleTapSeekChange: (seconds: Int) -> Unit,
    onHoldToSpeedUpEnabledChange: (Boolean) -> Unit,
    onHoldSpeedChange: (Float) -> Unit,
    onSwipeToSeekEnabledChange: (Boolean) -> Unit,
    onSwipeSeekDistanceChange: (seconds: Int) -> Unit,
    onVerticalSwipeActionChange: (VerticalSwipeAction) -> Unit,
) {
    SectionHeading(stringResource(R.string.settings_section_gestures))
    SecondsSliderSetting(
        title = stringResource(R.string.settings_double_tap_seek_title),
        summary = stringResource(R.string.settings_double_tap_seek_summary),
        savedSeconds = settings.doubleTapSeekSeconds,
        range = PreferencesRepository.DOUBLE_TAP_SEEK_RANGE,
        step = PreferencesRepository.DOUBLE_TAP_SEEK_STEP,
        onSecondsChange = onDoubleTapSeekChange,
    )
    SwitchSetting(
        title = stringResource(R.string.settings_hold_to_speed_up_title),
        summary = stringResource(R.string.settings_hold_to_speed_up_summary),
        checked = settings.holdToSpeedUpEnabled,
        onCheckedChange = onHoldToSpeedUpEnabledChange,
    )
    HoldSpeedSetting(
        savedSpeed = settings.holdSpeed,
        enabled = settings.holdToSpeedUpEnabled,
        onSpeedChange = onHoldSpeedChange,
    )
    SwitchSetting(
        title = stringResource(R.string.settings_swipe_to_seek_title),
        summary = stringResource(R.string.settings_swipe_to_seek_summary),
        checked = settings.swipeToSeekEnabled,
        onCheckedChange = onSwipeToSeekEnabledChange,
    )
    SecondsSliderSetting(
        title = stringResource(R.string.settings_swipe_seek_distance_title),
        summary = stringResource(R.string.settings_swipe_seek_distance_summary),
        savedSeconds = settings.swipeSeekSecondsPerScreenWidth,
        range = PreferencesRepository.SWIPE_SEEK_DISTANCE_RANGE,
        step = PreferencesRepository.SWIPE_SEEK_DISTANCE_STEP,
        enabled = settings.swipeToSeekEnabled,
        onSecondsChange = onSwipeSeekDistanceChange,
    )
    VerticalSwipeSetting(
        selectedAction = settings.verticalSwipeAction,
        onActionChange = onVerticalSwipeActionChange,
    )
}

@Composable
private fun HoldSpeedSetting(savedSpeed: Float, enabled: Boolean, onSpeedChange: (Float) -> Unit) {
    val range = PreferencesRepository.HOLD_SPEED_RANGE
    val stopCount = ((range.endInclusive - range.start) / PreferencesRepository.HOLD_SPEED_STEP).roundToInt()
    var sliderValue by remember(savedSpeed) { mutableFloatStateOf(savedSpeed) }

    SliderSetting(
        title = stringResource(R.string.settings_hold_speed_title),
        valueText = formatSpeed(sliderValue),
        summary = null,
        value = sliderValue,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { onSpeedChange(sliderValue) },
        valueRange = range,
        steps = stopCount - 1,
        enabled = enabled,
    )
}

@Composable
private fun SecondsSliderSetting(
    title: String,
    summary: String,
    savedSeconds: Int,
    range: IntRange,
    step: Int,
    onSecondsChange: (Int) -> Unit,
    enabled: Boolean = true,
) {
    val stopCount = (range.last - range.first) / step
    var sliderValue by remember(savedSeconds) { mutableFloatStateOf(savedSeconds.toFloat()) }

    SliderSetting(
        title = title,
        valueText = stringResource(R.string.seconds_value, sliderValue.roundToInt()),
        summary = summary,
        value = sliderValue,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { onSecondsChange(sliderValue.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = stopCount - 1,
        enabled = enabled,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VerticalSwipeSetting(
    selectedAction: VerticalSwipeAction,
    onActionChange: (VerticalSwipeAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        OutlinedTextField(
            value = verticalSwipeActionLabel(selectedAction),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.settings_vertical_swipe_title)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            supportingText = verticalSwipeActionSummary(selectedAction)?.let { summary -> { Text(summary) } },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            VerticalSwipeAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(verticalSwipeActionLabel(action)) },
                    onClick = {
                        onActionChange(action)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** Extra detail for options whose label alone doesn't say enough. */
@Composable
private fun verticalSwipeActionSummary(action: VerticalSwipeAction): String? =
    if (action == VerticalSwipeAction.Split) stringResource(R.string.vertical_swipe_split_summary) else null

@Composable
private fun verticalSwipeActionLabel(action: VerticalSwipeAction): String = stringResource(
    when (action) {
        VerticalSwipeAction.Off -> R.string.vertical_swipe_off
        VerticalSwipeAction.Volume -> R.string.vertical_swipe_volume
        VerticalSwipeAction.Brightness -> R.string.vertical_swipe_brightness
        VerticalSwipeAction.Split -> R.string.vertical_swipe_split
    },
)
