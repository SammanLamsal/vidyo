package com.poggymane.vidyo.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poggymane.vidyo.R
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import kotlin.math.roundToInt

@Composable
fun GeneralSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: GeneralSettingsViewModel = viewModel(factory = GeneralSettingsViewModel.Factory),
) {
    val watchedThresholdPercent by viewModel.watchedThresholdPercent.collectAsStateWithLifecycle()

    SettingsPage(title = stringResource(R.string.settings_general), onNavigateBack = onNavigateBack) {
        watchedThresholdPercent?.let { percent ->
            WatchedThresholdSetting(
                savedPercent = percent,
                onPercentChange = viewModel::setWatchedThresholdPercent,
            )
        }
    }
}

@Composable
private fun WatchedThresholdSetting(savedPercent: Int, onPercentChange: (Int) -> Unit) {
    val range = PreferencesRepository.WATCHED_THRESHOLD_RANGE
    var sliderValue by remember(savedPercent) { mutableFloatStateOf(savedPercent.toFloat()) }

    SliderSetting(
        title = stringResource(R.string.settings_watched_threshold_title),
        valueText = stringResource(R.string.percent_value, sliderValue.roundToInt()),
        summary = stringResource(R.string.settings_watched_threshold_summary),
        value = sliderValue,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { onPercentChange(sliderValue.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        // One stop per whole percent.
        steps = range.last - range.first - 1,
    )
}
