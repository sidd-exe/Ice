package com.savagetomato.ice.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberControlledRangeSliderState(
    value: ClosedFloatingPointRange<Float>,
    bounds: ClosedFloatingPointRange<Float>,
): RangeSliderState {
    val state = remember(bounds) { RangeSliderState(value.start, value.endInclusive, 0, bounds) }
    if (value.start > state.endValue) {
        state.endValue = value.endInclusive
        state.startValue = value.start
    } else {
        state.startValue = value.start
        state.endValue = value.endInclusive
    }
    return state
}
