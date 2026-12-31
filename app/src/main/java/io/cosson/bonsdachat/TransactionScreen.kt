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
import kotlin.math.absoluteValue

/** Changes the amount of a purchase or a correction, or deletes it. */
@Composable
fun TransactionScreen(
    item: VoucherWithTransactions,
    transaction: VoucherTransaction,
    onSave: (spentCents: Long) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val typed = rememberSaveable { mutableStateOf<Long?>(transaction.spentCents.absoluteValue) }
    var saveRefused by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    // A correction is typed without its sign.
    val spentCents = typed.value?.let { if (transaction.isCorrection) -it else it }
    val error = checkNewAmount(item, transaction, spentCents)
    val shownError = error?.takeIf { saveRefused }

    Scaffold(
        modifier = Modifier.ignoreDoubleTap(),
        topBar = {
            val title = if (transaction.isCorrection) R.string.edit_correction else R.string.edit_purchase
            BackTopBar(stringResource(title), onBack) {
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
                label = stringResource(
                    if (transaction.isCorrection) R.string.correction_on else R.string.spent_on,
                    formatDate(transaction.date),
                ),
                cents = typed.value,
                isError = shownError != null,
            )
            AmountRow(
                label = stringResource(R.string.new_balance),
                amount = amountOrDash(spentCents?.let { item.balanceWith(transaction, it) }?.takeIf { it >= 0 }),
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
