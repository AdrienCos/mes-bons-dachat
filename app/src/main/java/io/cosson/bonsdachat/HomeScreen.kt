package io.cosson.bonsdachat

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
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
    onMarkEmpty: (VoucherWithTransactions) -> Unit,
    onNotUsed: (Long) -> Unit,
    onOpenArchive: () -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .ignoreDoubleTap(state.reminder?.voucher?.id to confirming),
        bottomBar = {
            // All ignore the second half of a double tap on « Enregistrer », which is at the same place.
            when {
                state.reminder != null -> ReminderPanel(
                    item = state.reminder,
                    today = state.today,
                    onRecordPurchase = dropUnlessResumed { onRecordPurchase(state.reminder.voucher.id) },
                    onMarkEmpty = dropUnlessResumed { confirming = true },
                    onNotUsed = dropUnlessResumed { onNotUsed(state.reminder.voucher.id) },
                )
                state.next != null -> BottomButton(
                    text = stringResource(R.string.show_barcode),
                    onClick = dropUnlessResumed { onOpen(state.next.voucher.id) },
                )
                state.expired.isNotEmpty() ->
                    BottomButton(stringResource(R.string.add_voucher), onClick = dropUnlessResumed { choosing = true })
                else -> Column {
                    OutlinedBottomButton(stringResource(R.string.enter_by_hand), dropUnlessResumed(block = onAdd))
                    BottomButton(stringResource(R.string.import_pdf), dropUnlessResumed(block = onImport))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { insets ->
        LazyColumn(Modifier.padding(insets)) {
            if (state.next == null && state.expired.isEmpty()) {
                item { EmptyHome(hasArchive = state.emptyCount > 0) }
            } else {
                item { Header(state.totalCents, onAdd = { choosing = true }) }
            }
            state.next?.let { next ->
                item { NextVoucher(next, state.today, onClick = { onOpen(next.voucher.id) }) }
            }
            if (state.others.isNotEmpty()) {
                item { ListHeader(R.string.home_others_label, R.string.home_expires_on) }
            }
            items(state.others, key = { it.voucher.id }) {
                VoucherRow(it, state.today, onClick = { onOpen(it.voucher.id) })
            }
            if (state.expired.isNotEmpty()) {
                item { ListHeader(R.string.home_expired_label, R.string.home_expired_on) }
            }
            items(state.expired, key = { it.voucher.id }) {
                VoucherRow(it, state.today, onClick = { onOpen(it.voucher.id) })
            }
            if (state.emptyCount > 0) {
                item {
                    ClickableRow(onOpenArchive, chevron = true) {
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

    if (confirming && state.reminder != null) {
        MarkEmptyDialog(
            balanceCents = state.reminder.balanceCents,
            onConfirm = {
                confirming = false
                onMarkEmpty(state.reminder)
            },
            onDismiss = { confirming = false },
        )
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
private fun EmptyHome(hasArchive: Boolean) {
    // Starts where the ticket of the next voucher is.
    Column(Modifier.padding(top = 76.dp)) {
        EmptyTicket(stringResource(if (hasArchive) R.string.home_all_spent else R.string.home_first_voucher))
        SecondaryText(stringResource(R.string.home_how_to_share, stringResource(R.string.app_name)))
        if (hasArchive) HorizontalDivider(Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun ReminderPanel(
    item: VoucherWithTransactions,
    today: LocalDate,
    onRecordPurchase: () -> Unit,
    onMarkEmpty: () -> Unit,
    onNotUsed: () -> Unit,
) {
    val shownOn = item.voucher.shownOn ?: return
    val balance = formatEuros(item.balanceCents)
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(top = 20.dp, bottom = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.reminder_title),
                modifier = Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = when (shownOn) {
                    today -> stringResource(R.string.reminder_today, balance)
                    today.minusDays(1) -> stringResource(R.string.reminder_yesterday, balance)
                    else -> stringResource(R.string.reminder_on, balance, formatDate(shownOn))
                },
                modifier = Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            BottomButton(stringResource(R.string.record_purchase), onRecordPurchase)
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelButton(R.string.mark_empty, onMarkEmpty)
                PanelButton(R.string.reminder_not_used, onNotUsed)
            }
        }
    }
}

@Composable
private fun RowScope.PanelButton(@StringRes text: Int, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.large,
        border = outlinedBorder(),
    ) {
        Text(stringResource(text), textAlign = TextAlign.Center)
    }
}

@Composable
private fun NextVoucher(item: VoucherWithTransactions, today: LocalDate, onClick: () -> Unit) {
    val expiry = item.voucher.expiry
    val soon = item.voucher.expiresSoon(today)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(ticketCorner),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Column {
            Column(Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp)) {
                Text(stringResource(R.string.home_next_label), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = formatEuros(item.balanceCents),
                    autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 88.sp),
                    fontWeight = FontWeight.Bold,
                    lineHeight = 1.em,
                    maxLines = 1,
                )
            }
            TicketLine(MaterialTheme.colorScheme.inversePrimary)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (soon) {
                    ExpiryChip(item.voucher, today, LocalResources.current.daysLeft(today, expiry))
                    Text(formatDate(expiry), style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        text = stringResource(R.string.expires_on, formatDate(expiry)),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun ListHeader(@StringRes start: Int, @StringRes end: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        SecondaryText(stringResource(start))
        SecondaryText(stringResource(end))
    }
}

@Composable
private fun VoucherRow(item: VoucherWithTransactions, today: LocalDate, onClick: () -> Unit) {
    val expired = item.voucher.isExpired(today)
    val date = formatDate(item.voucher.expiry)
    val muted = if (expired) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
    ClickableRow(onClick) {
        Text(
            text = formatEuros(item.balanceCents),
            color = muted,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        if (expired) {
            Text(date, color = muted, style = MaterialTheme.typography.bodyLarge)
        } else {
            ExpiryChip(item.voucher, today, date)
        }
    }
}

@Composable
fun ClickableRow(onClick: () -> Unit, chevron: Boolean = false, content: @Composable FlowRowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        if (chevron) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = null,
                modifier = Modifier.rotate(180f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider()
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
