package io.cosson.bonsdachat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import java.time.LocalDate

/** Adds a voucher, starting from the PDF [reading] if any, or corrects [original] when there is one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherScreen(
    original: VoucherWithTransactions?,
    reading: VoucherReading?,
    others: List<VoucherWithTransactions>,
    onAdd: (voucher: Voucher, spentCents: Long) -> Unit,
    onUpdate: (Voucher) -> Unit,
    onDelete: (Voucher) -> Unit,
    onBack: () -> Unit,
) {
    val number = rememberTextFieldState((original?.voucher?.number ?: reading?.number).orEmpty())
    val initial = rememberSaveable { mutableStateOf(original?.voucher?.initialCents ?: reading?.initialCents) }
    var expiry by rememberSaveable { mutableStateOf(original?.voucher?.expiry ?: reading?.expiry) }
    val balance = rememberSaveable { mutableStateOf<Long?>(null) }
    var typedAmount by remember { mutableStateOf<MutableState<Long?>?>(null) }
    var refusals by rememberSaveable { mutableIntStateOf(0) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var confirmingNumber by rememberSaveable { mutableStateOf(false) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }

    val spentCents = original?.spentCents ?: 0
    val check = checkVoucher(number.text.toString(), initial.value, expiry, balance.value, alreadySpentCents = spentCents)
    val error = (check as? VoucherCheck.Refused)?.error?.takeIf { refusals > 0 }

    @Composable
    fun errorOf(field: VoucherField) = error?.takeIf { it.field == field }?.let { stringResource(it.message) }

    val refusedField = remember { BringIntoViewRequester() }
    LaunchedEffect(refusals) { refusedField.bringIntoView() }
    fun scrolledTo(field: VoucherField) =
        if (error?.field == field) Modifier.bringIntoViewRequester(refusedField) else Modifier

    val focusManager = LocalFocusManager.current
    val onAmountFocus = { amount: MutableState<Long?>, focused: Boolean ->
        if (focused) typedAmount = amount else if (typedAmount === amount) typedAmount = null
    }
    BackHandler(enabled = typedAmount != null) { focusManager.clearFocus() }

    val save = dropUnlessResumed {
        if (check is VoucherCheck.Accepted) {
            if (original == null) {
                onAdd(
                    Voucher(number = check.number, initialCents = check.initialCents, expiry = check.expiry),
                    check.initialCents - check.balanceCents,
                )
            } else {
                onUpdate(
                    original.voucher.copy(
                        number = check.number,
                        initialCents = check.initialCents,
                        expiry = check.expiry,
                    ),
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .imePadding()
            .ignoreDoubleTap(pickingDate),
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (original == null) R.string.add_voucher else R.string.edit_voucher))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                    }
                },
                actions = {
                    if (original != null) {
                        TextButton(onClick = { confirmingDelete = true }) {
                            Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
            )
        },
        bottomBar = {
            SaveBar(
                error = null,
                typedAmount = typedAmount,
                onSave = {
                    when (check) {
                        is VoucherCheck.Refused -> {
                            focusManager.clearFocus()
                            refusals++
                        }
                        is VoucherCheck.Accepted ->
                            if (check.number != original?.voucher?.number &&
                                (!passesLuhn(check.number) || others.any { it.voucher.number == check.number })
                            ) {
                                confirmingNumber = true
                            } else {
                                save()
                            }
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            reading?.let { ReadingNotice(it) }
            NumberField(number, errorOf(VoucherField.NUMBER), scrolledTo(VoucherField.NUMBER))
            AmountField(
                cents = initial.value,
                label = stringResource(R.string.initial_label),
                error = errorOf(VoucherField.INITIAL),
                onFocusChange = { onAmountFocus(initial, it) },
                modifier = scrolledTo(VoucherField.INITIAL),
            )
            if (spentCents > 0) {
                Text(stringResource(R.string.already_spent, formatEuros(spentCents)))
            }
            DateField(
                date = expiry,
                error = errorOf(VoucherField.EXPIRY),
                onClick = {
                    focusManager.clearFocus()
                    pickingDate = true
                },
                modifier = scrolledTo(VoucherField.EXPIRY),
            )
            if (original == null) {
                AmountField(
                    cents = balance.value,
                    label = stringResource(R.string.balance_label),
                    error = errorOf(VoucherField.BALANCE),
                    onFocusChange = { onAmountFocus(balance, it) },
                    modifier = scrolledTo(VoucherField.BALANCE),
                    help = stringResource(R.string.balance_help),
                )
            }
        }
    }

    if (pickingDate) {
        ExpiryDialog(
            expiry = expiry,
            onPick = {
                expiry = it
                pickingDate = false
            },
            onDismiss = { pickingDate = false },
        )
    }
    if (confirmingNumber && check is VoucherCheck.Accepted) {
        NumberWarning(
            duplicate = others.find { it.voucher.number == check.number },
            suspicious = !passesLuhn(check.number),
            onConfirm = {
                confirmingNumber = false
                save()
            },
            onDismiss = { confirmingNumber = false },
        )
    }
    if (confirmingDelete && original != null) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_text,
                        groupDigits(original.voucher.number),
                        formatEuros(original.balanceCents),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmingDelete = false
                        onDelete(original.voucher)
                    },
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ReadingNotice(reading: VoucherReading) {
    val missing = listOfNotNull(
        R.string.missing_number.takeIf { reading.number == null },
        R.string.missing_initial.takeIf { reading.initialCents == null },
        R.string.missing_expiry.takeIf { reading.expiry == null },
    ).map { stringResource(it) }
    val complete = missing.isEmpty()
    Surface(
        color = if (complete) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (reading.problem == ReadingProblem.NUMBERS_DIFFER) Text(stringResource(R.string.numbers_differ))
            Text(
                when {
                    reading.problem == ReadingProblem.CANNOT_OPEN -> stringResource(R.string.pdf_cannot_open)
                    complete -> stringResource(R.string.pdf_read)
                    missing.size == 3 && reading.problem == null -> stringResource(R.string.pdf_nothing_read)
                    else -> stringResource(R.string.pdf_partly_read, missing.joinToString())
                },
            )
        }
    }
}

@Composable
private fun NumberField(number: TextFieldState, error: String?, modifier: Modifier) {
    val digits = number.text.count(Char::isDigit)
    val count = if (digits > 0) pluralStringResource(R.plurals.digit_count, digits, digits) else null
    OutlinedTextField(
        state = number,
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.number_label)) },
        supportingText = (error ?: count)?.let { { Text(it) } },
        isError = error != null,
        inputTransformation = RemoveSpaces,
        outputTransformation = GroupDigits,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
    )
}

@Composable
private fun DateField(date: LocalDate?, error: String?, onClick: () -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = date?.let(::formatDate).orEmpty(),
        onValueChange = {},
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(onClick) {
                // A text field ignores clickable. The initial pass gets the tap before the field takes the focus.
                awaitEachGesture {
                    awaitFirstDown(pass = PointerEventPass.Initial).consume()
                    if (waitForUpOrCancellation(PointerEventPass.Initial) != null) onClick()
                }
            },
        readOnly = true,
        label = { Text(stringResource(R.string.expiry_label)) },
        trailingIcon = { Icon(painterResource(R.drawable.ic_calendar), contentDescription = null) },
        supportingText = error?.let { { Text(it) } },
        isError = error != null,
        singleLine = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpiryDialog(expiry: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDate = expiry, initialDisplayMode = DisplayMode.Input)
    val picked = state.getSelectedDate()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { picked?.let(onPick) }, enabled = picked != null) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        DatePicker(state)
    }
}

@Composable
private fun NumberWarning(
    duplicate: VoucherWithTransactions?,
    suspicious: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (duplicate != null) R.string.duplicate_title else R.string.suspicious_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                duplicate?.let {
                    Text(
                        stringResource(
                            R.string.duplicate_text,
                            formatEuros(it.balanceCents),
                            formatDate(it.voucher.expiry),
                        ),
                    )
                }
                if (suspicious) Text(stringResource(R.string.suspicious_text))
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.save_anyway)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.fix_number)) } },
    )
}
