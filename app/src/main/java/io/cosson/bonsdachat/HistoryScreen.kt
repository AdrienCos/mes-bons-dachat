package io.cosson.bonsdachat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun HistoryScreen(
    item: VoucherWithTransactions,
    onEdit: () -> Unit,
    onOpen: (transactionId: Long) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.ignoreDoubleTap(),
        topBar = {
            BackTopBar(stringResource(R.string.history), onBack) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
            }
        },
    ) { insets ->
        LazyColumn(Modifier.padding(insets)) {
            item {
                BalanceHeader(item.balanceCents, item.voucher.initialCents)
                HorizontalDivider()
            }
            if (item.transactions.isEmpty()) {
                item { SecondaryText(stringResource(R.string.history_empty)) }
            }
            items(item.historyWithBalances, key = { (transaction) -> transaction.id }) { (transaction, balanceCents) ->
                TransactionRow(transaction, balanceCents, onClick = { onOpen(transaction.id) })
            }
        }
    }
}

@Composable
private fun BalanceHeader(balanceCents: Long, initialCents: Long) {
    Column(Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 20.dp)) {
        Text(
            text = formatEuros(balanceCents),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.history_initial, formatEuros(initialCents)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { balanceCents.toFloat() / initialCents },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(8.dp),
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun TransactionRow(transaction: VoucherTransaction, balanceCents: Long, onClick: () -> Unit) {
    ClickableRow(onClick, chevron = true) {
        Column {
            Text(
                text = stringResource(if (transaction.isCorrection) R.string.correction else R.string.purchase),
                style = MaterialTheme.typography.bodyLarge,
            )
            RowDetail(formatDate(transaction.date))
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatChange(-transaction.spentCents),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            RowDetail(stringResource(R.string.history_balance, formatEuros(balanceCents)))
        }
    }
}

@Composable
private fun RowDetail(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Asks for a confirmation, or says why [transaction] cannot be deleted. */
@Composable
fun DeleteTransactionDialog(
    item: VoucherWithTransactions,
    transaction: VoucherTransaction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val error = checkDeletion(item, transaction)
    val title = when {
        error != null -> R.string.cannot_delete_title
        transaction.isCorrection -> R.string.delete_correction_title
        else -> R.string.delete_purchase_title
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.ignoreDoubleTap(),
        title = { Text(stringResource(title)) },
        text = {
            Text(
                text = if (error != null) {
                    stringResource(
                        if (transaction.isCorrection) R.string.delete_purchase_first else R.string.delete_correction_first,
                        stringResource(error.message),
                    )
                } else {
                    stringResource(
                        R.string.delete_transaction_text,
                        formatEuros(item.balanceCents),
                        formatEuros(item.balanceWith(transaction, 0)),
                    )
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = {
            if (error == null) {
                TextButton(onClick = onConfirm) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
            }
        },
        dismissButton = {
            if (error == null) TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
