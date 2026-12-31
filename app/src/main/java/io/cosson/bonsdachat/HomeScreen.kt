package io.cosson.bonsdachat

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.dropUnlessResumed
import java.time.LocalDate

@Composable
fun HomeScreen(
    state: HomeState,
    snackbar: SnackbarHostState,
    onImport: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onRecordPurchase: (Long) -> Unit,
    onNotUsed: (Long) -> Unit,
    onOpenArchive: () -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Ignores the second half of a double tap on « Enregistrer », which is at the same place.
            if (state.next == null) {
                BottomButton(stringResource(R.string.add_voucher), onClick = dropUnlessResumed { choosing = true })
            } else {
                BottomButton(
                    text = stringResource(R.string.show_barcode),
                    onClick = dropUnlessResumed { onOpen(state.next.voucher.id) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { insets ->
        LazyColumn(
            Modifier
                .padding(insets)
                .ignoreDoubleTap(state.reminder?.voucher?.id),
        ) {
            item { Header(state.totalCents, onAdd = { choosing = true }) }
            state.reminder?.let { shown ->
                item {
                    ReminderCard(
                        item = shown,
                        today = state.today,
                        onNotUsed = { onNotUsed(shown.voucher.id) },
                        onRecordPurchase = dropUnlessResumed { onRecordPurchase(shown.voucher.id) },
                    )
                }
            }
            state.next?.let { next ->
                item { NextVoucher(next, state.today, onClick = { onOpen(next.voucher.id) }) }
            }
            if (state.next == null && state.expired.isEmpty()) {
                item { SecondaryText(stringResource(R.string.home_empty)) }
            }
            if (state.others.isNotEmpty()) {
                item { SecondaryText(stringResource(R.string.home_others_label)) }
            }
            items(state.others + state.expired, key = { it.voucher.id }) {
                VoucherRow(it, state.today, onClick = { onOpen(it.voucher.id) })
            }
            if (state.emptyCount > 0) {
                item {
                    ClickableRow(onOpenArchive) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.home_empty_vouchers,
                                state.emptyCount,
                                state.emptyCount,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }

    if (choosing) {
        AddSheet(
            onImport = {
                choosing = false
                onImport()
            },
            onAdd = {
                choosing = false
                onAdd()
            },
            onDismiss = { choosing = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSheet(onImport: () -> Unit, onAdd: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetChoice(R.string.import_pdf, onImport)
        SheetChoice(R.string.enter_by_hand, onAdd)
    }
}

@Composable
private fun SheetChoice(@StringRes text: Int, onClick: () -> Unit) {
    Text(
        text = stringResource(text),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun Header(totalCents: Long, onAdd: () -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = stringResource(R.string.home_total_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = formatEuros(totalCents), style = MaterialTheme.typography.displaySmall)
        }
        TextButton(onClick = onAdd) {
            Text(stringResource(R.string.add), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ReminderCard(
    item: VoucherWithTransactions,
    today: LocalDate,
    onNotUsed: () -> Unit,
    onRecordPurchase: () -> Unit,
) {
    val shownOn = item.voucher.shownOn ?: return
    val balance = formatEuros(item.balanceCents)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = when (shownOn) {
                    today -> stringResource(R.string.reminder_today, balance)
                    today.minusDays(1) -> stringResource(R.string.reminder_yesterday, balance)
                    else -> stringResource(R.string.reminder_on, balance, formatDate(shownOn))
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val button = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                OutlinedButton(
                    onClick = onNotUsed,
                    modifier = button,
                    shape = MaterialTheme.shapes.large,
                    border = outlinedBorder(),
                ) {
                    Text(stringResource(R.string.reminder_not_used), textAlign = TextAlign.Center)
                }
                Button(onClick = onRecordPurchase, modifier = button, shape = MaterialTheme.shapes.large) {
                    Text(stringResource(R.string.reminder_record), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun NextVoucher(item: VoucherWithTransactions, today: LocalDate, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(stringResource(R.string.home_next_label), style = MaterialTheme.typography.titleMedium)
            Text(
                text = formatEuros(item.balanceCents),
                autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 96.sp),
                fontWeight = FontWeight.Bold,
                lineHeight = 1.2.em,
                maxLines = 1,
            )
            ExpiryText(item.voucher, today)
        }
    }
}

@Composable
private fun VoucherRow(item: VoucherWithTransactions, today: LocalDate, onClick: () -> Unit) {
    ClickableRow(onClick) {
        Text(
            text = formatEuros(item.balanceCents),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        ExpiryText(item.voucher, today)
    }
}

@Composable
fun ClickableRow(onClick: () -> Unit, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 66.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
        content = content,
    )
    HorizontalDivider()
}

@Composable
private fun ExpiryText(voucher: Voucher, today: LocalDate) {
    val text = if (voucher.isExpired(today)) R.string.expired_on else R.string.expires_on
    ExpiryChip(voucher, today, stringResource(text, formatDate(voucher.expiry)))
}

/** Shows [text], highlighted when [voucher] is expired or expires soon. */
@Composable
fun ExpiryChip(voucher: Voucher, today: LocalDate, text: String) {
    val background = when {
        voucher.isExpired(today) -> MaterialTheme.colorScheme.errorContainer
        voucher.expiresSoon(today) -> MaterialTheme.colorScheme.tertiaryContainer
        else -> null
    }
    Surface(
        color = background ?: Color.Transparent,
        contentColor = background?.let { contentColorFor(it) } ?: LocalContentColor.current,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = text,
            modifier = if (background == null) Modifier else Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
fun SecondaryText(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 4.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
