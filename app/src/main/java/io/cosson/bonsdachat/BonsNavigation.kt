package io.cosson.bonsdachat

import android.graphics.Bitmap
import android.net.Uri
import android.view.Window
import android.view.WindowManager.LayoutParams
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
private object HomeRoute

@Serializable
private data class TillRoute(val id: Long)

@Serializable
private data class PurchaseRoute(val id: Long)

@Serializable
private data class HistoryRoute(val id: Long)

@Serializable
private data class TransactionRoute(val voucherId: Long, val id: Long)

@Serializable
private object ArchiveRoute

@Serializable
private data class PdfRoute(val id: Long)

@Serializable
private data class ImportRoute(val uri: String)

/** The fields after [id] hold what was read in a PDF, so that they survive the end of the process. */
@Serializable
private data class VoucherRoute(
    val id: Long? = null,
    val fromPdf: Boolean = false,
    val number: String? = null,
    val initialCents: Long? = null,
    val expiry: String? = null,
    val problem: ReadingProblem? = null,
) {
    constructor(reading: VoucherReading) : this(
        fromPdf = true,
        number = reading.number,
        initialCents = reading.initialCents,
        expiry = reading.expiry?.toString(),
        problem = reading.problem,
    )

    val reading
        get() = if (fromPdf) {
            VoucherReading(number, initialCents, expiry?.let(LocalDate::parse), problem)
        } else {
            null
        }
}

@Composable
fun BonsNavigation(viewModel: VouchersViewModel = viewModel()) {
    val navController = rememberNavController()
    // Unlike a plain popBackStack(), a double tap cannot close the home screen too.
    val backToHome: () -> Unit = { navController.popBackStack(HomeRoute, inclusive = false) }
    val backToTill: () -> Unit = { navController.popBackStack<TillRoute>(inclusive = false) }
    val backToHistory: () -> Unit = { navController.popBackStack<HistoryRoute>(inclusive = false) }
    val import: (Uri) -> Unit = { uri ->
        navController.navigate(ImportRoute(uri.toString())) { popUpTo(HomeRoute) }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(import)
    }

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            val state by viewModel.home.collectAsStateWithLifecycle()
            val undoable by viewModel.undoable.collectAsStateWithLifecycle()
            val snackbar = remember { SnackbarHostState() }
            val message = undoable?.message(LocalResources.current)
            val undo = stringResource(R.string.cancel)
            // Leaving this screen cancels the message, which is then shown again on return.
            LaunchedEffect(undoable) {
                val saved = undoable ?: return@LaunchedEffect
                val result = snackbar.showSnackbar(message.orEmpty(), undo, duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) viewModel.undo(saved)
                viewModel.undoable.compareAndSet(saved, null)
            }
            state?.let { home ->
                HomeScreen(
                    state = home,
                    snackbar = snackbar,
                    onImport = { pdfPicker.launch(arrayOf("application/pdf")) },
                    onAdd = { navController.navigate(VoucherRoute()) { launchSingleTop = true } },
                    onOpen = { navController.navigate(TillRoute(it)) { launchSingleTop = true } },
                    onRecordPurchase = { navController.navigate(PurchaseRoute(it)) { launchSingleTop = true } },
                    onMarkEmpty = { viewModel.spend(it, it.balanceCents) },
                    onNotUsed = viewModel::dismissReminder,
                    onOpenArchive = { navController.navigate(ArchiveRoute) { launchSingleTop = true } },
                )
            }
        }
        composable<TillRoute> { entry ->
            val id = entry.toRoute<TillRoute>().id
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            val today by viewModel.today.collectAsStateWithLifecycle(LocalDate.now())
            vouchers?.find { it.voucher.id == id }?.let { item ->
                TillScreen(
                    item = item,
                    today = today,
                    hasPdf = remember { viewModel.hasPdf(id) },
                    onShown = { viewModel.remind(id) },
                    onEdit = { navController.navigate(VoucherRoute(id)) { launchSingleTop = true } },
                    onOpenPdf = { navController.navigate(PdfRoute(id)) { launchSingleTop = true } },
                    onOpenHistory = { navController.navigate(HistoryRoute(id)) { launchSingleTop = true } },
                    onRecordPurchase = { navController.navigate(PurchaseRoute(id)) { launchSingleTop = true } },
                    onMarkEmpty = {
                        viewModel.spend(item, item.balanceCents)
                        backToHome()
                    },
                    onBack = backToHome,
                )
            }
        }
        composable<PurchaseRoute> { entry ->
            val id = entry.toRoute<PurchaseRoute>().id
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            vouchers?.find { it.voucher.id == id }?.let { item ->
                PurchaseScreen(
                    item = item,
                    onSave = { spentCents ->
                        viewModel.spend(item, spentCents)
                        backToHome()
                    },
                    // To the till or the home screen. A double tap cannot close that one too.
                    onBack = dropUnlessResumed { navController.popBackStack() },
                )
            }
        }
        composable<HistoryRoute> { entry ->
            val id = entry.toRoute<HistoryRoute>().id
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            vouchers?.find { it.voucher.id == id }?.let { item ->
                HistoryScreen(
                    item = item,
                    onEdit = { navController.navigate(VoucherRoute(id)) { launchSingleTop = true } },
                    onOpen = { navController.navigate(TransactionRoute(id, it)) { launchSingleTop = true } },
                    onDelete = viewModel::delete,
                    // To the till or the archive.
                    onBack = dropUnlessResumed { navController.popBackStack() },
                )
            }
        }
        composable<TransactionRoute> { entry ->
            val route = entry.toRoute<TransactionRoute>()
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            val item = vouchers?.find { it.voucher.id == route.voucherId }
            val transaction = item?.transactions?.find { it.id == route.id }
            if (item != null && transaction != null) {
                TransactionScreen(
                    item = item,
                    transaction = transaction,
                    onSave = { spentCents ->
                        viewModel.update(transaction.copy(spentCents = spentCents))
                        backToHistory()
                    },
                    onDelete = {
                        viewModel.delete(transaction)
                        backToHistory()
                    },
                    onBack = backToHistory,
                )
            }
        }
        composable<ArchiveRoute> {
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            vouchers?.let { all ->
                ArchiveScreen(
                    vouchers = emptyVouchers(all),
                    onOpen = { navController.navigate(HistoryRoute(it)) { launchSingleTop = true } },
                    onBack = backToHome,
                )
            }
        }
        composable<PdfRoute> { entry ->
            val id = entry.toRoute<PdfRoute>().id
            val page by produceState<Result<Bitmap>?>(null) { value = viewModel.pdfPage(id) }
            PdfScreen(page, onShown = { viewModel.remind(id) }, onBack = backToTill)
        }
        composable<ImportRoute> { entry ->
            LaunchedEffect(Unit) {
                val reading = viewModel.importPdf(entry.toRoute<ImportRoute>().uri.toUri())
                // This screen stays composed for a moment after the user leaves it.
                if (navController.currentBackStackEntry == entry) {
                    navController.navigate(VoucherRoute(reading)) { popUpTo(HomeRoute) }
                }
            }
            ImportScreen()
        }
        composable<VoucherRoute> { entry ->
            val route = entry.toRoute<VoucherRoute>()
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            vouchers?.let { all ->
                val original = all.find { it.voucher.id == route.id }
                // To the till or the history.
                val backToVoucher = dropUnlessResumed { navController.popBackStack() }
                if (route.id == null || original != null) {
                    VoucherScreen(
                        original = original,
                        reading = route.reading,
                        others = all - setOfNotNull(original),
                        onAdd = { voucher, spentCents ->
                            viewModel.add(voucher, spentCents, withPdf = route.fromPdf)
                            backToHome()
                        },
                        onUpdate = {
                            viewModel.update(it)
                            backToVoucher()
                        },
                        onDelete = {
                            viewModel.delete(it)
                            backToHome()
                        },
                        onBack = if (route.id == null) backToHome else backToVoucher,
                    )
                }
            }
        }
    }

    // On the home screen no form is open, so a PDF still waiting to be saved is not needed any more.
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            if (destination.hasRoute<HomeRoute>()) viewModel.discardPdf()
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    val sharedPdf by viewModel.sharedPdf.collectAsStateWithLifecycle()
    val current by navController.currentBackStackEntryAsState()
    val uri = sharedPdf
    val destination = current?.destination
    val window = LocalActivity.current?.window
    val showsBarcode = destination?.hasRoute<TillRoute>() == true || destination?.hasRoute<PdfRoute>() == true
    LaunchedEffect(showsBarcode) { window?.keepBright(showsBarcode) }

    // The destination is unknown at first: importing then could replace a form being restored.
    if (uri != null && destination != null) {
        val importShared = {
            viewModel.sharedPdf.value = null
            import(uri)
        }
        if (destination.hasRoute<VoucherRoute>() ||
            destination.hasRoute<PurchaseRoute>() ||
            destination.hasRoute<TransactionRoute>()
        ) {
            ReplaceFormDialog(onConfirm = importShared, onDismiss = { viewModel.sharedPdf.value = null })
        } else {
            LaunchedEffect(uri) { importShared() }
        }
    }
}

/** Android ignores both settings while another app or the lock screen is in front. */
private fun Window.keepBright(on: Boolean) {
    attributes = attributes.apply {
        screenBrightness = if (on) LayoutParams.BRIGHTNESS_OVERRIDE_FULL else LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
    if (on) addFlags(LayoutParams.FLAG_KEEP_SCREEN_ON) else clearFlags(LayoutParams.FLAG_KEEP_SCREEN_ON)
}

@Composable
private fun ReplaceFormDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.replace_form_title)) },
        text = { Text(stringResource(R.string.replace_form_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.import_pdf)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.keep_form)) } },
    )
}
