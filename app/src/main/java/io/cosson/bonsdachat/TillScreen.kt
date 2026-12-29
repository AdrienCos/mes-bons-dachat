package io.cosson.bonsdachat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.dropUnlessResumed

@Composable
fun TillScreen(
    item: VoucherWithTransactions,
    hasPdf: Boolean,
    onShown: () -> Unit,
    onEdit: () -> Unit,
    onOpenPdf: () -> Unit,
    onOpenHistory: () -> Unit,
    onRecordPurchase: () -> Unit,
    onMarkEmpty: () -> Unit,
    onBack: () -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }

    BarcodeShownEffect(onShown)
    WhiteScreen(
        title = "",
        onBack = onBack,
        actions = { TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) } },
        bottomBar = {
            // Both ignore the second half of a double tap on the home screen.
            Column {
                OutlinedButton(
                    onClick = dropUnlessResumed(block = onRecordPurchase),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 64.dp),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(stringResource(R.string.record_purchase), style = MaterialTheme.typography.titleMedium)
                }
                BottomButton(
                    text = stringResource(R.string.mark_empty),
                    onClick = dropUnlessResumed { confirming = true },
                    // Its history can empty the voucher.
                    enabled = item.balanceCents > 0,
                )
            }
        },
    ) { insets ->
        Column(
            modifier = Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Barcode(item.voucher.number)
            Text(
                text = item.voucher.number.chunked(4).joinToString(" "),
                modifier = Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.balance_left), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = formatEuros(item.balanceCents),
                    autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 72.sp),
                    fontWeight = FontWeight.Bold,
                    lineHeight = 1.2.em,
                    maxLines = 1,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = dropUnlessResumed(block = onOpenHistory)) {
                    Text(stringResource(R.string.history))
                }
                if (hasPdf) {
                    OutlinedButton(onClick = onOpenPdf) { Text(stringResource(R.string.open_pdf)) }
                }
            }
        }
    }

    if (confirming) {
        MarkEmptyDialog(
            balanceCents = item.balanceCents,
            onConfirm = dropUnlessResumed {
                confirming = false
                onMarkEmpty()
            },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
fun MarkEmptyDialog(balanceCents: Long, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mark_empty_title)) },
        text = {
            Text(
                text = stringResource(R.string.mark_empty_text, formatEuros(balanceCents)),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.mark_empty_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
