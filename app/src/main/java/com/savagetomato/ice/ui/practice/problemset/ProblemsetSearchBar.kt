package com.savagetomato.ice.ui.practice.problemset

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Synchronous problemset search bar backed by Compose UI [TextFieldValue] state.
 *
 * Syncs text changes one-way to [onQueryChange] via [snapshotFlow] so asynchronous
 * StateFlow emissions never overwrite cursor position or IME composition.
 */
@Composable
fun ProblemsetSearchBar(
    isSearchVisible: Boolean,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
    placeholder: String = "Search problems, IDs, or contests",
    onClose: (() -> Unit)? = null
) {
    AnimatedVisibility(
        visible = isSearchVisible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        var textFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
            mutableStateOf(TextFieldValue(initialQuery))
        }
        val focusRequester = remember { FocusRequester() }
        val focusManager = LocalFocusManager.current
        val haptics = LocalIceHaptics.current

        LaunchedEffect(Unit) {
            snapshotFlow { textFieldValue.text }
                .distinctUntilChanged()
                .collect { onQueryChange(it) }
        }

        LaunchedEffect(isSearchVisible, initialQuery) {
            if (!isSearchVisible || (initialQuery.isEmpty() && textFieldValue.text.isNotEmpty())) {
                textFieldValue = TextFieldValue("")
            }
            if (isSearchVisible) {
                try {
                    focusRequester.requestFocus()
                } catch (_: IllegalStateException) {
                    // The search field can detach during a tab transition.
                }
            } else {
                focusManager.clearFocus()
            }
        }

        OutlinedTextField(
            value = textFieldValue,
            onValueChange = { textFieldValue = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            singleLine = true,
            shape = CircleShape,
            placeholder = {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (textFieldValue.text.isNotEmpty() || onClose != null) {
                    IconButton(
                        onClick = {
                            haptics.click()
                            if (textFieldValue.text.isNotEmpty()) {
                                textFieldValue = TextFieldValue("")
                            } else {
                                focusManager.clearFocus()
                                onClose?.invoke()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (textFieldValue.text.isNotEmpty()) {
                                "Clear search"
                            } else {
                                "Close search"
                            },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { focusManager.clearFocus() }
            )
        )
    }
}
