package io.cosson.bonsdachat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Up to 99999,99 €. */
private const val MAX_DIGITS = 7

/** Adds digits on the right, like a card terminal. An empty amount is null, not zero. */
fun typeDigits(cents: Long?, digits: String): Long? {
    val typed = (cents?.toString().orEmpty() + digits).trimStart('0').ifEmpty { "0" }
    return if (typed.length > MAX_DIGITS) cents else typed.toLong()
}

fun deleteDigit(cents: Long?): Long? = cents?.div(10)?.takeIf { it > 0 }

/** Shows an amount that is typed with a [Numpad], to display while the field has the focus. */
@Composable
fun AmountField(
    cents: Long?,
    label: String,
    error: String?,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    help: String? = null,
) {
    OutlinedTextField(
        value = cents?.let(::formatForInput).orEmpty(),
        onValueChange = {},
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { onFocusChange(it.isFocused) }
            .semantics { liveRegion = LiveRegionMode.Polite },
        // Keeps the system keyboard closed.
        readOnly = true,
        label = { Text(label) },
        suffix = { Text("€") },
        supportingText = (error ?: help)?.let { { Text(it) } },
        isError = error != null,
        singleLine = true,
    )
}

@Composable
fun Numpad(cents: MutableState<Long?>) {
    Column(
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("123", "456", "789").forEach { digits ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                digits.forEach { DigitKey(it.toString(), cents, Modifier.weight(1f)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DigitKey("00", cents, Modifier.weight(1f), description = stringResource(R.string.double_zero))
            DigitKey("0", cents, Modifier.weight(1f))
            Key(onClick = { cents.value = deleteDigit(cents.value) }, Modifier.weight(1f)) {
                Icon(painterResource(R.drawable.ic_backspace), stringResource(R.string.delete_digit))
            }
        }
    }
}

@Composable
private fun DigitKey(digits: String, cents: MutableState<Long?>, modifier: Modifier, description: String = digits) {
    Key(onClick = { cents.value = typeDigits(cents.value, digits) }, modifier) {
        Text(
            text = digits,
            modifier = Modifier.semantics { contentDescription = description },
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

@Composable
private fun Key(onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(52.dp)
            .semantics { role = Role.Button },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
