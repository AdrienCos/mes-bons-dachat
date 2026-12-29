package io.cosson.bonsdachat

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@Composable
fun ArchiveScreen(vouchers: List<VoucherWithTransactions>, onOpen: (Long) -> Unit, onBack: () -> Unit) {
    Scaffold(
        modifier = Modifier.ignoreDoubleTap(),
        topBar = { BackTopBar(stringResource(R.string.archive_title), onBack) },
    ) { insets ->
        LazyColumn(Modifier.padding(insets)) {
            if (vouchers.isEmpty()) {
                item { SecondaryText(stringResource(R.string.archive_empty)) }
            }
            items(vouchers, key = { it.voucher.id }) { item ->
                ClickableRow(onClick = { onOpen(item.voucher.id) }) {
                    Text(
                        text = stringResource(R.string.archive_voucher, formatEuros(item.voucher.initialCents)),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    item.history.firstOrNull()?.let {
                        Text(
                            text = stringResource(R.string.emptied_on, formatDate(it.date)),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}
