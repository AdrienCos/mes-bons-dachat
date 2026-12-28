package io.cosson.bonsdachat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed

/** Changes the amount of a purchase, or deletes it. */
@Composable
fun TransactionScreen(
    item: VoucherWithTransactions,
    transaction: VoucherTransaction,
    onSave: (spentCents: Long) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val typed = rememberSaveable { mutableStateOf<Long?>(transaction.spentCents) }
    var saveRefused by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    val error = checkNewAmount(item, transaction, typed.value)
    val shownError = error?.takeIf { saveRefused }

    Scaffold(
        modifier = Modifier.ignoreDoubleTap(),
        topBar = {
            BackTopBar(stringResource(R.string.edit_purchase), onBack) {
                TextButton(onClick = { deleting = true }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        bottomBar = {
            SaveBar(
                error = shownError?.message,
                typedAmount = typed,
                onSave = dropUnlessResumed {
                    val spentCents = typed.value
                    if (error == null && spentCents != null) onSave(spentCents) else saveRefused = true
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
            TypedAmount(
                label = stringResource(R.string.spent_on, formatDate(transaction.date)),
                cents = typed.value,
                isError = shownError != null,
            )
            AmountRow(
                label = stringResource(R.string.new_balance),
                amount = amountOrDash(typed.value?.let { item.balanceWith(transaction, it) }?.takeIf { it >= 0 }),
            )
        }
    }

    if (deleting) {
        DeleteTransactionDialog(
            item = item,
            transaction = transaction,
            onConfirm = dropUnlessResumed {
                deleting = false
                onDelete()
            },
            onDismiss = { deleting = false },
        )
    }
}
