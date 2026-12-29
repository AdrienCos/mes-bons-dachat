package io.cosson.bonsdachat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun HistoryScreen(
    item: VoucherWithTransactions,
    onEdit: () -> Unit,
    onOpen: (transactionId: Long) -> Unit,
    onDelete: (VoucherTransaction) -> Unit,
    onBack: () -> Unit,
) {
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        // Also when the dialog closes, above another row.
        modifier = Modifier.ignoreDoubleTap(deletingId),
        topBar = {
            BackTopBar(stringResource(R.string.history), onBack) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
            }
        },
    ) { insets ->
        LazyColumn(Modifier.padding(insets)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    AmountRow(stringResource(R.string.initial_label), formatEuros(item.voucher.initialCents))
                    AmountRow(stringResource(R.string.balance_left), formatEuros(item.balanceCents))
                }
                HorizontalDivider()
            }
            if (item.transactions.isEmpty()) {
                item { SecondaryText(stringResource(R.string.history_empty)) }
            }
            items(item.history, key = { it.id }) {
                TransactionRow(it, onClick = { if (it.isCorrection) deletingId = it.id else onOpen(it.id) })
            }
        }
    }

    item.transactions.find { it.id == deletingId }?.let { transaction ->
        DeleteTransactionDialog(
            item = item,
            transaction = transaction,
            onConfirm = {
                deletingId = null
                onDelete(transaction)
            },
            onDismiss = { deletingId = null },
        )
    }
}

@Composable
private fun TransactionRow(transaction: VoucherTransaction, onClick: () -> Unit) {
    val amount = formatEuros(-transaction.spentCents)
    ClickableRow(onClick) {
        Text(
            text = stringResource(
                if (transaction.isCorrection) R.string.correction_on else R.string.purchase_on,
                formatDate(transaction.date),
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = if (transaction.isCorrection) "+$amount" else amount,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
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
                text = error?.let { stringResource(it.message) } ?: stringResource(
                    R.string.delete_transaction_text,
                    formatEuros(item.balanceCents),
                    formatEuros(item.balanceWith(transaction, 0)),
                ),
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
