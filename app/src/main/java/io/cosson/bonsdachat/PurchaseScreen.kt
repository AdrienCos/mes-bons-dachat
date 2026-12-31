package io.cosson.bonsdachat

import android.os.SystemClock
import android.view.ViewConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.dropUnlessResumed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseScreen(item: VoucherWithTransactions, onSave: (spentCents: Long) -> Unit, onBack: () -> Unit) {
    // Stays the same after saving, while this screen fades out.
    val balanceCents = remember { item.balanceCents }
    var mode by rememberSaveable { mutableStateOf(PurchaseMode.NEW_BALANCE) }
    val typed = rememberSaveable { mutableStateOf<Long?>(null) }
    var saveRefused by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }

    val check = checkPurchase(mode, typed.value, balanceCents, item.voucher.initialCents)
    val error = (check as? PurchaseCheck.Refused)?.error?.takeIf { saveRefused }
    // The amount spent when the new balance is typed, and the other way round.
    val deducedCents = typed.value?.let { balanceCents - it }?.takeIf { it >= 0 }

    val save = dropUnlessResumed {
        if (check is PurchaseCheck.Accepted) onSave(check.spentCents)
    }

    Scaffold(
        modifier = Modifier.ignoreDoubleTap(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.record_purchase)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                    }
                },
            )
        },
        bottomBar = {
            SaveBar(
                error = error?.message,
                typedAmount = typed,
                text = check.saveText(LocalResources.current),
                onSave = {
                    when (check) {
                        is PurchaseCheck.Refused -> saveRefused = true
                        is PurchaseCheck.Purchase -> save()
                        is PurchaseCheck.EmptiesVoucher, is PurchaseCheck.Correction -> confirming = true
                    }
                },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                PurchaseMode.entries.forEachIndexed { index, choice ->
                    SegmentedButton(
                        selected = mode == choice,
                        onClick = {
                            if (mode != choice) {
                                mode = choice
                                saveRefused = false
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, PurchaseMode.entries.size),
                        icon = {},
                    ) {
                        Text(stringResource(choice.title), textAlign = TextAlign.Center)
                    }
                }
            }
            TypedAmount(stringResource(mode.amountLabel), typed.value, isError = error != null)
            AmountRow(
                label = stringResource(R.string.current_balance),
                amount = formatEuros(balanceCents),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (check is PurchaseCheck.Correction) {
                DeducedAmount(
                    label = stringResource(R.string.correction_of),
                    amount = "+" + formatEuros(-check.spentCents),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                )
            } else {
                DeducedAmount(
                    label = stringResource(if (mode == PurchaseMode.SPENT) R.string.will_be_left else R.string.deduced_spent),
                    amount = amountOrDash(deducedCents),
                    color = MaterialTheme.colorScheme.primaryContainer,
                )
            }
        }
    }

    if (confirming && check is PurchaseCheck.EmptiesVoucher) {
        MarkEmptyDialog(
            balanceCents = balanceCents,
            onConfirm = {
                confirming = false
                save()
            },
            onDismiss = { confirming = false },
        )
    }
    if (confirming && check is PurchaseCheck.Correction) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.correction_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.correction_text,
                        formatEuros(balanceCents),
                        formatEuros(balanceCents - check.spentCents),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        save()
                    },
                ) {
                    Text(stringResource(R.string.correction_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun DeducedAmount(label: String, amount: String, color: Color) {
    Surface(color = color, shape = MaterialTheme.shapes.medium) {
        AmountRow(
            label = label,
            amount = amount,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

/** Ignores the second half of a double tap on the button that opened this screen or changed [key]. */
@Composable
fun Modifier.ignoreDoubleTap(key: Any? = null): Modifier {
    // Not dropUnlessResumed(): it lasts as long as the transition, which could lose the first digits.
    val end = remember(key) { SystemClock.uptimeMillis() + ViewConfiguration.getDoubleTapTimeout() }
    return pointerInput(end) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { if (it.uptimeMillis < end) it.consume() }
            }
        }
    }
}

/** Shows an amount that is typed with a [Numpad]. An empty one is a grey zero. */
@Composable
fun TypedAmount(label: String, cents: Long?, isError: Boolean) {
    Text(
        text = label,
        modifier = Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
    )
    Text(
        text = formatEuros(cents ?: 0),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 72.sp),
        color = when {
            isError -> MaterialTheme.colorScheme.error
            cents == null -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.onSurface
        },
        fontWeight = FontWeight.Bold,
        lineHeight = 1.2.em,
        maxLines = 1,
    )
}

@Composable
fun amountOrDash(cents: Long?): String = cents?.let(::formatEuros) ?: stringResource(R.string.no_amount)

@Composable
fun AmountRow(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = style)
        Text(amount, style = style, fontWeight = FontWeight.Bold)
    }
}
