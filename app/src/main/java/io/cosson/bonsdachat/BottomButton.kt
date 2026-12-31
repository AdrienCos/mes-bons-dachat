package io.cosson.bonsdachat

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun BottomButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .heightIn(min = 64.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Goes above a [BottomButton]. */
@Composable
fun OutlinedBottomButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.large,
        border = outlinedBorder(enabled),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Darker than the default, which is hard to see. */
@Composable
fun outlinedBorder(enabled: Boolean = true): BorderStroke =
    if (enabled) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else ButtonDefaults.outlinedButtonBorder(false)

/** The button [text], below the [error] that refused the last attempt and a numpad for [typedAmount]. */
@Composable
fun SaveBar(
    @StringRes error: Int?,
    typedAmount: MutableState<Long?>?,
    text: String = stringResource(R.string.save),
    onSave: () -> Unit,
) {
    Column {
        error?.let {
            Text(
                text = stringResource(it),
                modifier = Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        typedAmount?.let { Numpad(it) }
        BottomButton(text, onSave)
    }
}
